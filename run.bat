@echo off
chcp 65001 >nul
set "APP_DIR=%~dp0"
if not exist "%APP_DIR%target\restguard.jar" (
    echo [错误] 未找到 restguard.jar，请先执行 mvn clean package
    pause
    exit /b 1
)
start "" javaw -jar "%APP_DIR%target\restguard.jar" %*
echo RestGuard 已在后台启动，可查看系统托盘图标。
timeout /t 2 /nobreak >nul 2>nul
