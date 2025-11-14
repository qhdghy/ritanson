# 真机调试HTTPS解决方案

## 问题说明

微信小程序真机调试**强制要求HTTPS**，且证书必须被系统信任。自签名证书在Android上安装困难，导致图片无法加载。

## 解决方案

### 方案1：使用mkcert生成受信任的本地证书（推荐）

`mkcert` 可以生成被系统自动信任的本地证书，无需手动安装。

#### 步骤1：安装mkcert

**Windows**:
```powershell
# 使用Chocolatey安装
choco install mkcert

# 或使用Scoop安装
scoop bucket add extras
scoop install mkcert

# 或手动下载：https://github.com/FiloSottile/mkcert/releases
```

**macOS**:
```bash
brew install mkcert
```

**Linux**:
```bash
# 下载并安装
wget -O mkcert https://github.com/FiloSottile/mkcert/releases/latest/download/mkcert-v1.4.4-linux-amd64
chmod +x mkcert
sudo mv mkcert /usr/local/bin/
```

#### 步骤2：安装本地CA

```bash
mkcert -install
```

这会安装一个本地CA到系统信任列表。

#### 步骤3：生成证书

```bash
# 进入项目目录
cd E:\Develop\ritanson

# 生成证书（包含IP地址和localhost）
mkcert -key-file backend/cert/server.key -cert-file backend/cert/server.crt 192.168.0.145 localhost 127.0.0.1 ::1

# 转换为PKCS12格式（Spring Boot需要）
openssl pkcs12 -export -in backend/cert/server.crt -inkey backend/cert/server.key -out backend/src/main/resources/cert/server.p12 -name server -password pass:changeit
```

#### 步骤4：重启后端服务

```bash
cd backend
mvn spring-boot:run
```

#### 步骤5：在手机上安装CA证书

**Android**:
1. 找到mkcert生成的CA证书位置：
   ```bash
   # Windows
   %LOCALAPPDATA%\mkcert\rootCA.pem
   
   # 或运行以下命令查看
   mkcert -CAROOT
   ```
2. 将 `rootCA.pem` 重命名为 `rootCA.crt`
3. 传输到手机并安装（选择"用于VPN和应用"）

**iOS**:
1. 将 `rootCA.pem` 通过AirDrop或邮件发送到iPhone
2. 在iPhone上打开文件，安装描述文件
3. 设置 → 通用 → 关于本机 → 证书信任设置 → 启用完全信任

#### 完成！

现在证书会被系统自动信任，小程序可以正常访问HTTPS了。

---

### 方案2：使用内网穿透工具（备选）

如果mkcert不可用，可以使用内网穿透工具创建HTTPS隧道。

#### 使用ngrok（推荐）

1. **注册并安装ngrok**:
   - 访问 https://ngrok.com/ 注册账号
   - 下载ngrok并解压
   - 配置authtoken: `ngrok config add-authtoken YOUR_TOKEN`

2. **启动后端服务（HTTP模式）**:
   ```bash
   scripts\switch-to-http.bat
   cd backend
   mvn spring-boot:run
   ```

3. **创建HTTPS隧道**:
   ```bash
   ngrok http 8080
   ```

4. **获取HTTPS地址**:
   - ngrok会显示一个HTTPS地址，如：`https://xxxx-xx-xx-xx-xx.ngrok-free.app`
   - 这个地址使用ngrok的证书，会被系统信任

5. **配置小程序API地址**:
   - 在小程序中设置：`https://xxxx-xx-xx-xx-xx.ngrok-free.app/api`

**注意**：ngrok免费版有连接数限制，且每次重启地址会变化。

#### 使用frp（自建）

如果有自己的服务器，可以使用frp创建内网穿透。

---

### 方案3：配置本地域名（需要修改hosts）

如果不想使用IP地址，可以配置本地域名：

1. **修改hosts文件**:
   - Windows: `C:\Windows\System32\drivers\etc\hosts`
   - 添加：`192.168.0.145 dev.ritanson.local`

2. **使用mkcert生成域名证书**:
   ```bash
   mkcert -key-file backend/cert/server.key -cert-file backend/cert/server.crt dev.ritanson.local 192.168.0.145 localhost
   ```

3. **在小程序中配置**:
   - API地址：`https://dev.ritanson.local:8080/api`

**注意**：手机也需要修改hosts（需要root/越狱），不推荐。

---

## 推荐方案对比

| 方案 | 优点 | 缺点 | 推荐度 |
|------|------|------|--------|
| mkcert | 证书自动信任，配置简单 | 需要安装工具 | ⭐⭐⭐⭐⭐ |
| ngrok | 无需配置证书，即开即用 | 免费版有限制，地址会变 | ⭐⭐⭐⭐ |
| frp | 稳定，地址固定 | 需要自己的服务器 | ⭐⭐⭐ |
| 本地域名 | 使用域名更规范 | 手机需要root | ⭐⭐ |

---

## 快速开始（mkcert方案）

```bash
# 1. 安装mkcert（如果未安装）
# Windows: choco install mkcert
# macOS: brew install mkcert

# 2. 安装本地CA
mkcert -install

# 3. 生成证书
cd E:\Develop\ritanson
mkcert -key-file backend/cert/server.key -cert-file backend/cert/server.crt 192.168.0.145 localhost 127.0.0.1

# 4. 转换为PKCS12
openssl pkcs12 -export -in backend/cert/server.crt -inkey backend/cert/server.key -out backend/src/main/resources/cert/server.p12 -name server -password pass:changeit

# 5. 重启后端服务
cd backend
mvn spring-boot:run

# 6. 在手机上安装CA证书（见上方步骤）
```

---

## 故障排查

### 问题1：mkcert命令不存在
**解决**：确保mkcert已正确安装并添加到PATH

### 问题2：证书仍然不被信任
**解决**：
1. 确认已运行 `mkcert -install`
2. 确认手机已安装CA证书
3. 清除小程序缓存，重新进入

### 问题3：ngrok连接失败
**解决**：
1. 检查网络连接
2. 确认ngrok authtoken已配置
3. 检查防火墙设置

