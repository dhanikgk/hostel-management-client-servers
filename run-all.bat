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
echo Starting the server in a new window ...
start "Hostel Server (keep open)" cmd /k java -cp out HostelServer 6000 data
timeout /t 2 /nobreak >nul
echo Opening the app. Log in as admin / admin123
java -cp out HostelApp
echo.
echo The app has closed. The server window is still running - close it to stop the server.
pause
