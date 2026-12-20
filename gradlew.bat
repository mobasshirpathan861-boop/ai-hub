@echo off
setlocal
set ROOT_DIR=%~dp0
set GRADLE_VERSION=8.9
set BASE=%USERPROFILE%\.gradle\wrapper\manual
set DIST=%BASE%\gradle-%GRADLE_VERSION%
if not exist "%DIST%\bin\gradle.bat" (
  if not exist "%BASE%" mkdir "%BASE%"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$u='https://services.gradle.org/distributions/gradle-%env:GRADLE_VERSION%-bin.zip'; Invoke-WebRequest $u -OutFile '%BASE%\gradle-%GRADLE_VERSION%-bin.zip'; Expand-Archive -Force '%BASE%\gradle-%GRADLE_VERSION%-bin.zip' '%BASE%'"
  if errorlevel 1 exit /b 1
)
call "%DIST%\bin\gradle.bat" -p "%ROOT_DIR%" %*
