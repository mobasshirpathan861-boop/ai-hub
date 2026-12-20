@echo off
setlocal
cd /d "%~dp0.."
if "%JAVA_HOME%"=="" (
  echo ERROR: Set JAVA_HOME to a JDK 17 installation.
  exit /b 2
)
if "%ANDROID_HOME%"=="" if "%ANDROID_SDK_ROOT%"=="" (
  echo ERROR: Set ANDROID_HOME or ANDROID_SDK_ROOT to your Android SDK.
  exit /b 2
)
call gradlew.bat --no-daemon assembleDebug
if errorlevel 1 exit /b %errorlevel%
echo APK: app\build\outputs\apk\debug\app-debug.apk
