@echo off
start "backend-8081"  /d "C:\Users\ruis\Documents\session-hw\backend"  cmd /k "mvnw.cmd spring-boot:run -Dspring-boot.run.arguments=--server.port=8081"
start "frontend-3000" /d "C:\Users\ruis\Documents\session-hw\frontend" cmd /k "set VITE_API_TARGET=http://localhost:8081 && call npm run dev -- --port 3000"
start "" "http://localhost:3000"
