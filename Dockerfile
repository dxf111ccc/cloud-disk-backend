# 多阶段构建 - 构建阶段
FROM maven:3.9.6-eclipse-temurin-17 AS builder

WORKDIR /app

# 复制 pom.xml 并下载依赖
COPY pom.xml .
RUN mvn dependency:go-offline -B

# 复制源代码并构建
COPY src ./src
RUN mvn clean package -DskipTests -B

# 运行阶段
FROM eclipse-temurin:17-jre-alpine

# 设置工作目录
WORKDIR /app

# 设置时区
RUN apk add --no-cache tzdata
ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# 创建存储目录
RUN mkdir -p /app/disk-storage

# 复制构建好的 jar 包
COPY --from=builder /app/target/cloud-disk-backend-1.0.0.jar app.jar

# 暴露端口
EXPOSE 8081

# 健康检查
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8081/api/user/info || exit 1

# 启动应用
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

# JVM 参数可选配置
# ENV JAVA_OPTS="-Xms256m -Xmx512m"
# ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
