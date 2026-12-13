@echo off
setlocal
cd /d "%~dp0"

set APP_PORT=8080
set FRONTEND_PORT=3000
if exist ".run-port" (
    for /f "tokens=1,2" %%a in (.run-port) do (
        set APP_PORT=%%a
        set FRONTEND_PORT=%%b
    )
)

echo Stopping backend (port %APP_PORT%) and frontend (port %FRONTEND_PORT%) ...

call :killport %APP_PORT%
call :killport %FRONTEND_PORT%

echo.
echo Done. Ports should be free now.
pause
exit /b 0

:killport
for /f "tokens=5" %%a in ('netstat -ano ^| findstr /C:":%~1 " ^| findstr /C:"LISTENING"') do (
    echo   killing PID %%a on port %~1
    taskkill /PID %%a /T /F >nul 2>&1
)
exit /b 0