@echo off
chcp 65001 >nul
echo ========================================
echo 切换到HTTP模式（临时禁用HTTPS）
echo ========================================
echo.
echo 此脚本将设置环境变量，禁用HTTPS
echo 仅用于开发调试，生产环境必须使用HTTPS！
echo.
echo 按任意键继续，或按Ctrl+C取消...
pause >nul

echo.
echo [1/2] 设置环境变量 SSL_ENABLED=false...
set SSL_ENABLED=false
setx SSL_ENABLED false >nul 2>&1

echo [2/2] 环境变量已设置
echo.
echo ========================================
echo 下一步操作：
echo ========================================
echo 1. 重启后端服务（如果正在运行，请先停止）
echo 2. 运行: cd backend ^&^& mvn spring-boot:run
echo 3. 在小程序中修改API地址为: http://192.168.0.145:8080/api
echo.
echo 注意：当前PowerShell会话已设置环境变量
echo       如果使用新的命令行窗口，环境变量会自动生效
echo.
pause

