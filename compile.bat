@echo off
cd /d "%~dp0"
call _build.bat
if errorlevel 1 (
  pause
  exit /b 1
)
echo Compiled OK. The classes are in the out folder.
pause
