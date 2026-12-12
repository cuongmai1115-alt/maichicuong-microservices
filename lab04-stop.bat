@echo off
taskkill /FI "WINDOWTITLE eq order-service*" /T /F
for /f "tokens=5" %%p in ('netstat -ano ^| findstr ":8082 " ^| findstr LISTENING') do taskkill /PID %%p /T /F
timeout /t 2 /nobreak >nul
