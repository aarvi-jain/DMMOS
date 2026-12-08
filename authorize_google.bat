@echo off
title Google Workspace Authorization for Jev
cd /d "%~dp0harness_server"

echo =============================================================
echo   Connecting Jev to your Google Account (Gmail + Calendar)
echo   Using credentials: kperson.json
echo =============================================================
echo.

python setup_google_auth.py

echo.
pause
