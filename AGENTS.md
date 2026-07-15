# AGENTS.md — TOBY-WMS 项目协作指南

> 本文件为 AI 编码代理（ZCode / Claude / Codex / Gemini 等）在本仓库工作时提供项目上下文、架构地图与协作约定。
> 内容反映代码的**实际**状态，如有与文档冲突以本文件和代码为准。

---

## 0. TL;DR — 一分钟看懂本项目

TOBY-WMS 是一个**低代码/零代码 WMS（仓储管理）平台**。核心特色：**业务页面由数据库中的「菜单配置」驱动，前端动态渲染，无硬编码业务 CRUD Controller**。

- **后端**：Spring Boot 3.1 + Java 21 + MyBatis-Plus 3.5 + MySQL + JWT。`MenuService`（3000+ 行）是低代码引擎核心。
- **前端**：Vue 3 + TypeScript + Vite 5 + Element Plus + Pinia。`SystemDataPage.vue` 是动态页面渲染器。
- **关键认知**：几乎所有"业务功能"都是**配置出来的**，不是写出来的。改业务页面优先改配置（菜单 SQL / 列 / 按钮 JSON），而非写代码。
- **语言**：项目文档与 commit message 为**中文**，代码标识符用英文。回复用户请用中文。

---

## 1. 项目布局

```
toby_wms/
├── wms-backend/        # Spring Boot 3 后端（Maven 单模块）
├── wms-frontend/       # Vue 3 + Vite 前端
├── docs/               # 设计文档（SQL 配置菜单系统设计方案等）
└── AGENTS.md           # 本文件 — AI 代理协作指南
```

**仓库根目录为 Git 根**。后端、前端是两个独立工程，各自有自己的依赖与构建，不要混用命令的工作目录。

---

## 2. 技术栈速查

### 后端 `wms-backend`
| 项 | 选型 |
|----|------|
| 框架 | Spring Boot **3.1.12**，Java **21** |
| ORM | **MyBatis-Plus 3.5.5**（注解为主，几乎无 XML；动态 SQL 走 `JdbcTemplate` 直接执行） |
| 数据库 | **MySQL 8**（dev: `localhost:3308/bj1_hc_a`，root/changeme） |
| 缓存 | Redis（Jedis，**当前在 yml 中被注释禁用**） |
| 安全 | Spring Security + **JWT**（jjwt 0.12.5，24h 过期） |
| 文档 | **Knife4j 4.5.0**（OpenAPI 3，`/doc.html`） |
| Excel | Apache POI 5.2.5（含 SXSSF 大数据导出） |
| 实时 | Spring WebSocket（STOMP，带 JWT 鉴权） |
| 其他 | Lombok、Spring AOP（操作日志切面）、定时任务（`@EnableScheduling`） |

### 前端 `wms-frontend`
| 项 | 选型 |
|----|------|
| 框架 | **Vue 3.4**（`<script setup lang="ts">` Composition API） |
| 语言 | **TypeScript 5.2**，`strict: true` |
| 构建 | **Vite 5**，dev 端口 **9001** |
| UI | **Element Plus 2.7** + `@element-plus/icons-vue`（全局注册图标） |
| 状态 | **Pinia**（setup 风格 `defineStore`） |
| 路由 | Vue Router 4，**hash 模式** |
| HTTP | **axios**（自封装，baseURL 硬编码 `/api`） |
| i18n | vue-i18n v9（zh-CN 默认 / en-US / th-TH） |
| 图表 | **VChart**（`@visactor/vchart`，**非 ECharts**） |
| 大屏布局 | `vue-grid-layout` + go-view |
| WebSocket | `@stomp/stompjs` + `sockjs-client` |
| 样式 | Sass（modern-compiler，全局注入 `variables.scss`） |

---

## 3. 后端架构地图

### 3.1 包结构（主包 `com.example.wms`）

```
com.example.wms
├── WmsApplication                # 启动类（@MapperScan("modules.**.mapper") + @EnableScheduling，启动恢复定时任务）
├── common/                       # Result<T> 统一响应、PasswordUtil
├── entity/                       # 全局实体（Sys* 前缀：SysUser/SysMenu/SysRole/SysButton/SysOperLog…；业务实体不带 Sys）
├── enums/  exception/  annotation/  aspect/   # 枚举、全局异常、@Log 注解与 AOP 切面
├── config/                       # Security/MybatisPlus/Redis/WebSocket/Async/Jackson/Knife4j 配置类
├── security/                     # JwtUtils/JwtAuthenticationFilter/LoginUser/UserDetailsServiceImpl
├── utils/                        # SqlParserUtil（SQL 白名单校验，核心安全组件）、IpUtils
├── controller/  service/  dto/   # 通用功能（目前仅文件上传）
└── modules/                      # ★ 按业务域切分
    ├── auth/        {controller, service, dto}              # 登录/登出/个人信息/改密  → /api/auth
    ├── system/      {controller, service, mapper, dto, scheduler}  # ★ 低代码引擎 + 系统管理
    ├── dashboard/   {controller, service[/impl], mapper, dto}      # BI 看板/大屏/数据源
    └── test/        {controller}                            # 按钮测试 API
```

> 注意：`system` 模块下的 service 类**直接放在 `service/` 包下**（如 `MenuService.java`），**不是** `service/impl/` 风格。仅 `dashboard` 模块用了 `service/impl/`。新建 service 时遵循同模块已有风格。

### 3.2 低代码引擎（最核心，必须理解）

**数据驱动模型**：`sys_menu` 表存菜单配置，字段含 `sql_text`（列表查询 SQL）、`config_json`（列/按钮/从表/树配置）、`i18n_json`、`table_name`、`page_type`。

**页面类型 `pageType`**：
- `simple` — 简单列表页
- `master_detail` — 主从表（主表 + 多个从表，用 `dataMapping` 多字段关联）
- `tree_table` — 树表关联（左树 + 右列表）
- `directory` — 目录节点（不渲染页面）

**按钮配置类型 `buttonConfigType`**：`sql` / `api` / `page`（弹窗子页面）/ `procedure`（存储过程）

**动态查询入口**：`MenuController` (`/api/sys/menu`) 提供
- `POST /config` — 取菜单配置（返回 `MenuConfigDO`）
- `POST /query` — 动态查询列表数据（`DynamicQueryRequest`，**约 720 行核心方法 `queryDynamicData`**）
- `POST /tree-data` — 树形数据
- `POST /generate-columns` — 由 SQL 反推列配置
- `POST /data-source/query` — 数据源下拉查询

**关键文件**：
- `modules/system/service/MenuService.java` — **3000+ 行的低代码引擎**。任何关于"列表查询/按钮 SQL 执行/分页/导出/从表关联/树形数据"的逻辑都在这里。
- `modules/system/dto/config/` — 配置 DO 体系：`MenuConfigDO`、`ButtonConfigDO`、`ColumnConfigDO`、`ColumnRuleDO`、`ButtonFormFieldConfigDO`、`ButtonPageConfigDO`、`DetailTableConfigDO`、`TreeTableConfigDO`、`ProcedureParamConfigDO`
- `modules/system/dto/DynamicQueryRequest.java` — 动态查询请求（含 `dataMapping` 多字段关联、分页、排序、i18n）
- `utils/SqlParserUtil.java` — **SQL 安全校验**：白名单仅 SELECT/INSERT/UPDATE/DELETE，禁止 DROP/TRUNCATE/ALTER/CREATE/GRANT/REVOKE/EXEC，`#{\w+}` 占位符。修改 SQL 执行逻辑务必过这里。
- `modules/system/service/ProcedureExecutor.java` — 存储过程执行（JdbcTemplate + CallableStatement，30s 超时，最多 50 参数）

**废弃代码提示**：`modules/system/dto/system/` 下有一组未被 Controller 引用的 DTO（`GetPageConfigRequest`、`HandleButtonRequest` 等），是早期 API 草案，**不要参考它们**。实际以 `MenuController` + `DynamicQueryRequest` 为准。

### 3.3 其他后端模块

- **动态定时任务**：`modules/system/scheduler/ScheduledTaskManager` + `DynamicTaskInvoker`，`WmsApplication.run()` 启动时调用 `ScheduledTaskService.restoreRunningTasks()` 恢复。
- **WebSocket**：站内通知实时推送 + 看板实时更新（`WebSocketService`、`DashboardWebSocketService`，带 JWT 鉴权拦截器）。
- **操作日志**：`@Log(module=, businessType=, description=)` 注解 + `LogAspect` AOP 切面落 `sys_oper_log`。
- **菜单归档与回滚**：`SysMenuArchive` + `rollbackMenuConfig`/`importMenuConfig`/`exportMenuConfig`。
- **大数据量异步导出**：`exportPageData`/`exportLargeData`（POI SXSSF）+ 导出任务表。

### 3.4 后端命名与编码约定

- **统一返回**：所有 Controller 返回 `com.example.wms.common.Result<T>` = `{ code:Integer, message:String, data:T }`。成功 code=200。工厂方法 `Result.success()` / `success(data)` / `error(code,msg)`。
- **DTO 后缀**（强约定）：请求 `*CreateRequest`/`*UpdateRequest`/`*QueryRequest`/`*IdRequest`/`*IdsRequest`（批量）；响应 `*Response`/`*TreeResponse`/`*ExportData`；数据库配置对象 `*DO`（放 `dto/config/`）。
- **实体**：系统类 `Sys*` 前缀，业务类无前缀。统一 Lombok `@Data` + MyBatis-Plus 注解。
- **审计字段自动填充**：`create_time/create_by/update_time/update_by` 由 `MybatisPlusConfig` 的 `MetaObjectHandler` 自动填充（取 SecurityContext 当前用户名）。新建带审计字段的实体无需手动赋值。
- **逻辑删除**：字段 `deleted`（1 已删 / 0 未删），`@TableLogic`。主键策略 `id-type: assign_id`（**雪花算法**）。
- **分页**（两套并存）：① MyBatis-Plus 原生 `IPage<T>`/`Page<T>`；② 自定义 `PageResponse<T>`（`pageNum/pageSize/total/pages/records`）。字段名统一 `pageNum`/`pageSize`/`sortField`/`sortOrder`。
- **超级管理员**：硬编码 `username == "admin"` 跳过权限校验（见 `MenuController.isSuperAdmin()`）。改权限逻辑时注意这点。
- **路由前缀**：系统类 `/api/sys/...`，认证 `/api/auth`，看板 `/api/dashboard/...`，多语言 `/api/system/language/...`。

---

## 4. 前端架构地图

### 4.1 目录结构（双重组织：根级经典目录 + `modules/` 业务域）

```
src/
├── api/                # 全局 API 汇总（index.ts re-export modules）
├── assets/styles/      # SCSS（main.scss / variables.scss 全局注入）
├── components/         # 全局公共组件（13 个，见 4.4）
├── layout/             # 主框架（index.vue + SidebarMenuItem 递归）
├── locales/            # i18n（zh-CN / en-US / th-TH）
├── modules/            # ★ 按业务域自治：{api, views, stores, types, components}
│   ├── auth/           # 登录/个人信息
│   ├── dashboard/      # 首页配置 + BI 大屏（charts/ 下含 WmsCard/Pie/Line/Bar/Number）
│   ├── notification/   # 通知中心
│   └── system/         # 菜单/字典/角色/用户/日志/配置
├── router/             # index.ts（路由表）+ permission.ts（守卫）
├── store/modules/      # 全局 Pinia：user / locale / systemConfig / tagsView / notification
├── types/              # 全局 TS 类型（User / Menu / ApiResponse）
├── utils/              # request.ts（axios）/ websocket.ts / browserConfig.ts
└── views/              # 路由级页面（dashboard/system/redirect/error）
```

> **组织约定**：全局通用能力放根级目录；特定业务域的所有东西（api + views + store + types + 组件）收敛进 `modules/<域>/`。新业务模块照此办理。

### 4.2 动态页面系统（前端核心）

实际业务菜单**不在路由表中**，由后端 `/api/sys/menu/user/tree` 返回菜单树，存入 `userStore.menusList`，`SidebarMenuItem` 递归渲染。点击菜单 → `MainView.vue` 的 **Tab 多页签**机制加载 `SystemDataPage`。

- **壳页面**：`src/views/system/SystemDataPage.vue`（路由 `SystemDataPage` / `DynamicRoute`，含骨架屏）
- **按钮弹窗子页面**：`src/components/ButtonPageContent.vue`（支持 dialog/drawer）
- **按钮表单对话框**：`src/components/ButtonFormDialog.vue`
- **表单字段编辑器**：`src/components/ButtonFormFieldEditor.vue`
- **存储过程参数编辑器**：`src/components/ProcedureParamEditor.vue`
- **表格设置**：`src/components/TableSettingsDialog.vue`
- **类型定义 + API**：`src/modules/system/api/menu.ts`（定义 `MenuConfig`/`ColumnConfig`/`ButtonConfig`/`ButtonPageConfig`/`DetailTableConfig`/`TreeTableConfig`/`DataMapping` 等全部模型，约 25 个 API 方法）

**控件类型统一前缀**：`ControlType_Date` / `ControlType_DateTime` / `ControlType_Select` / `ControlType_TextBox` 等（**不要用裸名**，参见 commit `ea63d75`）。

### 4.3 BI 大屏系统

- 配置页：`src/views/system/HomePageConfig.vue`
- 渲染入口：`src/views/dashboard/DashboardView.vue` → `modules/dashboard/components/DynamicHome.vue`（blank / background / dashboard 三模式）
- 大屏渲染器：`modules/dashboard/components/DashboardViewer.vue`（`vue-grid-layout` 栅格拖拽）
- 图表组件：`modules/dashboard/components/charts/`（基于 **VChart**，不是 ECharts）
- 实时刷新：WebSocket 推送（`dashboardWs`）

### 4.4 全局公共组件（`src/components/`）

`MainView`（Tab 主内容区）、`ButtonPageContent`、`ButtonFormDialog`、`ButtonFormFieldEditor`、`ProcedureParamEditor`、`TableSettingsDialog`、`Breadcrumb`、`LanguageSwitcher`、`I18nConfigDialog`、`NotificationCenter`、`Watermark`、`PasswordDialog`、`UserRoleDialog`、`RoleMenuDialog`。

**注意**：无独立封装的 `BaseTable`/`BaseForm` 基类——表单/表格逻辑直接内联在 `SystemDataPage.vue` / `ButtonPageContent.vue` 中（文件较大），靠共享 TS 类型保证一致。

### 4.5 前端编码约定

- **HTTP 封装**：`utils/request.ts`，`baseURL='/api'`（**硬编码**，dev 靠 Vite proxy、prod 靠 Nginx）。响应拦截解包 `{code,message,data}`，`code===200` 返回 `data`。401 防重复处理（`isHandling401`）。
- **API 组织**：每模块 `api/<域>.ts` 导出 `xxxApi` 对象；`src/api/index.ts` 做 `export *` 聚合。
- **Store**：setup 风格 `defineStore('name', () => {...})`；token/userInfo/buttonIds/locale 存 localStorage（手动读写，**未用持久化插件**）。
- **权限**：`userStore.hasButtonPermission(buttonId)`；`admin` 全通过。登录响应带 `buttonIds`。
- **路由守卫**：`router/permission.ts`，NProgress 进度条，白名单 `['/login','/404','/401']`，首次拉菜单并异步预加载菜单配置。
- **别名**：`@` → `src`（vite + tsconfig 双配置）。
- **全局 SCSS 注入**：`@use "@/assets/styles/variables.scss" as *;`（vite.config.ts 配置）。
- **图标**：main.ts 全局注册 Element Plus 图标，模板里 `<component :is="menu.icon" />` 动态渲染。
- **Element Plus locale** 随语言切换（main.ts）。

### 4.6 已知坑点

- `request.ts` baseURL 硬编码 `/api`，**未读 `.env` 的 `VITE_API_URL`**。改后端端口要改 `vite.config.ts` 的 proxy，不是 `.env`。
- `.env.production` 的 `VITE_API_URL=http://203.0.113.123:9001` 是生产服务器地址，提交前确认是否敏感。
- `src/modules/system/views/menu/temp.txt` 是临时文件，忽略。
- `build` 脚本先跑 `vue-tsc` 类型检查（strict 模式），TS 错误会让构建失败。

---

## 5. 构建与运行命令

> 在对应工程目录下执行，**不要在仓库根目录跑**。

### 后端（`wms-backend/`）
```bash
mvn clean install          # 编译打包
mvn spring-boot:run        # 本地运行（端口 8080）
```
- 入口：`com.example.wms.WmsApplication`
- 配置：`src/main/resources/application.yml`（dev）；`config/application-prod.yml`（生产外置）
- Swagger：`http://localhost:8080/doc.html`
- 打包时 `config/` 被复制到 `target/config/`（生产外置配置用）

### 前端（`wms-frontend/`）
```bash
npm install
npm run dev      # 开发，端口 9001，自动开浏览器，代理 /api 和 /uploads → localhost:8080
npm run build    # vue-tsc 类型检查 + vite build
npm run preview  # 预览构建产物
```

### 数据库
- 初始化脚本：`wms-backend/src/main/resources/db/toby_wms_init.sql`
- 迁移脚本目录：`wms-backend/src/main/resources/db/migration/`（看板、通知、系统配置、导出任务、定时任务、菜单归档、存储过程示例等）
- 样例：`wms-backend/sql/technologyproject_tree_structure.sql`（树形结构）

---

## 5.5 跨平台开发约定（Windows + macOS）

项目会在 Windows 与 macOS 之间切换开发，已做以下统一配置，**改动时务必遵守**：

### 换行符（由 `.gitattributes` 强制）
- 仓库内所有文本文件统一 **LF**；`.bat`/`.cmd`/`.ps1` 保留 CRLF；`.sh` 强制 LF。
- **不要**手动改文件换行符；不要禁用 `.gitattributes`。新文件加进来会自动归一化。
- 偶尔跑一次 `git add --renormalize .` 把漂移的换行符拉回统一。

### 环境与路径
- **后端 JDK 21**：通过系统 `PATH` 解析，不要在 `pom.xml` 里写绝对路径或 `<executable>`（曾踩过 Windows 路径硬编码导致 Mac 编译失败的坑）。
- **IDEA/VSCode 个人配置不入库**：`.idea/workspace.xml`、`.vscode/settings.json` 等已在 `.gitignore`；每台机器各自配置 Project SDK（macOS 上装 JDK 21 即可，不要求固定 vendor 名）。
- 前端代理 `/api`、`/uploads` → `localhost:8080`，跨平台一致；改后端端口去改 `wms-frontend/vite.config.ts`。

### 环境变量与凭据（重要）
- **本地开发零配置启动**：`application.yml` 的 dev profile 已给出默认值（`DB_PASSWORD=changeme`、`JWT_SECRET=dev-only-jwt-secret-...32b`）。IDEA 直接 Run / `mvn spring-boot:run` 即可，**不需要设任何环境变量**。
- **`.env.example` 是文档不是配置**：项目未引入 dotenv 库，Spring **不会自动读取** `.env` 文件。它只是"项目依赖哪些环境变量"的清单。需要覆盖默认值时，在 IDEA Run Configuration → Environment Variables 手动填，或在操作系统层注入。
- **生产部署必须注入真实凭据**：`config/application-prod.yml` 的 `JWT_SECRET`/`DB_PASSWORD` 默认值为空，`JwtUtils` 启动时会 fail-fast 校验（拒绝空值、示例值、<32 字节的密钥）。Docker 部署用 `-e JWT_SECRET=xxx -e DB_PASSWORD=xxx` 注入。
- **凭据不进 jar**：`pom.xml` 配置了打包时排除 `application*.yml`，jar 内无任何配置文件；运行时通过 `--spring.config.additional-location=config/` 加载外置配置（`Dockerfile` 已处理）。
- **本地覆盖示例**：要临时连别的库，在 IDEA Run Configuration → Environment variables 填 `DB_HOST=192.168.1.100`（覆盖 dev 默认 localhost），无需改代码。

### OS 产物忽略
`.DS_Store`、`._*`、`.Spotlight-V100`、`.Trashes`（mac）、`Thumbs.db`、`Desktop.ini`（win）均已忽略。若发现新混入，扩 `.gitignore` 而非手动删。

---

## 6. Git 与提交约定

- 主分支：`main`（也是默认 PR 目标分支）。当前仅有 `main`。
- **Commit message 风格**（中文，Conventional Commits 前缀）：
  - `feat: <新增功能>` — 最常用
  - `fix: <修复>`
  - `refactor: <重构>`
  - 偶尔有纯中文描述无前缀的提交（历史遗留，新提交请带前缀）
- **分支策略**：用户未明确要求时，**不要主动 commit/push**；在 `main` 上需要改代码时先开分支。
- 提交前确认没有把本地敏感配置（数据库密码、服务器 IP `203.0.113.123`、JWT secret）误带入。
- **换行符**：提交时只关心代码改动本身；若 `git diff` 里出现整文件 `\r` ↔ `\n` 变化，先用 `git add --renormalize <file>` 归一化再提交，避免污染 diff。

---

## 7. 协作约定（给 AI 代理的硬性规则）

### 7.1 先理解"配置驱动"，再动代码
收到"加一个 XX 业务页面 / XX 字段 / XX 按钮"类需求时，**第一反应是检查能否通过菜单配置（SQL + JSON）实现**，而不是写新 Controller/页面。只有涉及框架能力（新控件类型、新按钮行为、新页面类型）才需要写代码。

### 7.2 改动低代码引擎要格外小心
`MenuService.java`（3000+ 行）、`SystemDataPage.vue`、`menu.ts`（类型+API）是系统命脉，牵一发动全身。改动前：
1. 通读相关方法/类型，理解 `dataMapping`、`buttonConfigType`、`pageType`、`ControlType_*` 等约定。
2. 动态 SQL 执行路径必过 `SqlParserUtil`，**不要绕过白名单校验**。
3. 前后端配置模型（`*DO` ↔ TS 类型）必须同步，否则前端渲染会崩。

### 7.3 命名与风格
- 后端：严格遵循 §3.4 的 DTO 后缀、`Result<T>`、`Sys*` 实体、审计字段自动填充约定。
- 前端：新业务放 `modules/<域>/`；控件类型用 `ControlType_` 前缀；setup 风格 store。
- **写代码要像周围的代码**：匹配现有注释密度、命名习惯、缩进。

### 7.4 验证
- 前端改完跑 `npm run build` 确认 TS 类型通过（strict 模式）。
- 后端改完跑 `mvn clean compile` 至少确认编译通过。
- 涉及动态 SQL/菜单配置的改动，优先用 Swagger（`/doc.html`）或前端实际页面验证。

### 7.5 安全
- **不要**在动态 SQL 里引入未参数化的用户输入；占位符统一用 `#{name}`。
- 不要提交真实密码、密钥、生产服务器地址。`application.yml` 里的凭据是 dev 环境的，改动时保持本地化。
- SQL 执行类改动需确认 `SqlParserUtil` 仍能拦截危险语句。

### 7.6 沟通
- 默认用**中文**回复用户。
- 报告结果要如实：测试失败就贴输出，跳过的步骤要说明，不要粉饰。

---

## 8. 关键文件速查表

| 关注点 | 路径 |
|--------|------|
| 后端入口 | `wms-backend/src/main/java/com/example/wms/WmsApplication.java` |
| 后端配置 | `wms-backend/src/main/resources/application.yml` |
| **低代码引擎核心** | `wms-backend/src/main/java/com/example/wms/modules/system/service/MenuService.java` |
| 动态查询入口 Controller | `wms-backend/.../modules/system/controller/MenuController.java` |
| 动态查询请求 DTO | `wms-backend/.../modules/system/dto/DynamicQueryRequest.java` |
| 配置 DO 体系 | `wms-backend/.../modules/system/dto/config/` |
| SQL 安全校验 | `wms-backend/.../com/example/wms/utils/SqlParserUtil.java` |
| 存储过程执行 | `wms-backend/.../modules/system/service/ProcedureExecutor.java` |
| 统一响应 | `wms-backend/.../com/example/wms/common/Result.java` |
| MyBatis-Plus 配置 | `wms-backend/.../com/example/wms/config/MybatisPlusConfig.java` |
| Mapper XML（仅看板） | `wms-backend/src/main/resources/mapper/dashboard/DashboardConfigMapper.xml` |
| 前端入口 | `wms-frontend/src/main.ts` |
| 路由表 / 守卫 | `wms-frontend/src/router/index.ts`、`permission.ts` |
| axios 封装 | `wms-frontend/src/utils/request.ts` |
| 用户 store | `wms-frontend/src/store/modules/user.ts` |
| **动态页面壳** | `wms-frontend/src/views/system/SystemDataPage.vue` |
| **动态页面类型+API** | `wms-frontend/src/modules/system/api/menu.ts` |
| 按钮弹窗页面 | `wms-frontend/src/components/ButtonPageContent.vue` |
| 按钮表单对话框 | `wms-frontend/src/components/ButtonFormDialog.vue` |
| Tab 主视图 | `wms-frontend/src/components/MainView.vue` |
| BI 大屏入口 | `wms-frontend/src/modules/dashboard/components/DynamicHome.vue` |
| WebSocket 客户端 | `wms-frontend/src/utils/websocket.ts` |
| 构建配置 | `wms-frontend/vite.config.ts`、`tsconfig.json` |

---

## 9. 参考文档

- `docs/SQL配置菜单系统设计方案.md` — 低代码引擎设计原理（**强烈推荐先读**）
- `wms-backend/DASHBOARD_API_README.md`、`wms-frontend/DASHBOARD_SETUP.md` — 看板前后端文档
- `wms-backend/docs/notification-api-backend.md` — 通知系统后端 API 文档
- `wms-frontend/docs/notification-usage.md` — 通知系统使用指南（面向最终用户）
- `wms-backend/deploy/README.md` — 1Panel / Docker 部署指南

---

*本文件基于 2026-06-17 的代码状态编写。架构演进后请同步更新本文件。*
