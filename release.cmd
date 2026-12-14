@echo off
setlocal
cd /d "%~dp0"
if not defined JAVA_HOME if exist "%CD%\out\toolchains\jdk-25.0.5.1+2\bin\javac.exe" set "JAVA_HOME=%CD%\out\toolchains\jdk-25.0.5.1+2"
if not defined LIGHTMUSIC_MVN if exist "%CD%\out\toolchains\apache-maven-3.9.16\bin\mvn.cmd" set "LIGHTMUSIC_MVN=%CD%\out\toolchains\apache-maven-3.9.16\bin\mvn.cmd"
if not defined JAVA_HOME (
    echo Set JAVA_HOME to the Windows x64 JDK 25 directory.
    exit /b 1
)
if not defined LIGHTMUSIC_MVN set "LIGHTMUSIC_MVN=mvn.cmd"
rem CALL needs an absolute path when the quoted Maven launcher is on PATH.
if not exist "%LIGHTMUSIC_MVN%" for %%M in ("%LIGHTMUSIC_MVN%") do set "LIGHTMUSIC_MVN=%%~$PATH:M"
if not exist "%LIGHTMUSIC_MVN%" (
    echo Set LIGHTMUSIC_MVN to a Maven launcher or add mvn.cmd to PATH.
    exit /b 1
)
if not exist "%JAVA_HOME%\bin\jpackage.exe" (
    echo A complete Windows x64 JDK 25 with jpackage is required.
    exit /b 1
)
if not exist "favicon.ico" (
    echo Missing favicon.ico
    exit /b 1
)
set "PATH=%JAVA_HOME%\bin;%PATH%"
"%JAVA_HOME%\bin\java.exe" -version || exit /b 1
call "%LIGHTMUSIC_MVN%" -version || exit /b 1
call "%LIGHTMUSIC_MVN%" -B -ntp -Pdesktop-release clean package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/desktop-release/runtime-lib || exit /b 1
call "%LIGHTMUSIC_MVN%" -B -ntp -Pdesktop-release -f LightMusic-Updater/pom.xml clean package || exit /b 1
"%JAVA_HOME%\bin\java.exe" -Dlightmusic.release=true scripts\Checks.java offline swing updater %* || exit /b 1
"%JAVA_HOME%\bin\java.exe" scripts\ReleaseRetentionChecks.java || exit /b 1
"%JAVA_HOME%\bin\java.exe" -Dlightmusic.release=true scripts\Release.java || exit /b 1
exit /b 0
