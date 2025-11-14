@echo off
chcp 65001 >nul
echo ========================================
echo 获取mkcert CA证书（用于手机安装）
echo ========================================
echo.

for /f "delims=" %%i in ('mkcert -CAROOT') do set CAROOT=%%i

if "%CAROOT%"=="" (
    echo [错误] 无法获取CA证书路径
    pause
    exit /b 1
)

echo CA证书位置: %CAROOT%
echo.

if exist "%CAROOT%\rootCA.pem" (
    copy "%CAROOT%\rootCA.pem" "backend\cert\rootCA.crt" >nul
    echo [成功] CA证书已复制到: backend\cert\rootCA.crt
    echo.
    echo ========================================
    echo 下一步：在手机上安装CA证书
    echo ========================================
    echo 1. 将 backend\cert\rootCA.crt 传输到手机
    echo 2. 在手机上安装此CA证书（不是服务器证书！）
    echo 3. Android: 选择"用于VPN和应用"
    echo 4. iOS: 设置 → 通用 → 关于本机 → 证书信任设置
    echo.
) else (
    echo [错误] 未找到CA证书文件
)

pause

