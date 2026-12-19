@echo off
cd /d "%~dp0"
where javac >nul 2>nul
if errorlevel 1 (
  echo ERROR: javac was not found. Install a JDK, not only a JRE, then open a NEW window.
  echo Download: https://adoptium.net
  exit /b 1
)
if not exist out mkdir out
javac -d out src\*.java
if errorlevel 1 (
  echo COMPILE FAILED. Read the errors above.
  exit /b 1
)
exit /b 0
