@echo off
echo Stopping canteen-order backend / frontend ...

rem 只结束「本项目」的进程：
rem   - spring-boot:run 拉起的外层 java（命令行里有 session-hw）
rem   - 真正跑应用的 java（命令行里有 org.example.DemoApplication）
rem   - vite 的 node（命令行里有 session-hw）
rem 不会误杀 Steam、其他 Node 或 IDE。
powershell -NoProfile -Command "Get-CimInstance Win32_Process | Where-Object { $_.CommandLine -and $_.CommandLine -match 'session-hw|DemoApplication' -and ($_.Name -eq 'java.exe' -or $_.Name -eq 'node.exe') } | ForEach-Object { Write-Host ('  killing ' + $_.Name + ' PID ' + $_.ProcessId); Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }"

echo.
echo Done.
pause