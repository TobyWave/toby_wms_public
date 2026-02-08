#!/bin/bash

# WMS Backend 启动脚本
# 用于 1Panel 容器化部署

# 设置 JVM 参数
JAVA_OPTS="${JAVA_OPTS} -Xms512m -Xmx1024m"
JAVA_OPTS="${JAVA_OPTS} -XX:+UseG1GC"
JAVA_OPTS="${JAVA_OPTS} -XX:MaxGCPauseMillis=200"

# 外置配置文件目录（支持 Docker 挂载）
CONFIG_DIR="${CONFIG_DIR:-/opt/wms/config}"

# JAR 文件路径
JAR_FILE="/opt/wms/wms-backend.jar"

# 激活的 Profile
SPRING_PROFILE="${SPRING_PROFILE:-prod}"

# 启动应用
java ${JAVA_OPTS} \
  -Dspring.config.additional-location=${CONFIG_DIR}/ \
  -Dspring.profiles.active=${SPRING_PROFILE} \
  -jar ${JAR_FILE}
