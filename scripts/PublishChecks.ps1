#requires -Version 7.0
# 离线模拟 GitHub 的资产列表、摘要、改名及发布失败，禁止发送网络请求。
param([string]$Directory)
$ErrorActionPreference = 'Stop'
$original = $env:GH_TOKEN
$archive = 'LightMusic-windows-x64-jdk25.zip'

$originalRevision = $env:LIGHTMUSIC_SOURCE_REVISION
$revision = 'ab' * 20

# 不读取或改变当前分支，只测试发布逻辑对源码版本不一致的处理。
function git {
    if ($args[2] -eq 'rev-parse') { return $revision }
    if ($args[2] -ne 'status') { throw 'Unexpected git operation' }
    if ($case -eq 'dirty') { return ' M pom.xml' }
}

function Invoke-RestMethod {
    param($Uri, $Headers, $Method, $MaximumRedirection, $TimeoutSec, $ErrorAction, $InFile, $ContentType, $Body)
    if ($Headers.Authorization -ne 'Bearer local-test' -or $MaximumRedirection -ne 0) { throw 'Invalid mock' }
    $mutation = if ($Body) { [Text.Encoding]::UTF8.GetString($Body) | ConvertFrom-Json }
    if ($Method -eq 'GET' -and $Uri -like "*/commits/$revision") {
        if ($case -eq 'wrong-source') { return @{sha='0' * 40} }
        return @{sha=$revision}
    }
    if ($Method -eq 'GET') { return $remote }
    if ($Method -eq 'POST') {
        $item = [pscustomobject]@{
            id=1+$remote.assets.Count
            name=($Uri -split 'name=')[1]
            state='uploaded'
            size=(Get-Item -LiteralPath $InFile).Length
            digest='sha256:' + (Get-FileHash -LiteralPath $InFile -Algorithm SHA256).Hash.ToLowerInvariant()
        }
        if ($case -eq 'bad-digest') { $item.digest = 'invalid' }
        $remote.assets += $item
        return $item
    }
    if ($Method -eq 'PATCH' -and $Uri -match '/assets/(\d+)$') {
        $asset = $remote.assets[[int]$Matches[1]-1]
        $asset.name = $mutation.name
        return $asset
    }
    if ($Method -eq 'PATCH' -and $Uri -match '/releases/42$') {
        if ($case -eq 'rollback') { throw 'Mock metadata failure' }
        $remote.name = $mutation.name
        $remote.body = $mutation.body
        if ($case -eq 'lost-response') { throw 'Mock response timeout' }
        return $remote
    }
    throw 'Unexpected request'
}

try {
    $env:GH_TOKEN = 'local-test'
    $env:LIGHTMUSIC_SOURCE_REVISION = $revision
    foreach ($case in 'ok','dirty','wrong-source','bad-digest','rollback','lost-response','downgrade') {
        $before = if ($case -eq 'downgrade') { 'LightMusic 99999999.0' } else { 'LightMusic 3.0' }
        $remote = [pscustomobject]@{id=42; tag_name='application'; name=$before; body='old'; assets=@(
            [pscustomobject]@{id=1; name='LightMusic.zip'}
            [pscustomobject]@{id=2; name=$archive}
            [pscustomobject]@{id=3; name="$archive.sha256"}
            [pscustomobject]@{id=4; name='other.zip'}
        )}
        $failed = $false
        try { & "$PSScriptRoot/Publish.ps1" -Publish -Directory $Directory 6>$null }
        catch {
            if ($case -in 'ok','lost-response') { throw }
            $failed = $true
        }
        $expectedFailure = $case -notin 'ok','lost-response'
        if ($failed -ne $expectedFailure -or $remote.assets[3].name -ne 'other.zip') { throw "Unexpected outcome: $case" }
        if ($failed) {
            if ($remote.name -ne $before -or $remote.assets[0].name -ne 'LightMusic.zip' -or
                $remote.assets[1].name -ne $archive -or $remote.assets[2].name -ne "$archive.sha256") { throw "Rollback failed: $case" }
            if ($case -in 'downgrade','dirty','wrong-source' -and $remote.assets.Count -ne 4) { throw 'Unexpected upload' }
            if ($case -eq 'rollback' -and $remote.assets.Count -ne 6) { throw 'Rollback not exercised' }
        } elseif ($remote.assets[0].name -ne 'v3.0-LightMusic.zip' -or $remote.assets[4].name -ne $archive -or
                $remote.assets[5].name -ne "$archive.sha256" -or !$remote.body.Contains($archive) -or
                !$remote.body.Contains("/archive/$revision.zip")) { throw 'Invalid release metadata' }
        Write-Host "PASS $case"
    }
} finally {
    $env:GH_TOKEN = $original
    $env:LIGHTMUSIC_SOURCE_REVISION = $originalRevision
}
