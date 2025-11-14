@echo off
chcp 65001 >nul
echo ========================================
echo 使用mkcert生成受信任的本地证书
echo ========================================
echo.

REM 检查mkcert是否安装
where mkcert >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo [错误] 未找到mkcert
    echo.
    echo 请先安装mkcert：
    echo.
    echo Windows (使用Chocolatey):
    echo   choco install mkcert
    echo.
    echo Windows (使用Scoop):
    echo   scoop bucket add extras
    echo   scoop install mkcert
    echo.
    echo 或手动下载：
    echo   https://github.com/FiloSottile/mkcert/releases
    echo.
    pause
    exit /b 1
)

echo [1/4] 检查本地CA是否已安装...
mkcert -install >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    echo   本地CA已安装
) else (
    echo   正在安装本地CA...
    mkcert -install
    if %ERRORLEVEL% NEQ 0 (
        echo [错误] 安装本地CA失败
        pause
        exit /b 1
    )
)

echo.
echo [2/4] 获取当前IP地址...
for /f "tokens=2 delims=:" %%a in ('ipconfig ^| findstr /i "IPv4"') do (
    set IP=%%a
    goto :found
)
:found
set IP=%IP:~1%
echo   检测到IP地址: %IP%

echo.
echo [3/4] 生成证书...
mkcert -key-file backend\cert\server.key -cert-file backend\cert\server.crt %IP% localhost 127.0.0.1 ::1

if %ERRORLEVEL% NEQ 0 (
    echo [错误] 证书生成失败
    pause
    exit /b 1
)

echo.
echo [4/4] 转换为PKCS12格式（Spring Boot需要）...
echo changeit | openssl pkcs12 -export -in backend\cert\server.crt -inkey backend\cert\server.key -out backend\src\main\resources\cert\server.p12 -name server -password stdin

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
echo ========================================
echo 下一步：在手机上安装CA证书
echo ========================================
echo.
echo 1. 查找CA证书位置：
echo    mkcert -CAROOT
echo.
echo 2. 将 rootCA.pem 重命名为 rootCA.crt
echo.
echo 3. 传输到手机并安装：
echo    - Android: 选择"用于VPN和应用"
echo    - iOS: 设置 → 通用 → 关于本机 → 证书信任设置
echo.
echo 4. 重启后端服务：
echo    cd backend
echo    mvn spring-boot:run
echo.
echo 5. 在小程序中配置API地址：
echo    https://%IP%:8080/api
echo.
pause

