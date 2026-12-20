# 多阶段构建 - 第一阶段：构建应用
FROM eclipse-temurin:21-alpine AS builder

# 安装 Maven
RUN apk add --no-cache maven

# 设置工作目录
WORKDIR /build

# 复制项目文件
COPY pom.xml .
COPY src ./src

# 构建应用（跳过测试以加快构建速度）
RUN mvn clean package -DskipTests -B && \
    mv target/*.jar app.jar

# 第二阶段：运行时镜像（更小）
FROM eclipse-temurin:21-jre-alpine

# 设置工作目录
WORKDIR /opt/wms

# 从构建阶段复制 JAR 文件
COPY --from=builder /build/app.jar wms-backend.jar

# 创建配置目录和日志目录
RUN mkdir -p /opt/wms/config /opt/wms/logs /opt/wms/uploads

# 暴露端口
EXPOSE 8080

# JVM 参数优化（可根据服务器配置调整）
ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/opt/wms/logs"

# Spring 激活 profile（默认 prod，可通过 -e SPRING_PROFILE=xxx 覆盖）
ENV SPRING_PROFILE=prod

# 健康检查
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
    CMD wget --quiet --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# 启动应用
# 支持外置配置文件：将配置文件挂载到 /opt/wms/config/
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Dspring.profiles.active=${SPRING_PROFILE:-prod} -Dspring.config.additional-location=/opt/wms/config/ -Djava.security.egd=file:/dev/./urandom -jar wms-backend.jar"]
