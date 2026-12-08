@echo off
title Jev Multi-Model Harness Server
cd /d "%~dp0"

echo =============================================================
echo      Starting Jev Multi-Model Harness Server (Production)
echo =============================================================
echo.

:: Automatically kill any old stuck processes on port 8080
for /f "tokens=5" %%a in ('netstat -aon ^| findstr :8080 ^| findstr LISTENING') do (
    echo [*] Clearing old process on port 8080 (PID %%a)...
    taskkill /F /PID %%a >nul 2>&1
)

echo [*] Server is starting on port 8080...
for /f "tokens=2 delims=:" %%i in ('ipconfig ^| findstr /i "IPv4"') do (
    echo [*] Phone can connect to: http:%%i:8080
)
echo.

python server.py

pause
