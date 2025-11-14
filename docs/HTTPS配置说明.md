# HTTPS配置说明

## 问题说明

微信小程序真机调试要求所有网络请求必须使用HTTPS协议，不支持HTTP。错误提示：
```
图片链接 http://192.168.0.145:8080/api/assets/... 不再支持 HTTP 协议，请升级到 HTTPS
```

## 解决方案

### 方案一：使用开发者工具预览（推荐，最简单）

1. **在微信开发者工具中预览**：
   - 点击工具栏的"预览"按钮（不是"真机调试"）
   - 用微信扫码在手机上打开
   - 开发者工具预览模式支持HTTP，不会有HTTPS限制

2. **配置开发者工具**：
   - 设置 → 项目设置 → 本地设置
   - 勾选"不校验合法域名、web-view（业务域名）、TLS 版本以及 HTTPS 证书"

### 方案二：配置HTTPS（真机调试必须）

如果必须使用真机调试功能，需要配置HTTPS：

#### 步骤1：生成自签名证书

**Windows系统**：
```bash
# 运行脚本（需要安装OpenSSL）
scripts\generate_ssl_cert.bat
```

**或者手动生成**（需要安装OpenSSL）：
```bash
# 创建证书目录
mkdir backend\cert

# 生成证书和私钥
openssl req -x509 -newkey rsa:4096 -keyout backend\cert\server.key -out backend\cert\server.crt -days 365 -nodes -subj "/CN=192.168.0.145"

# 转换为PKCS12格式（Spring Boot需要）
openssl pkcs12 -export -in backend\cert\server.crt -inkey backend\cert\server.key -out backend\cert\server.p12 -name server -password pass:changeit
```

#### 步骤2：配置Spring Boot启用HTTPS

在 `backend/src/main/resources/application.yml` 中：

```yaml
server:
  ssl:
    enabled: true
    key-store: classpath:cert/server.p12
    key-store-password: changeit
    key-store-type: PKCS12
    key-alias: server
```

或者通过环境变量：
```bash
set SSL_ENABLED=true
```

#### 步骤3：修改小程序API地址

在手机上，进入小程序的"系统设置"，将后端地址改为：
```
https://192.168.0.145:8080/api
```

**注意**：由于是自签名证书，手机上会提示"证书不受信任"，需要：
1. 在手机上访问 `https://192.168.0.145:8080/api/health` 
2. 点击"高级" → "继续访问"（或类似选项）
3. 或者将证书安装到手机系统信任列表中

### 方案三：使用内网穿透工具（推荐用于远程调试）

使用ngrok等工具将本地HTTP服务转换为HTTPS：

1. **安装ngrok**：
   - 访问 https://ngrok.com/ 注册并下载
   - 解压到本地

2. **启动隧道**：
   ```bash
   ngrok http 8080
   ```

3. **获取HTTPS地址**：
   - ngrok会提供一个 `https://xxxx.ngrok.io` 地址
   - 在小程序系统设置中配置：`https://xxxx.ngrok.io/api`

4. **优点**：
   - 无需配置证书
   - 支持HTTPS
   - 可以远程访问

## 推荐方案

- **本地开发**：使用开发者工具预览（方案一）
- **真机调试**：使用ngrok（方案三）
- **生产环境**：使用正式SSL证书（Let's Encrypt等）

## 注意事项

1. 自签名证书只适用于开发环境，生产环境必须使用正式证书
2. 真机调试时，如果使用自签名证书，需要在手机上信任证书
3. 如果使用ngrok，注意免费版有连接数限制

