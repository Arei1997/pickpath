@echo off
setlocal
cd /d "%~dp0"
if exist out rmdir /s /q out
javac --release 21 -encoding UTF-8 -d out -sourcepath src src\sprout\Main.java || exit /b 1
jar --create --file sprout-protocol.jar --main-class sprout.Main -C out . || exit /b 1
echo Built sprout-protocol.jar
