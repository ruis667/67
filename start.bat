@echo off
cd /d "%~dp0"

rem ---- 端口：默认 8080 / 3000，被占用就往后找 ----
set "APP_PORT=8080"
:pick_app
netstat -ano | findstr /R /C:":%APP_PORT% .*LISTENING" >nul
if errorlevel 1 goto app_ok
set /a APP_PORT+=1
if %APP_PORT% GTR 8120 goto no_port
goto pick_app
:app_ok

set "FRONTEND_PORT=3000"
:pick_fe
netstat -ano | findstr /R /C:":%FRONTEND_PORT% .*LISTENING" >nul
if errorlevel 1 goto fe_ok
set /a FRONTEND_PORT+=1
if %FRONTEND_PORT% GTR 3020 goto no_port
goto pick_fe
:fe_ok

echo ==========================================
echo   Canteen Ordering System - one click
echo   backend : http://localhost:%APP_PORT%/restCase2
echo   frontend: http://localhost:%FRONTEND_PORT%
echo ==========================================
echo.

> "%~dp0.run-port" echo %APP_PORT% %FRONTEND_PORT%

netstat -ano | findstr /R /C:":3306 .*LISTENING" >nul
if errorlevel 1 (
    echo [WARN] port 3306 is not listening. Is MySQL running?
    echo.
)

echo [1/3] starting backend on port %APP_PORT% ...
start "backend-%APP_PORT%" cmd /c "cd /d "%~dp0backend" && mvnw.cmd -q spring-boot:run -Dspring-boot.run.arguments=--server.port=%APP_PORT%"

echo [2/3] waiting for backend ...
set /a tries=0
:waitbackend
ping -n 4 127.0.0.1 >nul
curl -s --max-time 3 "http://localhost:%APP_PORT%/restCase2/health" | findstr /C:"canteen-order" >nul
if not errorlevel 1 goto backend_ready
set /a tries+=1
if %tries% GEQ 45 goto backend_timeout
goto waitbackend

:backend_timeout
echo [ERROR] backend did not start in time. Check the "backend-%APP_PORT%" window.
pause
exit /b 1

:backend_ready
echo       backend is up.

echo [3/3] starting frontend on port %FRONTEND_PORT% ...
start "frontend-%FRONTEND_PORT%" cmd /c "cd /d "%~dp0frontend" && set VITE_API_TARGET=http://localhost:%APP_PORT% && npm run dev -- --port %FRONTEND_PORT%"

ping -n 7 127.0.0.1 >nul
start "" "http://localhost:%FRONTEND_PORT%"

echo.
echo Running:
echo   frontend: http://localhost:%FRONTEND_PORT%
echo   backend : http://localhost:%APP_PORT%/restCase2
echo.
echo Demo accounts (password: abc123) : admin / canteen / customer
echo Stop services: double click stop.bat
echo Force a port:  set APP_PORT=8090 ^&^& start.bat
pause
exit /b 0

:no_port
echo [ERROR] no free port found (8080-8120 / 3000-3020 are all in use).
pause
exit /b 1