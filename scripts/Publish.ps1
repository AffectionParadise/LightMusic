#requires -Version 7.0
# 默认离线预检。只有显式传入 -Publish 才会联系 GitHub。
[CmdletBinding()]
param([switch]$Publish, [string]$Directory, [string]$NotesPath)

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$repo = 'AffectionParadise/LightMusic'
$api = "https://api.github.com/repos/$repo/releases"
$archive = 'LightMusic-windows-x64-jdk25.zip'
if (!$Directory) {
    $latest = (Get-Content -LiteralPath "$root/out/release/latest.txt" -Raw).Trim()
    if ($latest -notmatch '^\d{8}-\d{6}-\d{3}$') { throw 'Invalid build identifier' }
    $Directory = Join-Path "$root/out/release" $latest
}
$Directory = (Resolve-Path -LiteralPath $Directory).Path
$zip = Join-Path $Directory $archive
$sha = (Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash.ToLowerInvariant()
if ((Get-Content -Raw -LiteralPath "$zip.sha256").Trim() -cne "$sha  $archive") { throw 'Invalid SHA-256 file' }
$config = Get-Content -LiteralPath "$Directory/LightMusic/app/LightMusic.cfg" -Raw
if ($config -notmatch '(?m)^java-options=-Djpackage\.app-version=(\d{1,8}(?:\.\d{1,8}){1,3})\s*$') {
    throw 'Missing application version'
}
$version = $Matches[1]
$source = Get-Content -LiteralPath "$root/src/main/java/net/doge/app/SoftInfo.java" -Raw
if (!$source.Contains("String VERSION = `"$version`";") -or !$source.Contains("String PACKAGE_FILE_NAME = `"$archive`";")) {
    throw 'Release files do not match the current application'
}
if (!$NotesPath) { $NotesPath = "$root/docs/releases/$version.md" }
$notes = (Get-Content -LiteralPath $NotesPath -Raw -Encoding UTF8).Trim()
if (!$notes -or $notes.Length -gt 100000) { throw 'Missing or oversized release notes' }
$body = "$notes`n`n| File | SHA-256 |`n| --- | --- |`n| $archive | $sha |"
$title = "LightMusic $version"
Write-Host "$title / $archive / SHA-256 $sha"
if (!$Publish) { Write-Host 'Offline verification only. No upload.'; return }

$token = if ($env:GH_TOKEN) { $env:GH_TOKEN } else { $env:GITHUB_TOKEN }
if (!$token -or ($env:GITHUB_REPOSITORY -and $env:GITHUB_REPOSITORY -ne $repo)) { throw 'Invalid publisher or missing token' }
$headers = @{Authorization="Bearer $token"; Accept='application/vnd.github+json'; 'X-GitHub-Api-Version'='2022-11-28'}
$transaction = [guid]::NewGuid().ToString('N')
$renames = [Collections.Generic.List[object]]::new()

# 所有请求只发往固定仓库，禁止带令牌跟随重定向。
function Invoke-ReleaseApi([string]$Method, [string]$Uri, [hashtable]$Json, [string]$File) {
    $options = @{Uri=$Uri; Headers=$headers; Method=$Method; MaximumRedirection=0; TimeoutSec=1200; ErrorAction='Stop'}
    if ($File) {
        $options.InFile = $File
        $options.ContentType = 'application/octet-stream'
    } elseif ($Json) {
        $options.Body = [Text.Encoding]::UTF8.GetBytes(($Json | ConvertTo-Json -Compress))
        $options.ContentType = 'application/json; charset=utf-8'
    }
    Invoke-RestMethod @options
}

# 记录原名，网络异常时按反向顺序恢复。历史包只改名，不删除。
function Rename-ReleaseAsset($Asset, [string]$Name) {
    if (!$Asset.id) { throw 'Missing release asset id' }
    $renames.Add(@{id=[long]$Asset.id; name=$Asset.name})
    $updated = Invoke-ReleaseApi PATCH "$api/assets/$([long]$Asset.id)" @{name=$Name}
    if ($updated.name -cne $Name) { throw "Failed to rename $Name" }
}

# application 是固定标签。发布说明单独链接本次构建对应的提交，避免附带旧版源码。
$revision = if ($env:LIGHTMUSIC_SOURCE_REVISION) { $env:LIGHTMUSIC_SOURCE_REVISION } else { $env:GITHUB_SHA }
if ($revision -cnotmatch '^[a-f0-9]{40}$') { throw 'Missing build commit. Use publish.cmd or the release workflow.' }
$head = git -C $root rev-parse --verify HEAD
if ($LASTEXITCODE -or $head -cne $revision) { throw 'The build commit changed during packaging' }
$changes = git -C $root status --porcelain --untracked-files=normal -- src LightMusic-Updater/src third-party scripts docs/releases favicon.ico pom.xml LightMusic-Updater/pom.xml release.cmd publish.cmd README.md README.en.md LICENSE
if ($LASTEXITCODE -or $changes) { throw 'Commit and push the build inputs before publishing' }
$publishedSource = Invoke-ReleaseApi GET "https://api.github.com/repos/$repo/commits/$revision"
if ($publishedSource.sha -cne $revision) { throw 'Build commit not available on the release repository' }
$body += "`n`n[对应源码](https://github.com/$repo/tree/$revision) · [完整源码 ZIP](https://github.com/$repo/archive/$revision.zip)"

$release = Invoke-ReleaseApi GET "$api/tags/application"
if (!$release.id -or $release.tag_name -cne 'application' -or $release.draft -or $release.prerelease -or $release.immutable) {
    throw 'The application release must exist, be public and editable'
}
if ($release.name -notmatch '(\d{1,8}(?:\.\d{1,8}){1,3})') { throw 'Unrecognized previous version' }
$oldVersion = $Matches[1]
# 与 VersionUtil 一致，缺少的版本段按零处理。
function ConvertTo-ReleaseVersion([string]$Value) {
    $parts = $Value.Split('.')
    while ($parts.Length -lt 4) { $parts += '0' }
    [version]($parts -join '.')
}
if ((ConvertTo-ReleaseVersion $version) -le (ConvertTo-ReleaseVersion $oldVersion)) {
    throw "Version $version does not advance $oldVersion"
}

$id = [long]$release.id
$staged = @{}
foreach ($name in @($archive, "$archive.sha256")) {
    $path = Join-Path $Directory $name
    $temporary = "incoming-$transaction-$name"
    $upload = "https://uploads.github.com/repos/$repo/releases/$id/assets?name=$temporary"
    $asset = Invoke-ReleaseApi POST $upload -File $path
    $expected = 'sha256:' + (Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($asset.name -cne $temporary -or !$asset.id -or $asset.state -ne 'uploaded' -or
        $asset.size -ne (Get-Item -LiteralPath $path).Length -or $asset.digest -ne $expected) {
        throw "GitHub digest or length mismatch for $temporary"
    }
    $staged[$name] = $asset
}
$publishing = $false
try {
    $current = Invoke-ReleaseApi GET "$api/tags/application"
    if ($current.id -ne $id -or $current.name -cne $release.name -or $current.body -cne $release.body -or
        $current.immutable -or $current.draft -or $current.prerelease) {
        throw 'Another release has been published or edited'
    }
    foreach ($old in $current.assets) {
        if ($old.name -cin @('LightMusic.zip', 'LightMusic.zip.sha256', $archive, "$archive.sha256")) {
            Rename-ReleaseAsset $old "v$oldVersion-$($old.name)"
        }
    }
    foreach ($name in @("$archive.sha256", $archive)) { Rename-ReleaseAsset $staged[$name] $name }
    $publishing = $true
    $result = Invoke-ReleaseApi PATCH "$api/$id" @{name=$title; body=$body}
    if ($result.name -cne $title) { throw 'Unexpected release title' }
} catch {
    # PATCH 可能已经在服务器生效。先确认版本，避免把成功的上传误回滚。
    if ($publishing) {
        $check = Invoke-ReleaseApi GET "$api/$id"
        if ($check.name -ceq $title -and $check.body -ceq $body) {
            Write-Host 'Publication confirmed by readback.'
            return
        }
        if ($check.name -cne $release.name) { throw 'Remote state changed. Review the application release.' }
    }
    for ($i=$renames.Count-1; $i -ge 0; $i--) {
        $entry = $renames[$i]
        try {
            $null = Invoke-ReleaseApi PATCH "$api/assets/$($entry.id)" @{name=$entry.name}
        } catch { Write-Warning "Restore asset $($entry.id) to $($entry.name) manually." }
    }
    throw
}
Write-Host "Published https://github.com/$repo/releases/tag/application"
