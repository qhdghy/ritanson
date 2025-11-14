# HTTPS真机调试使用说明

## ✅ 证书已生成完成

证书文件已生成在：
- `backend/src/main/resources/cert/server.p12` (Spring Boot使用)
- `backend/cert/server.crt` (证书文件)
- `backend/cert/server.key` (私钥文件)

## ⚠️ 重要提示

**微信小程序真机调试强制要求HTTPS**，不支持HTTP。如果遇到证书信任问题，推荐使用 **mkcert** 生成受信任的本地证书。

**快速解决方案**：运行 `scripts\setup-mkcert-cert.bat` 生成受信任证书（需要先安装mkcert）

详细说明请参考：`docs/真机调试HTTPS解决方案.md`

---

## 🔍 快速诊断

如果真机调试时遇到**图片无法加载**，控制台显示 `ERR_CERT_AUTHORITY_INVALID` 错误，请按以下步骤操作：

1. **在手机浏览器中测试HTTPS连接**：
   - 打开手机浏览器（Chrome/Edge/Safari）
   - 访问：`https://192.168.0.145:8080/api/health`
   - 如果看到"不安全"警告，点击"高级" → "继续访问"
   - 如果页面显示 `OK`，说明浏览器已信任证书

2. **安装证书到系统（Android必做）**：
   - **重要**：Android需要包含私钥的证书包，先运行脚本生成：
     ```bash
     # 无密码版本（推荐，避免密码问题）
     scripts\generate-android-cert-no-password.bat
     
     # 或使用默认密码版本
     scripts\generate-android-cert.bat
     ```
   - 将生成的 `backend/cert/server-for-android.p12` 文件传输到手机
   - 在手机上点击 `.p12` 文件：
     - 无密码版本：**密码留空，直接点击确定**
     - 默认版本：输入密码 `changeit`（如果不对，请使用无密码版本）
   - **选择"用于 VPN 和应用"**（重要！）
   - 安装完成后重启微信小程序

3. **如果还是不行，查看下方"问题3"的详细解决方案**

## 🚀 启动步骤

### 1. 启动后端服务（HTTPS已启用）

HTTPS默认已启用，直接启动后端服务：

```bash
cd backend
mvn spring-boot:run
```

或者如果使用IDE，直接运行 `RitansonBackendApplication`

**服务地址**：
- HTTPS: `https://192.168.0.145:8080/api`
- HTTP: `http://192.168.0.145:8080/api` (会自动重定向到HTTPS)

### 2. 配置小程序API地址

在手机上打开小程序，进入：
- **我的** → **系统设置**
- 将后端地址改为：`https://192.168.0.145:8080/api`
- 点击保存

### 3. 信任证书（重要！）

由于是自签名证书，手机上会提示"证书不受信任"。需要：

#### 方法一：在手机上访问并信任
1. 在手机浏览器中访问：`https://192.168.0.145:8080/api/health`
2. 会看到"不安全"警告
3. 点击"高级"或"详细信息"
4. 点击"继续访问"或"访问此网站"
5. 之后小程序就可以正常访问了

#### 方法二：安装证书到系统（Android）

**重要**：Android系统安装用户证书需要私钥，请使用包含私钥的证书包！

**步骤1：生成Android可安装的证书包**
```bash
scripts\generate-android-cert.bat
```
这会生成 `backend/cert/server-for-android.p12` 文件（包含私钥）

**步骤2：安装证书到手机**
1. 将 `backend/cert/server-for-android.p12` 文件传输到手机
   - 可通过微信文件传输助手发送给自己
   - 或通过USB连接、云盘等方式传输
2. 在手机上打开文件管理器，找到 `server-for-android.p12` 文件
3. 点击文件，系统会提示安装证书
4. **输入密码**：
   - 如果使用默认脚本生成：密码是 `changeit`
   - 如果使用无密码版本：**密码留空，直接点击确定**
   - 如果密码不对，请重新运行 `scripts\generate-android-cert-no-password.bat` 生成无密码版本
5. 输入证书名称（可选，如"开发服务器"）
6. **重要**：选择"用于 VPN 和应用"（不要只选"仅用于 Wi‑Fi"）
7. 点击确定完成安装
8. 安装完成后，完全关闭微信小程序，重新进入

**注意**：
- 如果使用 `.crt` 文件安装，系统会提示"需要提供私钥"，请改用 `.p12` 文件
- 如果密码不对，可以使用无密码版本：`scripts\generate-android-cert-no-password.bat`
- iOS设备需要其他方式安装证书，建议使用方法一（浏览器访问）

### 4. 真机调试

1. 在微信开发者工具中点击"真机调试"
2. 用微信扫码
3. 在小程序中测试功能

## ⚠️ 注意事项

1. **证书有效期**：证书有效期为365天，过期后需要重新生成
2. **IP地址变更**：如果电脑IP地址改变，需要重新生成证书（使用新的IP）
3. **浏览器警告**：自签名证书会在浏览器中显示"不安全"警告，这是正常的
4. **生产环境**：生产环境必须使用正式SSL证书（Let's Encrypt等）

## 🔧 如果遇到问题

### 问题1：无法启动HTTPS服务
**解决**：检查证书文件是否存在
```bash
dir backend\src\main\resources\cert\server.p12
```

### 问题2：小程序仍提示HTTP错误
**解决**：
1. 确认后端服务已启动（访问 `https://192.168.0.145:8080/api/health` 测试）
2. 确认小程序中配置的API地址是 `https://` 开头
3. 清除小程序缓存，重新进入

### 问题3：证书不受信任（ERR_CERT_AUTHORITY_INVALID）
**症状**：真机调试时所有图片无法加载，控制台显示 `request:fail -202:net::ERR_CERT_AUTHORITY_INVALID`

**解决方案**：

#### 方案A：在手机上完整信任证书（推荐）

**Android手机**：
1. 在手机浏览器中访问：`https://192.168.0.145:8080/api/health`
2. 会看到"您的连接不是私密连接"警告
3. 点击"高级" → "继续前往 192.168.0.145（不安全）"
4. 进入页面后，再访问：`https://192.168.0.145:8080/api/health`（第二次访问）
5. 浏览器会提示"保存凭据"，点击确定
6. **重要**：还需要安装证书到系统（需要包含私钥的证书包）：
   - 先运行脚本生成证书包：`scripts\generate-android-cert.bat`
   - 将生成的 `backend/cert/server-for-android.p12` 文件传输到手机
   - 在手机上点击 `.p12` 文件，输入密码：`changeit`
   - 输入证书名称（如"开发服务器"）
   - **选择"用于 VPN 和应用"**（重要！不要只选"仅用于 Wi‑Fi"）
   - 点击确定
7. 重启微信小程序，重新进入

**iOS手机**：
1. 在Safari浏览器中访问：`https://192.168.0.145:8080/api/health`
2. 会看到"此连接不是私人连接"警告
3. 点击"高级" → "继续访问 192.168.0.145"
4. 如果页面显示内容，说明浏览器已信任证书
5. **注意**：iOS对小程序证书验证更严格，可能需要：
   - 在手机设置 → 通用 → 关于本机 → 证书信任设置
   - 启用"完全信任"选项（如果有）

#### 方案B：临时使用HTTP（强烈推荐，最简单快速）

**如果证书安装遇到问题，强烈建议使用HTTP模式进行真机调试！**

**完整步骤**：

1. **切换到HTTP模式**：
   ```bash
   scripts\switch-to-http.bat
   ```

2. **重启后端服务**（如果正在运行，先停止）：
   ```bash
   cd backend
   mvn spring-boot:run
   ```

3. **配置小程序API地址**：
   - 在手机上打开小程序
   - 进入：**我的** → **系统设置**
   - 将API地址改为：`http://192.168.0.145:8080/api`（注意是 `http://`）
   - 点击保存

4. **配置微信开发者工具**（重要）：
   - 在微信开发者工具中点击右上角"详情"
   - 在"本地设置"中勾选：
     - ✅ **不校验合法域名、web-view（业务域名）、TLS 版本以及 HTTPS 证书**
     - ✅ **不校验安全域名**

5. **重新进入小程序**，图片应该可以正常加载了

**注意**：
- 此方法仅用于开发调试，生产环境必须使用HTTPS！
- 开发完成后，运行 `scripts\switch-to-https.bat` 切换回HTTPS

**详细说明**：参考 `docs/真机调试快速指南.md`

#### 方案C：使用微信开发者工具的模拟器（开发阶段）

在微信开发者工具的模拟器中，证书验证可能更宽松，可以先用模拟器开发，真机调试时再处理证书问题。

### 问题4：图片URL加载失败但API请求成功
**症状**：API请求返回了图片URL，但图片组件显示失败

**解决**：
1. 检查图片URL是否完整（应该以 `https://` 开头）
2. 检查图片URL是否包含正确的IP地址
3. 在手机浏览器中直接访问图片URL，看是否能正常显示
4. 如果浏览器能显示但小程序不能，说明是证书验证问题，参考问题3的解决方案

### 问题5：想禁用HTTPS（回到HTTP）
**解决**：设置环境变量
```bash
set SSL_ENABLED=false
```
然后重启后端服务

## 📝 重新生成证书

如果IP地址改变或证书过期，重新运行：

```bash
cd E:\Develop\ritanson
openssl req -x509 -newkey rsa:2048 -keyout backend\cert\server.key -out backend\cert\server.crt -days 365 -nodes -config backend\cert\openssl.cnf -extensions v3_req
echo changeit | openssl pkcs12 -export -in backend\cert\server.crt -inkey backend\cert\server.key -out backend\src\main\resources\cert\server.p12 -name server -password stdin
```

**记得修改 `backend/cert/openssl.cnf` 中的IP地址！**

