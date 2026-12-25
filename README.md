# Toby 低代码平台

使用菜单配置生成管理页面。后端提供授权、动态查询、按钮执行和审计，前端根据菜单的 SQL、列定义与按钮配置渲染页面。仓库保留原工程目录名，使用 MIT 许可证。

## 快速启动

准备 JDK 21、Maven 3.9、Node.js 22 和 MySQL 8.0.23 或以上版本。前后端命令分别在对应子目录执行。

1. 创建独立空库 `toby_framework`，使用 utf8mb4。用建表账号在该库执行 [初始化 SQL](wms-backend/src/main/resources/db/toby_wms_init.sql)。脚本创建 24 张系统表和 12 个菜单（AI 模型管理默认隐藏），仅适用于空库。旧版本请另建数据库验证，保留原库备份。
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

## 本次升级

从 820ee8d 升级时，先备份数据库，在对应库依次执行 [框架升级脚本](wms-backend/src/main/resources/db/migration/V20261223_01__framework.sql) 与 [通知弹窗配置迁移脚本](wms-backend/src/main/resources/db/migration/V20261224_04__notification_popup.sql)，再同步部署前后端；从 8bb6dd1 升级仅需执行后者。新库只执行初始化脚本。已有自定义操作日志查询不会被覆盖。升级脚本为 AI 模型管理预留菜单 ID 12 和角色菜单关联 ID 12，若已占用需调整脚本中的对应 ID，角色 1 为初始管理员角色。

- 低代码与菜单能力：支持通用 Excel 模板下载/预校验/批量导入、菜单树拖拽调整层级与排序、弹窗打开前置条件与数据源 SQL 父行参数绑定。
- 表格与交互体验：支持列显示/固定与密度视图工具栏、活跃筛选标签、批量输入筛选、选中行统计与快捷复制、页签固定与批量关闭、全局快捷键与帮助弹窗。
- 通知与水印：支持系统配置开启右下角未读通知弹窗及自定义提示音，支持带当前用户的双行交错水印与配置预览。
- 帮助中心支持按菜单维护图文、多语言、常见问题、版本回滚、导入导出和打印手册。
- 列表缺省每页 50 条，继续使用已保存的自定义分页。日期范围可精确到结束时间，操作日志支持关键词搜索。
- 可选 AI 功能包括菜单草稿、规则说明、问答、筛选和操作预览。后端设置 `AGENT_ENABLED=true`，前端构建前设置 `VITE_AGENT_ENABLED=true`。两者默认关闭。启用后由管理员在「AI 模型管理」配置模型和授权，未配置的能力不可用。
- 启用前确认模型服务可以接收用户问题、所选上下文及授权字段。请勿在提示词或 SQL 中包含敏感数据。使用 HTTPS，按需配置 `agent.designer.dictionary` 和 `agent.copilot.actions` 白名单。
- 模型配置默认写入后端工作目录的 `data/agent-settings/`。使用 `AGENT_SETTINGS_MASTER_KEY` 注入独立的 32 字节随机密钥的 Base64 编码，妥善保存并单独备份。不要提交此目录或密钥。
