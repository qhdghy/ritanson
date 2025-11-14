@echo off
chcp 65001 >nul
echo ========================================
echo 创建云托管部署压缩包
echo ========================================
echo.

REM 检查Dockerfile是否存在
if not exist "backend\Dockerfile" (
    echo [错误] 未找到 Dockerfile 文件
    echo 请确认 backend\Dockerfile 存在
    pause
    exit /b 1
)

REM 检查JAR文件是否存在
set JAR_FILE=
for %%f in (backend\target\ritanson-backend-*.jar) do set JAR_FILE=%%f

if "%JAR_FILE%"=="" (
    echo [警告] 未找到JAR文件，需要先打包
    echo.
    echo 正在打包JAR...
    cd backend
    call mvn clean package -DskipTests
    cd ..
    
    REM 再次检查
    for %%f in (backend\target\ritanson-backend-*.jar) do set JAR_FILE=%%f
    if "%JAR_FILE%"=="" (
        echo [错误] JAR打包失败
        pause
        exit /b 1
    )
)

echo [1/3] 检查文件...
echo   - Dockerfile: 存在
echo   - JAR文件: %JAR_FILE%
echo.

echo [2/3] 创建临时目录...
if exist "backend-deploy-temp" rmdir /s /q "backend-deploy-temp"
mkdir "backend-deploy-temp"

echo [3/3] 复制必要文件...
copy "backend\Dockerfile" "backend-deploy-temp\Dockerfile" >nul
copy "backend\pom.xml" "backend-deploy-temp\pom.xml" >nul

REM 创建target目录
if not exist "backend-deploy-temp\target" mkdir "backend-deploy-temp\target"
copy "%JAR_FILE%" "backend-deploy-temp\target\" >nul

REM 复制静态资源文件（miniprogram/assets目录）
if exist "backend\miniprogram\assets" (
    echo    - 复制静态资源文件...
    xcopy "backend\miniprogram\assets" "backend-deploy-temp\miniprogram\assets\" /E /I /Y >nul
)

echo.
echo [完成] 正在创建压缩包...

REM 删除旧的压缩包
if exist "backend-deploy.zip" del "backend-deploy.zip"

REM 使用 Python 创建ZIP，强制使用Unix路径分隔符
echo 正在创建压缩包...
python -c "import os, zipfile; base='backend-deploy-temp'; zip_path='backend-deploy.zip'; zf=zipfile.ZipFile(zip_path, 'w', zipfile.ZIP_DEFLATED); [zf.write(os.path.join(root, filename), os.path.relpath(os.path.join(root, filename), base).replace(os.sep,'/')) for root, _, files in os.walk(base) for filename in files]; zf.close()"
set ZIP_EXIT=%ERRORLEVEL%

if %ZIP_EXIT% NEQ 0 (
    echo [错误] 压缩包生成失败，请确认系统已安装 Python
    pause
    exit /b 1
) else (
    echo [成功] 压缩包已生成: backend-deploy.zip
)

REM 清理临时目录
rmdir /s /q "backend-deploy-temp"

echo.
echo ========================================
echo 压缩包创建成功！
echo ========================================
echo.
echo 文件位置：backend-deploy.zip
echo.
echo 压缩包内容：
echo   - Dockerfile
echo   - pom.xml
echo   - target/ritanson-backend-*.jar
echo   - miniprogram/assets/ (静态资源文件)
echo.
echo ========================================
echo 下一步操作：
echo ========================================
echo 1. 在云托管页面，上传方式选择"压缩包"
echo 2. 选择文件：backend-deploy.zip
echo 3. 目标目录：留空（Dockerfile在根目录）
echo 4. Dockerfile文件：选择"有"（应该可以选择了）
echo.
pause

