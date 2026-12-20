@echo off
setlocal
set VERSION=8.13
set CHECKSUM=20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78
if not defined GRADLE_USER_HOME set GRADLE_USER_HOME=%USERPROFILE%\.gradle
set GRADLE_HOME_DIR=%GRADLE_USER_HOME%\chess-club-bootstrap
set GRADLE_DIR=%GRADLE_HOME_DIR%\gradle-%VERSION%
if not exist "%GRADLE_DIR%\bin\gradle.bat" (
  if not exist "%GRADLE_HOME_DIR%" mkdir "%GRADLE_HOME_DIR%"
  set ARCHIVE=%GRADLE_HOME_DIR%\gradle-%VERSION%-bin.zip
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-%VERSION%-bin.zip' -OutFile '%GRADLE_HOME_DIR%\gradle-%VERSION%-bin.zip'; if ((Get-FileHash '%GRADLE_HOME_DIR%\gradle-%VERSION%-bin.zip' -Algorithm SHA256).Hash.ToLower() -ne '%CHECKSUM%') { Remove-Item '%GRADLE_HOME_DIR%\gradle-%VERSION%-bin.zip'; throw 'Gradle checksum mismatch' }; Expand-Archive -Force '%GRADLE_HOME_DIR%\gradle-%VERSION%-bin.zip' '%GRADLE_HOME_DIR%'; Remove-Item '%GRADLE_HOME_DIR%\gradle-%VERSION%-bin.zip'"
  if errorlevel 1 exit /b 1
)
call "%GRADLE_DIR%\bin\gradle.bat" %*
exit /b %ERRORLEVEL%
