# Toby 低代码平台

使用菜单配置生成管理页面。后端提供授权、动态查询、按钮执行和审计，前端根据菜单的 SQL、列定义与按钮配置渲染页面。仓库保留原工程目录名，使用 MIT 许可证。

## 快速启动

准备 JDK 21、Maven 3.9、Node.js 22 和 MySQL 8.0.23 或以上版本。前后端命令分别在对应子目录执行。

1. 创建独立空库 `toby_framework`，使用 utf8mb4。用建表账号在该库执行 [初始化 SQL](wms-backend/src/main/resources/db/toby_wms_init.sql)。脚本创建 21 张系统表和 11 个菜单，仅适用于空库。旧版本请另建数据库验证，保留原库备份。
2. 给应用创建独立数据库账号，仅授予该库所需的数据读写权限。在后端进程环境中设置 `DB_USER`、`DB_PASSWORD`、`JWT_SECRET` 和首次登录的 `INITIAL_ADMIN_PASSWORD`。JWT 密钥使用至少 32 字节的随机值。初始密码至少 12 个字符且不超过 72 个 UTF-8 字节。默认连接 localhost 的 3306 端口，覆盖方式见 [环境变量清单](wms-backend/.env.example)。Spring 不会自动载入该文件。
3. 在 `wms-backend` 执行 `mvn clean package`，再执行 `java -jar target/wms-backend-1.0.0.jar`。保留当前目录下的 `config/`，JAR 中不包含环境配置。后端默认端口为 8080。
4. 在 `wms-frontend` 执行 `npm ci` 和 `npm run dev`，打开 http://localhost:9001 ，用 `admin` 和刚设置的密码登录。首次成功启动后移除 `INITIAL_ADMIN_PASSWORD` 并重启。已有用户的库不会重置管理员密码。

## 创建一个页面

在「菜单管理」新建简单列表，设置英文编码 `demo-list`。在 SQL 编辑器中输入下方示例，生成列并将 `id` 设为主键，保存后打开菜单。

```sql
SELECT 1 AS id, 'Hello Toby' AS title
```

需要主从表时，在从表配置里选择主表字段和关联字段。按钮可调用参数化 SQL、API、存储过程或弹窗页面。BI 设计器支持绑定自定义 SQL 数据源，并按关联菜单检查权限。新建角色后分别授予菜单与按钮权限。

## 验证与部署

- 后端执行 `mvn clean package`，前端执行 `npm test` 和 `npm run build`。
- 部署前端的 `dist/`，同源转发 `/api`、`/uploads` 和 `/ws`，后者需要支持 WebSocket 升级。保管好构建生成的私有源码映射。
- 初始菜单提供系统管理、配置和查询示例。日志、语言和定时任务列表默认只读。请按需要配置操作按钮。
- 仅向受信任的管理员授予菜单编辑、数据源管理和任务配置权限。这些权限可以影响数据库查询和系统行为。详见 [安全说明](SECURITY.md)。
