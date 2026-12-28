@echo off
cd /d "%~dp0"
if not exist gradle-9.2.1 (
  curl -L -o gradle.zip https://services.gradle.org/distributions/gradle-9.2.1-bin.zip
  tar -xf gradle.zip
)
call gradle-9.2.1\bin\gradle.bat build
if exist build\libs\setmod_by_Antoni_66-3.0.0.jar explorer build\libs
pause
