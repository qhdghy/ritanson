@echo off
chcp 65001 >nul
echo ========================================
echo 切换到HTTPS模式（启用HTTPS）
echo ========================================
echo.

echo [1/2] 设置环境变量 SSL_ENABLED=true...
set SSL_ENABLED=true
setx SSL_ENABLED true >nul 2>&1

echo [2/2] 环境变量已设置
echo.
echo ========================================
echo 下一步操作：
echo ========================================
echo 1. 重启后端服务（如果正在运行，请先停止）
echo 2. 运行: cd backend ^&^& mvn spring-boot:run
echo 3. 在小程序中修改API地址为: https://192.168.0.145:8080/api
echo 4. 在手机上安装证书（参考文档）
echo.
echo 注意：当前PowerShell会话已设置环境变量
echo       如果使用新的命令行窗口，环境变量会自动生效
echo.
pause

