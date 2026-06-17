@echo off
chcp 936 >nul
title CustomerServiceOfAI Frontend

echo ========================================
echo CustomerServiceOfAI Frontend Start Script
echo ========================================
echo.

echo Checking Python installation...
python --version >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] Python not found, please install Python first
    echo Download: https://www.python.org/downloads/
    pause
    exit /b 1
)

echo [SUCCESS] Python detected, starting frontend server...
echo.

echo Server addresses:
echo - Login page: http://localhost:8888/auth.html
echo - Chat page: http://localhost:8888/chat.html
echo.
echo Notice: Backend API must run on http://localhost:8081
echo.

echo Starting server, press Ctrl+C to shut down
echo.

cd frontend
python -m http.server 8888

echo.
echo Frontend server stopped
pause