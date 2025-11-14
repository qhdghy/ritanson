# JWT密钥（JWT_SECRET）说明

## 什么是JWT_SECRET？

**JWT_SECRET** 是用于 **JWT（JSON Web Token）加密签名**的密钥。

### JWT的作用

JWT用于用户身份认证：
- 用户登录后，后端生成JWT Token
- Token中包含用户信息（如userId）
- 后续请求携带Token，后端验证Token的有效性
- 无需每次请求都查询数据库验证用户身份

### JWT_SECRET的作用

- **签名Token**：使用密钥对Token进行签名，防止Token被篡改
- **验证Token**：使用相同的密钥验证Token是否有效
- **安全性**：如果密钥泄露，攻击者可以伪造Token，所以密钥必须保密

---

## 如何生成JWT_SECRET？

### 方法1：使用脚本生成（推荐）

运行项目中的脚本：

```bash
scripts\generate-jwt-secret.bat
```

脚本会生成一个64位的随机字符串，并保存到 `temp_jwt_secret.txt` 文件中。

### 方法2：在线生成

访问在线随机字符串生成器：
- https://www.random.org/strings/
- 设置：长度64，字符类型：字母+数字
- 生成后复制使用

### 方法3：使用PowerShell命令

```powershell
$chars = 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'
$random = New-Object System.Random
$secret = -join (1..64 | ForEach-Object { $chars[$random.Next($chars.Length)] })
Write-Output $secret
```

### 方法4：使用OpenSSL（如果已安装）

```bash
openssl rand -base64 48
```

这会生成一个64字符的Base64编码字符串。

---

## 密钥要求

### 长度要求

- **最低**：32位字符
- **推荐**：64位字符（更安全）
- **生产环境**：建议64位或更长

### 字符类型

- 可以使用：字母（大小写）、数字
- 可以使用：特殊字符（如 `!@#$%^&*`），但要注意在环境变量中可能需要转义
- **推荐**：只使用字母和数字（避免特殊字符带来的转义问题）

### 示例

**好的密钥示例**（64位，字母+数字）：
```
aB3cD5eF7gH9iJ1kL3mN5oP7qR9sT1uV3wX5yZ7aB9cD1eF3gH5iJ7kL9mN1oP3qR5
```

**不好的密钥示例**：
- `123456`（太简单，容易被破解）
- `password`（常见密码，不安全）
- `jwt_secret`（太短，且可预测）

---

## 如何配置

### 在云托管环境变量中配置

1. 生成密钥（使用上面的方法）
2. 复制生成的密钥
3. 在云托管控制台 → 服务 → 环境变量
4. 添加：
   ```
   JWT_SECRET=你生成的密钥
   ```
5. 保存并重启服务

### 在本地开发环境配置

1. 创建或编辑 `.env` 文件（项目根目录）
2. 添加：
   ```
   JWT_SECRET=你生成的密钥
   ```
3. 确保 `.env` 文件已加入 `.gitignore`（不要提交到Git）

---

## 安全注意事项

### ⚠️ 重要提示

1. **不要泄露密钥**：
   - 不要将密钥写在代码中
   - 不要提交到Git仓库
   - 不要分享给他人

2. **不同环境使用不同密钥**：
   - 开发环境：一个密钥
   - 测试环境：另一个密钥
   - 生产环境：独立的强密钥

3. **定期更换**：
   - 如果怀疑泄露，立即更换
   - 更换后，所有已登录用户的Token会失效，需要重新登录

4. **妥善保管**：
   - 将密钥保存在安全的地方（如密码管理器）
   - 生产环境的密钥应该有备份（加密存储）

---

## 验证配置

配置完成后，可以通过以下方式验证：

1. **查看日志**：
   - 启动后端服务，查看日志
   - 确认没有JWT相关的错误

2. **测试登录**：
   - 在小程序中测试登录功能
   - 确认能成功获取Token

3. **测试Token验证**：
   - 使用获取的Token访问需要认证的接口
   - 确认Token验证成功

---

## 常见问题

### 问题1：密钥太短

**解决**：使用64位或更长的密钥

### 问题2：密钥包含特殊字符导致环境变量解析错误

**解决**：
- 使用只包含字母和数字的密钥
- 或者用引号包裹：`JWT_SECRET="你的密钥"`

### 问题3：忘记密钥

**解决**：
- 如果忘记，只能重新生成
- 重新生成后，所有已登录用户需要重新登录

### 问题4：生产环境密钥泄露

**解决**：
1. 立即更换密钥
2. 通知用户重新登录
3. 检查是否有异常访问
4. 考虑撤销所有现有Token

---

## 快速生成命令

**Windows PowerShell**：
```powershell
$chars = 'abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789'; $random = New-Object System.Random; -join (1..64 | ForEach-Object { $chars[$random.Next($chars.Length)] })
```

**Linux/Mac**：
```bash
openssl rand -base64 48 | tr -d "=+/" | cut -c1-64
```

**或使用项目脚本**：
```bash
scripts\generate-jwt-secret.bat
```

