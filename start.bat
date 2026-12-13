@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

if "%APP_PORT%"=="" set APP_PORT=8080
if "%FRONTEND_PORT%"=="" set FRONTEND_PORT=3000
> "%~dp0.run-port" echo %APP_PORT% %FRONTEND_PORT%

echo ==========================================
echo   Canteen Ordering System - one click
echo   backend : http://localhost:%APP_PORT%/restCase2
echo   frontend: http://localhost:%FRONTEND_PORT%
echo ==========================================
echo.

rem ---- 0. MySQL check (warn only) ----
netstat -ano | findstr /R /C:":3306 .*LISTENING" >nul
if errorlevel 1 (
    echo [WARN] port 3306 is not listening. Is MySQL running?
    echo        Run schema.sql and data.sql first if the database is empty.
    echo.
)

rem ---- 1. start backend with Maven Wrapper ----
echo [1/3] starting backend on port %APP_PORT% ...
start "backend-%APP_PORT%" cmd /c "cd /d "%~dp0backend" && mvnw.cmd -q spring-boot:run -Dspring-boot.run.arguments=--server.port=%APP_PORT%"

rem ---- 2. wait until backend answers (about 120s at most) ----
echo [2/3] waiting for backend ...
set /a tries=0
:waitbackend
ping -n 4 127.0.0.1 >nul
curl -s -o NUL --max-time 2 "http://localhost:%APP_PORT%/restCase2/dishes"
if not errorlevel 1 goto backend_ready
set /a tries+=1
if !tries! GEQ 40 goto backend_timeout
goto waitbackend

:backend_timeout
echo [WARN] backend did not answer in 120s. Check the "backend-%APP_PORT%" window.
goto startfront

:backend_ready
echo       backend is up.

:startfront
rem ---- 3. start frontend, proxy to the backend port above ----
echo [3/3] starting frontend on port %FRONTEND_PORT% ...
start "frontend-%FRONTEND_PORT%" cmd /c "cd /d "%~dp0frontend" && set VITE_API_TARGET=http://localhost:%APP_PORT% && npm run dev -- --port %FRONTEND_PORT%"

ping -n 7 127.0.0.1 >nul
start "" "http://localhost:%FRONTEND_PORT%"

echo.
echo Running:
echo   frontend: http://localhost:%FRONTEND_PORT%
echo   backend : http://localhost:%APP_PORT%/restCase2
echo.
echo Demo accounts (password: abc123) :
echo   admin / canteen / customer
echo.
echo Stop services: double click stop.bat
echo Use another port: set APP_PORT=8081 ^&^& start.bat
endlocal
