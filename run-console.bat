@echo off
cd /d "%~dp0"
if not exist out\ConsoleClient.class (
  echo Compiling first ...
  call _build.bat
  if errorlevel 1 (
    pause
    exit /b 1
  )
)
java -cp out ConsoleClient localhost 6000
echo.
pause
