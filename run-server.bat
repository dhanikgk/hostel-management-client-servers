@echo off
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
  echo ERROR: java was not found. Install a JDK and open a NEW window.
  pause
  exit /b 1
)
if not exist out\HostelServer.class (
  echo Compiling first ...
  call _build.bat
  if errorlevel 1 (
    pause
    exit /b 1
  )
)
echo Starting the server on port 6000. KEEP THIS WINDOW OPEN. Press Ctrl+C to stop.
java -cp out HostelServer 6000 data
echo.
echo The server has stopped. If there is an error above, read it.
pause
