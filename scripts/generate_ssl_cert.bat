@echo off
REM 生成自签名SSL证书用于开发环境
REM 需要安装OpenSSL，如果没有安装，可以从 https://slproweb.com/products/Win32OpenSSL.html 下载

echo 正在生成自签名SSL证书...

REM 检查是否安装了OpenSSL
where openssl >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo 错误：未找到OpenSSL，请先安装OpenSSL
    echo 下载地址：https://slproweb.com/products/Win32OpenSSL.html
    pause
    exit /b 1
)

REM 创建证书目录
if not exist "backend\cert" mkdir backend\cert

REM 生成私钥和证书
openssl req -x509 -newkey rsa:4096 -keyout backend\cert\server.key -out backend\cert\server.crt -days 365 -nodes -subj "/CN=192.168.0.145"

if %ERRORLEVEL% EQU 0 (
    echo 证书生成成功！
    echo 证书文件：backend\cert\server.crt
    echo 私钥文件：backend\cert\server.key
    echo.
    echo 注意：这是自签名证书，浏览器会显示"不安全"警告，这是正常的。
    echo 在真机调试时，需要在手机上安装证书或忽略证书警告。
) else (
    echo 证书生成失败！
    pause
    exit /b 1
)

pause

