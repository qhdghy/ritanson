@echo off
REM ==========================================
REM 三角洲抽奖小程序 - 环境检查脚本 (Windows)
REM ==========================================

echo ==========================================
echo 三角洲抽奖小程序 - 环境检查
echo ==========================================
echo.

set ERROR_COUNT=0
set WARNING_COUNT=0

REM 1. 检查 Java 环境
echo 1. Java 环境检查
echo ----------------------------------------
java -version >nul 2>&1
if %errorlevel% == 0 (
    echo [OK] Java: 已安装
    java -version 2>&1 | findstr /C:"version"
) else (
    echo [ERROR] Java: 未安装
    set /a ERROR_COUNT+=1
)

where mvn >nul 2>&1
if %errorlevel% == 0 (
    echo [OK] Maven: 已安装
    mvn -version
) else (
    where gradle >nul 2>&1
    if %errorlevel% == 0 (
        echo [OK] Gradle: 已安装
        gradle -version
    ) else (
        echo [WARNING] Maven 或 Gradle: 未安装
        set /a WARNING_COUNT+=1
    )
)
echo.

REM 2. 检查 Node.js 环境
echo 2. Node.js 环境检查（小程序开发）
echo ----------------------------------------
where node >nul 2>&1
if %errorlevel% == 0 (
    echo [OK] Node.js: 已安装
    node -v
    where npm >nul 2>&1
    if %errorlevel% == 0 (
        echo [OK] npm: 已安装
        npm -v
    ) else (
        echo [WARNING] npm: 未安装
        set /a WARNING_COUNT+=1
    )
) else (
    echo [WARNING] Node.js: 未安装（小程序开发需要）
    set /a WARNING_COUNT+=1
)
echo.

REM 3. 检查数据库环境
echo 3. 数据库环境检查
echo ----------------------------------------
where mysql >nul 2>&1
if %errorlevel% == 0 (
    echo [OK] MySQL: 已安装
    mysql --version
) else (
    echo [WARNING] MySQL: 未安装或未在 PATH 中
    set /a WARNING_COUNT+=1
)
echo.

REM 4. 检查 Redis 环境
echo 4. Redis 环境检查
echo ----------------------------------------
where redis-cli >nul 2>&1
if %errorlevel% == 0 (
    redis-cli ping >nul 2>&1
    if %errorlevel% == 0 (
        echo [OK] Redis: 已启动并可连接
    ) else (
        echo [WARNING] Redis: 未启动或无法连接
        set /a WARNING_COUNT+=1
    )
) else (
    echo [WARNING] Redis: 未安装或未在 PATH 中
    set /a WARNING_COUNT+=1
)
echo.

REM 5. 检查 Git
echo 5. Git 环境检查
echo ----------------------------------------
where git >nul 2>&1
if %errorlevel% == 0 (
    echo [OK] Git: 已安装
    git --version
) else (
    echo [ERROR] Git: 未安装
    set /a ERROR_COUNT+=1
)
echo.

REM 6. 检查配置文件
echo 6. 配置文件检查
echo ----------------------------------------
if exist "backend\src\main\resources\application.yml" (
    echo [OK] Spring Boot 配置文件: 已创建
) else (
    echo [WARNING] Spring Boot 配置文件: 未创建
    set /a WARNING_COUNT+=1
)

if exist ".env" (
    echo [OK] 环境变量文件: 已创建
) else (
    echo [WARNING] 环境变量文件: 未创建（可选）
    set /a WARNING_COUNT+=1
)

if exist "scripts\init-db.sql" (
    echo [OK] 数据库初始化脚本: 已创建
) else (
    echo [WARNING] 数据库初始化脚本: 未创建
    set /a WARNING_COUNT+=1
)
echo.

REM 7. 检查微信开发者工具
echo 7. 微信开发者工具检查
echo ----------------------------------------
if exist "%LOCALAPPDATA%\微信开发者工具" (
    echo [OK] 微信开发者工具: 可能已安装
) else (
    echo [WARNING] 微信开发者工具: 未检测到（请手动检查）
    set /a WARNING_COUNT+=1
)
echo.

REM 总结
echo ==========================================
echo 检查完成
echo ==========================================
if %ERROR_COUNT% == 0 (
    if %WARNING_COUNT% == 0 (
        echo [OK] 所有检查通过！环境准备完成。
        exit /b 0
    ) else (
        echo [WARNING] 有 %WARNING_COUNT% 个警告，但可以继续开发。
        exit /b 0
    )
) else (
    echo [ERROR] 有 %ERROR_COUNT% 个错误，%WARNING_COUNT% 个警告，请先解决错误。
    exit /b 1
)

