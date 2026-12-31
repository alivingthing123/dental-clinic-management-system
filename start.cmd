@echo off
cd /d "%~dp0"
java -jar "backend\target\dental-clinic-0.0.1-SNAPSHOT.jar" --spring.profiles.active=local
if errorlevel 1 pause
