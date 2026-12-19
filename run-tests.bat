@echo off
cd /d "%~dp0"
if not exist out\HostelTest.class (
  call _build.bat
  if errorlevel 1 (
    pause
    exit /b 1
  )
)
java -cp out HostelTest
java -Djava.awt.headless=true -cp out UiDemo docs\screenshots
pause
