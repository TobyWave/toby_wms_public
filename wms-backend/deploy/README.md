# WMS Backend 1Panel 部署指南

## 1. 构建项目

```bash
cd wms-backend
mvn clean package -DskipTests
```

打包后会生成：
- `target/wms-backend-1.0.0.jar` - 主程序 JAR
- `target/config/application-prod.yml` - 外置配置文件

## 2. Docker 部署方式

### 2.1 构建 Docker 镜像

```bash
cd wms-backend
docker build -t toby-wms:latest .
```

### 2.2 使用 docker-compose 部署

```bash
cd deploy
cp .env.example .env
# 编辑 .env 文件，设置密码
docker-compose up -d
```

### 2.3 使用 1Panel 容器编排

1. 在 1Panel 中进入「容器」→「编排」
2. 创建新编排，粘贴 `deploy/docker-compose.yml` 内容
3. 在「环境变量」中配置敏感信息
4. 在「挂载卷」中添加：
   - `/opt/wms/config` → 你的本地配置目录
   - `/opt/wms/logs` → 你的本地日志目录

## 3. 配置文件说明

### 3.1 目录结构

```
/opt/wms/
├── wms-backend.jar      # 主程序
├── config/              # 外置配置目录（不打入JAR）
│   └── application-prod.yml
└── logs/                # 日志目录
```

### 3.2 配置文件方式一：环境变量（推荐）

在 1Panel 容器配置中添加环境变量：

| 变量名 | 说明 | 默认值 |
|--------|------|--------|
| `DB_HOST` | 数据库主机 | localhost |
| `DB_PORT` | 数据库端口 | 3306 |
| `DB_NAME` | 数据库名称 | toby_wms |
| `DB_USERNAME` | 数据库用户名 | root |
| `DB_PASSWORD` | 数据库密码 | - |
| `REDIS_HOST` | Redis 主机 | localhost |
| `REDIS_PORT` | Redis 端口 | 6379 |
| `REDIS_PASSWORD` | Redis 密码 | - |
| `JWT_SECRET` | JWT 密钥 | - |

### 3.3 配置文件方式二：外置 YAML

将 `config/application-prod.yml` 挂载到容器，修改其中的值：

```yaml
spring:
  datasource:
    url: jdbc:mysql://your-host:3306/toby_wms
    username: your-username
    password: your-password
```

## 4. 1Panel 部署步骤

### 方式 A：使用应用商店（如有）

### 方式 B：手动容器部署

1. **上传文件**
   - 上传 `wms-backend-1.0.0.jar` 到服务器 `/opt/wms/`
   - 上传 `application-prod.yml` 到 `/opt/wms/config/`

2. **创建容器**
   - 镜像：`openjdk:21-jre-slim`
   - 端口映射：`8080:8080`
   - 挂载卷：
     - `/opt/wms` → `/opt/wms`
     - `/opt/wms/config` → `/opt/wms/config`
   - 环境变量：
     - `SPRING_PROFILE=prod`
     - `JAVA_OPTS=-Xms512m -Xmx1024m`
   - 启动命令：参考 `deploy/start.sh`

3. **配置反向代理**（可选）
   - 在 1Panel 网站 → 反向代理
   - 代理路径：`/api/`
   - 目标地址：`http://127.0.0.1:8080`

## 5. 健康检查

```bash
# 检查应用状态
curl http://localhost:8080/actuator/health

# 查看 Knife4j 文档（生产环境已禁用）
# 如需启用，修改 application-prod.yml 中 knife4j.production=false
```

## 6. 日志查看

```bash
# 容器日志
docker logs -f wms-backend

# 应用日志
tail -f /opt/wms/logs/wms-backend.log
