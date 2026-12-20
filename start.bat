@echo off
cd /d "%~dp0"
if not exist logs mkdir logs

rem ============ 1. Backend Port ============
set "APP_PORT="
set /a p=8080
:scan_backend
curl -s --max-time 1 "http://localhost:%p%/restCase2/health" | findstr /C:"delivery-order" >nul
if not errorlevel 1 goto reuse_backend
set /a p+=1
if %p% LEQ 8095 goto scan_backend

set "APP_PORT=8080"
:pick_app
netstat -ano | findstr /R /C:":%APP_PORT% .*LISTENING" >nul
if errorlevel 1 goto start_backend
set /a APP_PORT+=1
if %APP_PORT% GTR 8120 goto no_port
goto pick_app

:reuse_backend
set "APP_PORT=%p%"
echo [i] backend already running on port %APP_PORT%, reuse it.
powershell -NoProfile -Command "$c=Get-NetTCPConnection -LocalPort %APP_PORT% -State Listen -EA SilentlyContinue; if($c){ $c[0].OwningProcess }" > "%~dp0.run-pid-backend"
goto frontend

:start_backend
if not exist "%~dp0application-local.yml" if not defined DB_PASSWORD goto missing_secrets
echo [1/3] starting backend on port %APP_PORT% ...
start "backend-%APP_PORT%" cmd /c "cd /d "%~dp0backend" && mvnw.cmd -q spring-boot:run -Dspring-boot.run.arguments=--server.port=%APP_PORT% > "%~dp0logs\backend.log" 2>&1"

echo [2/3] waiting for backend ...
set /a tries=0
:waitbackend
ping -n 4 127.0.0.1 >nul
curl -s --max-time 3 "http://localhost:%APP_PORT%/restCase2/health" | findstr /C:"delivery-order" >nul
if not errorlevel 1 goto backend_ready
set /a tries+=1
if %tries% GEQ 45 goto backend_timeout
goto waitbackend

:backend_timeout
echo.
echo [ERROR] backend did not start. See: logs\backend.log
echo         Common reasons: MySQL not running / database not initialized / port in use
type "%~dp0logs\backend.log" 2>nul | findstr /C:"ERROR" /C:"Exception" /C:"Caused by" | more +0
pause
exit /b 1

:backend_ready
echo       backend is up.
powershell -NoProfile -Command "$c=Get-NetTCPConnection -LocalPort %APP_PORT% -State Listen -EA SilentlyContinue; if($c){ $c[0].OwningProcess }" > "%~dp0.run-pid-backend"

rem ============ 2. Frontend Port ============
:frontend
set "FRONTEND_PORT="
set /a q=3000
:scan_frontend
curl -s --max-time 1 -o nul "http://localhost:%q%/" 
if not errorlevel 1 goto reuse_frontend
set /a q+=1
if %q% LEQ 3010 goto scan_frontend

set "FRONTEND_PORT=3000"
:pick_fe
netstat -ano | findstr /R /C:":%FRONTEND_PORT% .*LISTENING" >nul
if errorlevel 1 goto start_frontend
set /a FRONTEND_PORT+=1
if %FRONTEND_PORT% GTR 3020 goto no_port
goto pick_fe

:reuse_frontend
set "FRONTEND_PORT=%q%"
echo [i] frontend already running on port %FRONTEND_PORT%, reuse it.
goto open

:start_frontend
echo [3/3] starting frontend on port %FRONTEND_PORT% ...
start "frontend-%FRONTEND_PORT%" cmd /c "cd /d "%~dp0frontend" && set VITE_API_TARGET=http://localhost:%APP_PORT% && npm run dev -- --port %FRONTEND_PORT% > "%~dp0logs\frontend.log" 2>&1"
set /a ft=0
:waitfront
ping -n 3 127.0.0.1 >nul
curl -s -o nul --max-time 2 "http://localhost:%FRONTEND_PORT%/"
if not errorlevel 1 goto open
set /a ft+=1
if %ft% GEQ 30 goto open
goto waitfront
powershell -NoProfile -Command "$c=Get-NetTCPConnection -LocalPort %FRONTEND_PORT% -State Listen -EA SilentlyContinue; if($c){ $c[0].OwningProcess }" > "%~dp0.run-pid-frontend"

:open
> "%~dp0.run-port" echo %APP_PORT% %FRONTEND_PORT%
echo.
echo ==========================================
echo   backend : http://localhost:%APP_PORT%/restCase2
echo   frontend: http://localhost:%FRONTEND_PORT%
echo   accounts: admin / merchant / customer   (abc123)
echo   logs    : logs\backend.log  logs\frontend.log
echo   stop    : double click stop.bat
echo ==========================================
start "" "http://localhost:%FRONTEND_PORT%"
pause
exit /b 0

:missing_secrets
echo.
echo [ERROR] application-local.yml not found in the repository root.
echo         The backend needs DB_PASSWORD and JWT_SECRET to start. They are never stored in the repository.
echo         Fix: create application-local.yml next to start.bat and fill in the two values listed in .env.example,
echo              or set them as environment variables. See README "Run steps", step 1.
pause
exit /b 1

:no_port
echo [ERROR] no free port found (8080-8120 / 3000-3020 all busy).
pause
exit /b 1
