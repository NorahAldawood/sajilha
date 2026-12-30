@echo off
chcp 65001 >nul
title Sajjilha
cd /d "%~dp0"
echo.
echo ==== Sajjilha - local start ====
echo.
where docker >nul 2>nul
if errorlevel 1 (
  echo [X] Docker is not installed. Install Docker Desktop first:
  echo     https://www.docker.com/products/docker-desktop/
  pause
  exit /b 1
)
docker info >nul 2>nul
if errorlevel 1 (
  echo [X] Docker Desktop is not running. Open Docker Desktop, wait until it says "Engine running", then run this file again.
  pause
  exit /b 1
)
if not exist ".env" (
  powershell -NoProfile -ExecutionPolicy Bypass -File "scripts\make-env.ps1"
  if errorlevel 1 (
    echo [X] Could not create .env. Copy .env.example to .env and fill it in by hand.
    pause
    exit /b 1
  )
)
echo Building and starting (the first time takes several minutes)...
echo When you see "Started SajjilhaApplication", open:  http://localhost:8080
echo To stop: close this window, or press Ctrl+C.
echo.
start "" /min powershell -NoProfile -Command "for($i=0;$i -lt 600;$i++){try{Invoke-WebRequest -UseBasicParsing http://localhost:8080/actuator/health -TimeoutSec 2 | Out-Null; Start-Process 'http://localhost:8080'; break}catch{Start-Sleep 3}}"
docker compose up --build
pause
