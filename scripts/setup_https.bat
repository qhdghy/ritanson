@echo off
chcp 65001 >nul
echo ========================================
echo HTTPS证书生成和配置脚本
echo ========================================
echo.

REM 检查OpenSSL
where openssl >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo [错误] 未找到OpenSSL
    echo.
    echo 请先安装OpenSSL：
    echo 1. 访问 https://slproweb.com/products/Win32OpenSSL.html
    echo 2. 下载并安装 Win64 OpenSSL
    echo 3. 安装时选择"Copy OpenSSL DLLs to The Windows System directory"
    echo 4. 重新运行此脚本
    echo.
    pause
    exit /b 1
)

echo [1/3] 创建证书目录...
if not exist "backend\src\main\resources\cert" mkdir backend\src\main\resources\cert
if not exist "backend\cert" mkdir backend\cert

echo [2/3] 生成证书和私钥...
openssl req -x509 -newkey rsa:4096 -keyout backend\cert\server.key -out backend\cert\server.crt -days 365 -nodes -subj "/CN=192.168.0.145" 2>nul

if %ERRORLEVEL% NEQ 0 (
    echo [错误] 证书生成失败
    pause
    exit /b 1
)

echo [3/3] 转换为PKCS12格式（Spring Boot需要）...
echo changeit | openssl pkcs12 -export -in backend\cert\server.crt -inkey backend\cert\server.key -out backend\src\main\resources\cert\server.p12 -name server -password stdin 2>nul

if %ERRORLEVEL% NEQ 0 (
    echo [错误] PKCS12转换失败
    pause
    exit /b 1
)

echo.
echo ========================================
echo 证书生成成功！
echo ========================================
echo.
echo 证书文件位置：
echo   - backend\src\main\resources\cert\server.p12
echo   - backend\cert\server.crt
echo   - backend\cert\server.key
echo.
echo 下一步：
echo 1. 设置环境变量启用HTTPS：
echo    set SSL_ENABLED=true
echo.
echo 2. 重启后端服务
echo.
echo 3. 在小程序中配置API地址为：
echo    https://192.168.0.145:8080/api
echo.
echo 注意：由于是自签名证书，手机上会显示"不安全"警告，
echo       需要手动信任证书或点击"继续访问"。
echo.
pause

