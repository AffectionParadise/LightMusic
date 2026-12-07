[CmdletBinding()]
param(
    [string] $SourceDirectory
)

$ErrorActionPreference = 'Stop'

# 执行构建命令，并在子进程返回非零退出码时终止构建
function Invoke-BuildTool {
    param([string] $Program, [string[]] $Arguments)
    & $Program @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "$Program exited with code $LASTEXITCODE"
    }
}

$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../..')).Path
$target = (New-Item -ItemType Directory -Force -Path (Join-Path $repo 'target')).FullName
$work = (New-Item -ItemType Directory -Path (Join-Path $target "folia-build-$([Guid]::NewGuid())")).FullName
$resource = Join-Path $repo 'src/main/resources/folia'
$envSettings = @{
    ELECTRON = 'true'
    FOLIA_NEBBIA_STROKES = 'off'
    VERCEL_GIT_COMMIT_SHA = '2ac1f6262d2f9f342217ea7a0b3df5bf63c9f72b'
    VERCEL_GIT_COMMIT_REF = 'v0.8.2'
}
$previousEnv = @{}

try {
    if ($SourceDirectory) {
        $source = (Resolve-Path -LiteralPath $SourceDirectory).Path
    } else {
        Invoke-BuildTool 'tar' @('-xf', (Join-Path $PSScriptRoot 'folia-v0.8.2.tar.gz'), '-C', $work)
        $source = Join-Path $work 'folia-v0.8.2'
    }

    $web = (New-Item -ItemType Directory -Path (Join-Path $work 'web')).FullName
    $bundle = Join-Path $work 'app.asar'
    $npm = if ([Environment]::OSVersion.Platform -eq [PlatformID]::Win32NT) { 'npm.cmd' } else { 'npm' }
    Push-Location -LiteralPath $source
    try {
        foreach ($name in $envSettings.Keys) {
            $previousEnv[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
            [Environment]::SetEnvironmentVariable($name, $envSettings[$name], 'Process')
        }
        Invoke-BuildTool $npm @('ci', '--ignore-scripts', '--no-audit', '--no-fund', '--prefer-offline')
        Invoke-BuildTool 'node' @((Join-Path $PSScriptRoot 'build-renderer.mjs'), (Join-Path $web 'dist'))
        Invoke-BuildTool 'node' @('node_modules/@electron/asar/bin/asar.js', 'pack', $web, $bundle)
    } finally {
        Pop-Location
        foreach ($name in $previousEnv.Keys) {
            [Environment]::SetEnvironmentVariable($name, $previousEnv[$name], 'Process')
        }
    }

    New-Item -ItemType Directory -Force -Path $resource | Out-Null
    Copy-Item -LiteralPath (Join-Path $source 'LICENSE') -Destination (Join-Path $resource 'LICENSE') -Force
    Copy-Item -LiteralPath $bundle -Destination (Join-Path $resource 'app.asar') -Force
} finally {
    $cleanup = (Resolve-Path -LiteralPath $work).Path
    if ((Split-Path $cleanup -Parent) -eq $target -and (Split-Path $cleanup -Leaf) -like 'folia-build-*') {
        Remove-Item -LiteralPath $cleanup -Recurse -Force
    }
}
