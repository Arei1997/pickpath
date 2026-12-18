@echo off
setlocal
cd /d "%~dp0"
call build.bat || (pause & exit /b 1)
java -jar sprout-protocol.jar
