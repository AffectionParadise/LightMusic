@echo off
setlocal
cd /d "%~dp0"
if not defined GH_TOKEN if not defined GITHUB_TOKEN (
    echo Set GH_TOKEN or GITHUB_TOKEN with repository Contents write permission.
    exit /b 1
)
where pwsh.exe >nul 2>&1 || (
    echo PowerShell 7 is required.
    exit /b 1
)
set "LIGHTMUSIC_SOURCE_REVISION="
for /f %%i in ('git rev-parse --verify HEAD') do set "LIGHTMUSIC_SOURCE_REVISION=%%i"
if not defined LIGHTMUSIC_SOURCE_REVISION (
    echo Cannot identify the source commit. Use a Git checkout to publish.
    exit /b 1
)
setlocal
set "GH_TOKEN="
set "GITHUB_TOKEN="
call release.cmd %* || exit /b 1
pwsh.exe -NoProfile -File scripts\PublishChecks.ps1 || exit /b 1
endlocal
pwsh.exe -NoProfile -File scripts\Publish.ps1 -Publish
exit /b %ERRORLEVEL%
