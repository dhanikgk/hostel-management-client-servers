@echo off
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
  echo ERROR: java was not found. Install a JDK and open a NEW window.
  pause
  exit /b 1
)
if not exist out\HostelApp.class (
  echo Compiling first ...
  call _build.bat
  if errorlevel 1 (
    pause
    exit /b 1
  )
)
java -cp out HostelApp
echo.
echo The app has closed. If there is an error above, read it.
pause
