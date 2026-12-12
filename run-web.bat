@echo off
REM Windows: start the REST API + web UI on port 8080
cd /d "%~dp0"
if not exist out\com\skillbridge (
  echo First build the classes: run.bat  ^(or: javac -cp "lib/*" -d out @sources.txt^)
  exit /b 1
)
set PORT=%1
if "%PORT%"=="" set PORT=8080
if not exist web\dist (
  echo web\dist not found - building the front-end...
  pushd web
  call npm install
  call npm run build
  popd
)
java -cp "out;lib/*" com.skillbridge.web.ApiServer %PORT%
