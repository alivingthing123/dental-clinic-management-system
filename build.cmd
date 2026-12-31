@echo off
cd /d "%~dp0frontend"
call npm.cmd ci
if errorlevel 1 exit /b 1
call npm.cmd run lint
if errorlevel 1 exit /b 1
call npm.cmd run build
if errorlevel 1 exit /b 1
powershell -NoProfile -Command "Copy-Item -Path 'dist\*' -Destination '..\backend\src\main\resources\static' -Recurse -Force"
if errorlevel 1 exit /b 1
cd /d "%~dp0backend"
call mvnw.cmd package
if errorlevel 1 exit /b 1
