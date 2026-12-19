@echo off
cd /d "%~dp0"
echo Stopping delivery-order ...

if exist ".run-pid-backend" (
    for /f %%a in (.run-pid-backend) do (
        echo   killing backend PID %%a
        taskkill /PID %%a /T /F >nul 2>&1
    )
)
if exist ".run-pid-frontend" (
    for /f %%a in (.run-pid-frontend) do (
        echo   killing frontend PID %%a
        taskkill /PID %%a /T /F >nul 2>&1
    )
)
del ".run-pid-backend" ".run-pid-frontend" >nul 2>&1

rem 再按记录下来的端口，结束仍占用的 java / node（只认这两种进程，Steam 之类不会动）
if exist ".run-port" (
    for /f "tokens=1,2" %%a in (.run-port) do (
        call :killport %%a
        call :killport %%b
    )
)
del ".run-port" >nul 2>&1

echo Done.
pause
exit /b 0

:killport
for /f "tokens=5" %%p in ('netstat -ano ^| findstr /C:":%~1 " ^| findstr /C:"LISTENING"') do (
    powershell -NoProfile -Command "$pr=Get-Process -Id %%p -ErrorAction SilentlyContinue; if($pr -and ($pr.ProcessName -eq 'java' -or $pr.ProcessName -eq 'node')){ Write-Host ('  freeing port %~1: ' + $pr.ProcessName + ' PID ' + %%p); Stop-Process -Id %%p -Force }"
)
exit /b 0