@echo off
chcp 65001 >nul
echo ========================================
echo 生成JWT密钥（JWT_SECRET）
echo ========================================
echo.
echo JWT_SECRET用于JWT Token的加密签名，必须是一个随机字符串
echo 建议长度：32位以上（64位更安全）
echo.
echo 正在生成随机密钥...
echo.

REM 使用PowerShell生成随机字符串并保存到文件
powershell -NoProfile -Command "$chars = 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'; $random = New-Object System.Random; $secret = -join (1..64 | ForEach-Object { $chars[$random.Next($chars.Length)] }); $secret | Out-File -FilePath 'temp_jwt_secret.txt' -Encoding utf8 -NoNewline; Write-Output $secret"

echo.
echo ========================================
echo 生成的JWT密钥（已保存到 temp_jwt_secret.txt）：
echo ========================================
type temp_jwt_secret.txt
echo.
echo.
echo ========================================
echo 使用方法：
echo ========================================
echo 1. 复制上面的密钥（或从 temp_jwt_secret.txt 文件复制）
echo.
echo 2. 在云托管环境变量中设置：
echo    JWT_SECRET=粘贴上面复制的密钥
echo.
echo 3. 或者在本地 .env 文件中设置：
echo    JWT_SECRET=粘贴上面复制的密钥
echo.
echo ⚠️ 重要提示：
echo - 请妥善保管此密钥，不要泄露
echo - 不要提交到代码仓库
echo - 生产环境必须使用强密钥
echo - 密钥已保存到：temp_jwt_secret.txt
echo - 使用后请删除此文件，不要提交到Git
echo.
pause

