@echo off
REM Windows: compile everything (console app + API) and start the console UI
cd /d "%~dp0"
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -cp "lib/*" -d out @sources.txt
if errorlevel 1 goto :fail
echo Build OK -^> out\  (mongodb driver jars from lib\)
java -cp "out;lib/*" com.skillbridge.Main %*
goto :eof
:fail
echo Build failed. Check that the JDK is installed and javac is on PATH.
