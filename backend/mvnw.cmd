@echo off
setlocal enabledelayedexpansion

set "MAVEN_VERSION=3.9.9"
set "MAVEN_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/apache-maven-%MAVEN_VERSION%-bin.zip"
set "WRAPPER_DIR=%~dp0.mvn\wrapper\dists\apache-maven-%MAVEN_VERSION%"
set "MAVEN_HOME=%WRAPPER_DIR%\apache-maven-%MAVEN_VERSION%"
set "MVN_CMD=%MAVEN_HOME%\bin\mvn.cmd"
set "LOCAL_REPO=%~dp0..\..\.m2-cache"

if not exist "%MVN_CMD%" (
    echo Downloading Apache Maven %MAVEN_VERSION%...
    powershell -NoProfile -ExecutionPolicy Bypass -Command "New-Item -ItemType Directory -Force -Path '%WRAPPER_DIR%' | Out-Null; $zip = '%WRAPPER_DIR%\apache-maven.zip'; Invoke-WebRequest -Uri '%MAVEN_URL%' -OutFile $zip; Expand-Archive -Path $zip -DestinationPath '%WRAPPER_DIR%' -Force; Remove-Item $zip"
    if errorlevel 1 (
        echo Failed to download Apache Maven %MAVEN_VERSION%.
        exit /b 1
    )
)

call "%MVN_CMD%" -Dmaven.repo.local="%LOCAL_REPO%" %*
exit /b %errorlevel%
