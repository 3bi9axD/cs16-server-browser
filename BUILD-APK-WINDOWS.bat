@echo off
setlocal EnableExtensions
cd /d "%~dp0"
title CS16 Android APK Builder

echo =============================================
echo   CS16 Android APK Builder (free)
echo =============================================
echo.

set "SDK=%ANDROID_HOME%"
if not defined SDK set "SDK=%ANDROID_SDK_ROOT%"
if not defined SDK if exist "%LOCALAPPDATA%\Android\Sdk" set "SDK=%LOCALAPPDATA%\Android\Sdk"
if not defined SDK (
  echo Android SDK not found.
  echo Install Android Studio and Android SDK Platform 35 first.
  echo Then run this file again.
  goto failed
)
if not exist "%SDK%\platforms\android-35\android.jar" (
  echo Android SDK Platform 35 is missing under:
  echo %SDK%
  echo Open Android Studio ^> SDK Manager and install Android 15 / API 35.
  goto failed
)

set "GRADLE_HOME=%LOCALAPPDATA%\CS16AndroidBuilder\gradle-8.9"
if not exist "%GRADLE_HOME%\bin\gradle.bat" (
  echo Downloading free Gradle 8.9 build tool...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $d=Join-Path $env:LOCALAPPDATA 'CS16AndroidBuilder'; New-Item -ItemType Directory -Force -Path $d | Out-Null; $z=Join-Path $d 'gradle-8.9-bin.zip'; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-8.9-bin.zip' -OutFile $z; Expand-Archive -LiteralPath $z -DestinationPath $d -Force; Remove-Item $z -Force"
  if errorlevel 1 goto failed
)

set "ANDROID_HOME=%SDK%"
set "ANDROID_SDK_ROOT=%SDK%"
echo.
echo Building debug APK. First build may take a few minutes to download dependencies...
call "%GRADLE_HOME%\bin\gradle.bat" --no-daemon assembleDebug
if errorlevel 1 goto failed

if not exist "app\build\outputs\apk\debug\app-debug.apk" (
  echo Build completed but the APK was not found at the expected path.
  goto failed
)
copy /Y "app\build\outputs\apk\debug\app-debug.apk" "%USERPROFILE%\Desktop\CS16ServerBrowser-debug.apk" >nul
echo.
echo SUCCESS! APK copied to your Desktop:
echo %USERPROFILE%\Desktop\CS16ServerBrowser-debug.apk
echo.
pause
exit /b 0

:failed
echo.
echo Build failed. Read the message above. Check that Android Studio and SDK Platform 35 are installed.
echo If you need help, send a screenshot of this window.
echo.
pause
exit /b 1
