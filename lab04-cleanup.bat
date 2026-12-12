@echo off
cd /d "%~dp0"
taskkill /FI "WINDOWTITLE eq order-service*" /T /F >nul 2>&1
for /f "tokens=5" %%p in ('netstat -ano ^| findstr ":8082 " ^| findstr LISTENING') do taskkill /PID %%p /T /F >nul 2>&1
timeout /t 2 /nobreak >nul
del /q lab04-start.bat lab04-start-consumer-off.bat lab04-stop.bat 2>nul
(goto) 2>nul & del "%~f0"
