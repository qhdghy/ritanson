# 微信云托管部署 Dockerfile
# 使用 Java 17 运行时（Eclipse Temurin）
FROM eclipse-temurin:17-jre

# 设置工作目录
WORKDIR /app

# 复制 JAR 文件（使用具体文件名，避免通配符问题）
COPY target/ritanson-backend-1.0.0.jar /app/ritanson-backend.jar

# 复制静态资源文件（图片等）
COPY miniprogram/assets /app/miniprogram/assets

# 创建上传文件目录
RUN mkdir -p /app/uploads

# 暴露端口
EXPOSE 8080

# 设置时区（可选，避免日志时间不对）
ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# 启动命令
ENTRYPOINT ["java", "-jar", "/app/ritanson-backend.jar"]

