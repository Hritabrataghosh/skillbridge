@echo off
REM Windows: compile and run the self-test suite
cd /d "%~dp0"
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -cp "lib/*" -d out @sources.txt
if errorlevel 1 goto :fail
java -cp "out;lib/*" com.skillbridge.test.SelfTest
goto :eof
:fail
echo Build failed. Check that the JDK is installed and javac is on PATH.
