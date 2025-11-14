@echo off
REM ==========================================
REM 三角洲抽奖小程序 - 数据库初始化脚本 (Windows)
REM ==========================================

echo ==========================================
echo 数据库初始化
echo ==========================================
echo.

REM 提示输入密码
set /p MYSQL_PASSWORD="请输入 MySQL root 密码: "

echo.
echo 正在创建数据库...

REM 创建数据库
mysql -u root -p%MYSQL_PASSWORD% -e "CREATE DATABASE IF NOT EXISTS ritanson CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;" 2>nul

if %errorlevel% == 0 (
    echo [OK] 数据库创建成功
) else (
    echo [ERROR] 数据库创建失败，请检查密码是否正确
    pause
    exit /b 1
)

echo.
echo 正在执行初始化脚本...

REM 执行初始化脚本
mysql -u root -p%MYSQL_PASSWORD% < scripts\init-db.sql

if %errorlevel% == 0 (
    echo [OK] 数据库初始化成功
    echo.
    echo 正在验证数据库...
    mysql -u root -p%MYSQL_PASSWORD% -e "USE ritanson; SHOW TABLES;"
    echo.
    echo ==========================================
    echo 数据库初始化完成！
    echo ==========================================
) else (
    echo [ERROR] 数据库初始化失败
    pause
    exit /b 1
)

pause

