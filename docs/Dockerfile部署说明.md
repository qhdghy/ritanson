# Dockerfile 部署详细说明

## 适用场景

当微信云托管平台没有 Java 17 运行时选项时，使用 Dockerfile 方式部署。

---

## 前置准备

### 1. 确保已打包JAR

```bash
cd backend
mvn clean package -DskipTests
```

确认生成的文件：
- `backend/target/ritanson-backend-1.0.0.jar`（或类似名称）

### 2. 确认Dockerfile存在

文件位置：`backend/Dockerfile`

---

## 云托管部署步骤

### 方式A：上传整个backend目录（推荐）

1. **打包backend目录**：
   - 将整个 `backend` 目录压缩为 zip 文件
   - 确保包含：
     - `Dockerfile`
     - `pom.xml`
     - `target/ritanson-backend-*.jar`（已打包的JAR）
     - `src/` 目录（如果需要）

2. **在云托管控制台**：
   - 服务 → 新建服务
   - 选择"**Dockerfile 构建**"或"**源码构建**"
   - 上传 zip 文件
   - Dockerfile路径：`Dockerfile`（在backend目录根下）
   - 构建上下文：`backend` 目录

3. **配置服务**：
   - 容器端口：`8080`
   - 环境变量：按文档配置（特别是 `SSL_ENABLED=false`）

### 方式B：只上传必要文件

如果平台支持，可以只上传：
- `Dockerfile`
- `target/ritanson-backend-*.jar`

然后修改 Dockerfile 的 COPY 路径为：
```dockerfile
COPY ritanson-backend-*.jar /app/ritanson-backend.jar
```

---

## 验证部署

1. **查看构建日志**：
   - 确认 Docker 镜像构建成功
   - 确认 JAR 文件被正确复制

2. **查看启动日志**：
   - 确认 Java 17 运行时
   - 确认应用启动成功
   - 确认端口 8080 监听

3. **测试健康检查**：
   - 访问：`https://你的云托管域名/api/health`
   - 应该返回 `OK`

---

## 常见问题

### 问题1：找不到JAR文件

**错误**：`COPY failed: file not found in build context`

**解决**：
- 确保 `target/ritanson-backend-*.jar` 文件存在
- 检查 Dockerfile 中的 COPY 路径是否正确
- 确保上传的目录包含 `target/` 目录

### 问题2：Java版本仍然不对

**解决**：
- 确认 Dockerfile 中使用的是 `openjdk:17-jre-slim`
- 查看构建日志，确认镜像拉取成功
- 如果仍有问题，可以尝试 `openjdk:17` 或 `eclipse-temurin:17-jre`

### 问题3：构建超时

**解决**：
- 只上传必要文件，减少构建上下文大小
- 使用 `.dockerignore` 排除不需要的文件（已创建）

---

## Dockerfile 说明

当前 Dockerfile 使用：
- **基础镜像**：`openjdk:17-jre-slim`（轻量级Java 17运行时）
- **工作目录**：`/app`
- **JAR文件**：从 `target/` 目录复制
- **端口**：8080
- **时区**：Asia/Shanghai

如需修改，编辑 `backend/Dockerfile` 文件。

