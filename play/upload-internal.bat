@echo off
set PATH=C:\Program Files\nodejs;%PATH%
cd /d "%~dp0\.."
echo Uploading to Play internal testing...
node play\upload-internal.js
if errorlevel 1 (
  echo.
  echo Failed. Invite service account in Play Console first:
  echo play-console-upload@lumina-sudoku-80585.iam.gserviceaccount.com
  pause
  exit /b 1
)
pause
