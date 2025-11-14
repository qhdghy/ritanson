@echo off
chcp 65001 >nul
echo ========================================
echo 生成Android手机可安装的证书包（交互式）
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

REM 检查证书文件是否存在
if not exist "backend\cert\server.crt" (
    echo [错误] 证书文件不存在: backend\cert\server.crt
    echo 请先运行 scripts\setup_https.bat 生成证书
    pause
    exit /b 1
)

if not exist "backend\cert\server.key" (
    echo [错误] 私钥文件不存在: backend\cert\server.key
    echo 请先运行 scripts\setup_https.bat 生成证书
    pause
    exit /b 1
)

echo [1/3] 请输入证书包密码
echo.
echo 提示：这个密码在Android手机上安装证书时需要输入
echo       建议使用简单密码，如：123456、changeit、空密码等
echo.
set /p CERT_PASSWORD="请输入密码（直接回车使用空密码）: "

echo.
echo [2/3] 正在生成Android可安装的证书包（PKCS12格式）...

REM 生成PKCS12格式的证书包
if "%CERT_PASSWORD%"=="" (
    echo. | openssl pkcs12 -export -in backend\cert\server.crt -inkey backend\cert\server.key -out backend\cert\server-for-android.p12 -name "DevServer" -passout pass: 2>nul
) else (
    echo %CERT_PASSWORD% | openssl pkcs12 -export -in backend\cert\server.crt -inkey backend\cert\server.key -out backend\cert\server-for-android.p12 -name "DevServer" -password stdin 2>nul
)

if %ERRORLEVEL% NEQ 0 (
    echo [错误] 证书包生成失败
    pause
    exit /b 1
)

echo.
echo [3/3] 证书包生成成功！
echo.
echo ========================================
echo 证书文件位置：
echo ========================================
echo   backend\cert\server-for-android.p12
echo.
echo ========================================
echo 安装密码：
echo ========================================
if "%CERT_PASSWORD%"=="" (
    echo   空密码（直接点击确定）
) else (
    echo   %CERT_PASSWORD%
)
echo.
echo ========================================
echo Android手机安装步骤：
echo ========================================
echo 1. 将 server-for-android.p12 文件传输到手机
echo    （可通过微信文件传输助手发送给自己）
echo.
echo 2. 在手机上打开文件管理器，找到 server-for-android.p12 文件
echo.
echo 3. 点击文件，系统会提示安装证书
echo.
if "%CERT_PASSWORD%"=="" (
    echo 4. 密码留空，直接点击确定
) else (
    echo 4. 输入密码：%CERT_PASSWORD%
)
echo.
echo 5. 输入证书名称（可选，如"开发服务器"）
echo.
echo 6. 选择"用于 VPN 和应用"（重要！）
echo.
echo 7. 点击确定完成安装
echo.
echo 8. 安装完成后，完全关闭微信小程序，重新进入
echo.
pause

