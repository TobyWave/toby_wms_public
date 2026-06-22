# SQL 配置菜单系统设计方案

> 本文档描述 TOBY-WMS **低代码/零代码引擎**的设计原理。
> 文档内容与代码实际状态对齐；如有出入，以 `AGENTS.md` 和代码为准。
> 配套阅读：`AGENTS.md`（项目协作指南 + 架构地图）。

---

## 一、设计目标

通过 **SQL + JSON 配置**动态生成数据管理页面，**无需编写 Controller / Vue 页面**即可创建 CRUD 业务功能。

### 核心理念

- **配置驱动**：业务页面 = 一条列表查询 SQL + 一份 JSON 配置（列 / 按钮 / 从表 / 树）。改业务优先改配置，而非写代码。
- **运行时渲染**：前端单一壳页面 `SystemDataPage.vue` 根据菜单配置动态渲染，业务菜单**不进路由表**。
- **SQL 即数据源**：列表数据来自菜单配置的 `sql_text`；按钮操作通过 `buttonConfigType`（`sql`/`api`/`page`/`procedure`）执行。
- **安全护栏**：所有动态 SQL 经 `SqlParserUtil` 白名单校验（仅 SELECT/INSERT/UPDATE/DELETE），占位符统一 `#{name}`。

### 支持的页面类型（`pageType`）

| pageType | 说明 | 典型场景 |
|---|---|---|
| `directory` | 目录节点，不渲染页面 | 菜单分组 |
| `simple` | 简单列表页 | 单表 CRUD |
| `master_detail` | 主从表（主表 + 多从表，多字段关联） | 订单 + 订单明细 |
| `tree_table` | 树表关联（左树 + 右列表） | 按分类查看物资 |

---

## 二、数据模型

### 2.1 核心表 `sys_menu`

存储菜单配置，实体类 `com.example.wms.entity.SysMenu`。关键字段：

| 字段 | 说明 |
|---|---|
| `id` | 雪花 ID（`IdType.ASSIGN_ID`） |
| `page_name` | 页面名称 |
| `parent_id` | 父菜单 ID（构成菜单树） |
| `url` | 路由路径 |
| `type_code` | 节点类型：`MenuType_Menu` / `ButtonType_*`（按钮类型） |
| `page_type` | **页面类型**：`directory` / `simple` / `master_detail` / `tree_table` |
| `table_name` | 业务表名（用于生成按钮 SQL） |
| `sql_text` | **列表查询 SQL**（支持 `#{param}` 占位符） |
| `config_json` | **页面配置 JSON**（列 / 按钮 / 从表 / 树，详见第三章） |
| `i18n_json` | 多语言配置 JSON |
| `status` | 0=禁用 / 1=启用 |
| `deleted` | 逻辑删除（`@TableLogic`，0=未删 / 1=已删） |
| `create_time/by`、`update_time/by` | 审计字段（`MetaObjectHandler` 自动填充） |

### 2.2 关联表

- `sys_role_menu` — 角色 ↔ 菜单授权
- `sys_role_button` — 角色 ↔ 按钮授权（按钮权限粒度）
- `sys_button` — 按钮权限表（由 `syncMenuButtons` 从菜单配置同步生成）
- `sys_menu_archive` — 菜单配置归档（支持 `rollbackMenuConfig` 回滚）

### 2.3 SQL 脚本位置

- 初始化：`wms-backend/src/main/resources/db/toby_wms_init.sql`
- 迁移：`wms-backend/src/main/resources/db/migration/`（按版本累积）

---

## 三、`config_json` 配置体系

`config_json` 反序列化为 `MenuConfigDO`（`modules/system/dto/config/`），是整个系统的**配置核心**。

### 3.1 配置对象层次

```
MenuConfigDO                       # 菜单配置总对象
├── columnList:    List<ColumnConfigDO>          # 主表列配置
├── buttonList:    List<ButtonConfigDO>          # 主表按钮配置
├── detailTables:  List<DetailTableConfigDO>     # 从表配置（master_detail / tree_table 用）
├── treeConfig:    TreeTableConfigDO             # 树配置（tree_table 用）
├── i18nJson:      String                        # 多语言 JSON
├── enableCheckbox / enablePagination            # 主表多选 / 分页开关
└── sortField / sortOrder / defaultPageSize      # 默认排序与分页
```

### 3.2 列配置 `ColumnConfigDO`

每个列定义查询、显示、表单的行为：

| 字段 | 说明 |
|---|---|
| `field` / `columnName` | 字段名 / 数据库列名 |
| `controlTypeCode` | **控件类型**（统一 `ControlType_` 前缀，见 3.5） |
| `width` / `isHidden` / `isReadonly` | 显示控制 |
| `isSearchable` / `isFuzzySearchable` / `isAdvancedSearch` | 查询行为（主查询栏 vs 高级查询抽屉） |
| `isPrimaryKey` | 标记主键字段（用于雪花 ID 生成，每表一个） |
| `isSortable` / `sortOrder` | 排序支持 |
| `dataSource` | 下拉框选项来源（SQL 或 JSON） |
| `rules` / `validationRules` | 校验规则（`required`/`email`/`pattern`/`min`/`maxLength`...） |

### 3.3 按钮配置 `ButtonConfigDO`

按钮是低代码的"动作单元"，支持四种执行方式：

| `buttonConfigType` | 执行方式 | 关键字段 |
|---|---|---|
| `sql` | 执行 SQL（INSERT/UPDATE/DELETE） | `sqlText`、`allowMultipleSql`、`maxSqlCount` |
| `api` | 调用外部 API | `apiUrl`、`apiMethod`、`apiParams` |
| `page` | 打开弹窗子页面 | `pageConfig`（`ButtonPageConfigDO`） |
| `procedure` | 调用存储过程 | `procedureName`、`procedureParams`、`procedureReturnType` |

**按钮行为字段**：
- `showForm` — 是否弹出表单（`true` 收集输入再执行，`false` 直接执行）
- `requireSelection` / `selectionMode` — 是否需选行、单选/多选/无
- `colorType` — 按钮颜色（primary/success/warning/danger/info）
- `formFields` — 按钮专属表单字段（JSON，覆盖全局列配置；场景：同一表多个编辑按钮显示不同字段）
- `${ids}` 占位符 — 批量操作时替换为选中行的主键列表

### 3.4 从表与树配置

**`DetailTableConfigDO`**（主从表 / 树表的从表）：
- `dataMapping: List<{sourceField, targetField, description}>` — **多字段关联**（核心）
  - 例：`[{sourceField:"id", targetField:"project_id"}]` → 生成 `WHERE project_id = ?`
- `sqlText` / `columnList` / `buttonList` — 从表独立配置
- `treeConfig` / `linkField` — 树表关联专用（左树值关联右表查询字段）

**`TreeTableConfigDO`**（左树构建规则）：
- 两种模式二选一：
  - `parentField` — 标准父子树（如 `parent_id`）
  - `groupField` + `groupLabels` — 按字段值分组（如按 `status` 分组，`{"0":"禁用","1":"启用"}`）
- `labelField` / `valueField` — 节点显示与值字段
- `defaultExpandAll` / `showCheckbox` / `checkStrictly` — 树行为

**`ButtonPageConfigDO`**（按钮弹窗子页面，`buttonConfigType=page`）：
- `dialogType: dialog | drawer` + `pageWidth/pageHeight/drawerDirection`
- 自身可再嵌套 `simple/master_detail/tree_table` 结构（`pageType` + `detailTables` + `treeConfig`）
- `buttonFieldMapping` — 把父页面字段值或常量注入弹窗按钮 SQL 的 `#{占位符}`

### 3.5 控件类型（统一 `ControlType_` 前缀）

> **重要约定**：控件类型必须用 `ControlType_` 前缀，**不要用裸名**（如 `TextBox`）。
> 见 commit `ea63d75`，前后端共享此约定。

| controlTypeCode | 前端组件 | 用途 |
|---|---|---|
| `ControlType_String` | `el-input` | 文本框（默认兜底） |
| `ControlType_Password` | `el-input type=password` | 密码框 |
| `ControlType_Number` | `el-input-number` | 数字框 |
| `ControlType_Boolean` | 显示为 是/否 | 布尔值 |
| `ControlType_Date` | `el-date-picker daterange` | 日期（查询为范围） |
| `ControlType_DateTime` | `el-date-picker datetimerange` | 日期时间（查询为范围） |
| `ControlType_Select` | `el-select`（需配 `dataSource`） | 下拉框 |
| `ControlType_MultiSelect` | `el-select multiple` | 多选下拉 |
| `ControlType_MultiLineText` | `el-input type=textarea` | 多行文本 |
| `ControlType_FileUpload` | 文件上传 + 下载链接 | 文件 |
| `ControlType_ImageUpload` | 图片上传 + 缩略图预览 | 图片 |

---

## 四、后端实现

### 4.1 核心 API（`MenuController`，前缀 `/api/sys/menu`）

| 端点 | 方法 | 说明 |
|---|---|---|
| `/user/tree` | GET | 当前用户菜单树（admin 全量；普通用户按角色） |
| `/tree` | GET | 全量菜单树（菜单管理页用，不应用 i18n） |
| `/tree/i18n` | GET | 全量菜单树（应用 i18n） |
| `/permission-tree` | GET | 含按钮的权限树（角色授权用） |
| `/page` | GET | 分页查询菜单列表 |
| `/get-by-id` | POST | 菜单详情 |
| `/config` | POST | **取菜单配置**（返回 `MenuConfigDO`，前端渲染入口） |
| `/query` | POST | **动态查询列表数据**（`DynamicQueryRequest`） |
| `/tree-data` | POST | 树形数据（`tree_table` 左树） |
| `/generate-columns` | POST | 由 SQL 反推列配置 |
| `/data-source/query` | POST | 下拉数据源查询 |
| `/i18n`、`/get-i18n` | POST | 多语言配置保存/读取 |
| `/sync-buttons`、`/buttons` | POST | 按钮权限同步、按钮列表 |
| `/copy`、`/archive/list`、`/rollback` | POST | 复制 / 归档列表 / 回滚 |
| `/export`、`/import` | POST | 菜单配置导出/导入 |
| `/export-data`、`/export-large-data` | POST | 页面数据导出（SXSSF 大数据量） |

> 废弃代码提示：`modules/system/dto/system/` 下的 `GetPageConfigRequest`/`HandleButtonRequest` 等是早期草案，**未启用**，不要参考。

### 4.2 引擎核心 `MenuService`

`modules/system/service/MenuService.java`（3000+ 行）是低代码引擎，关键能力：

- **`queryDynamicData(DynamicQueryRequest)`**（约 720 行）— 列表查询核心：
  - 解析菜单 `sql_text`，替换 `#{param}` 占位符
  - 按 `dataMapping` 拼接主从表多字段关联条件
  - 构造分页（`IPage<Map<String, Object>>`）
  - 应用排序、i18n 翻译
- `getMenuConfig(Long)` — 读取并反序列化 `config_json`
- `getTreeData(TreeDataRequest)` — 树表左树数据
- `generateColumnsFromSql(String)` — 由 SQL 元数据反推列配置
- `queryDataSource(String)` — 执行下拉数据源 SQL
- `exportPageData` / `exportLargeData` — 同步/异步（SXSSF）导出
- `syncMenuButtons` — 把 `config_json` 中的按钮同步到 `sys_button` 权限表
- `copyMenu` / `rollbackMenuConfig` / `importMenuConfig` / `exportMenuConfig` — 菜单运维

### 4.3 动态查询请求 `DynamicQueryRequest`

| 字段 | 说明 |
|---|---|
| `menuId` | 菜单 ID |
| `pageNum` / `pageSize` | 分页 |
| `params: Map` | 查询参数（对应 SQL 中的 `#{key}`） |
| `sql` | 自定义 SQL（仅 SELECT，优先级高于菜单配置；用于从表查询等） |
| `detailTableIndex` | 从表索引（主从表查询从表时用） |
| `parentData: Map` | **父页面行数据**（`dataMapping` 据此提取字段值） |
| `sortField` / `sortOrder` | 排序 |
| `locale` / `i18nConfig` | 多语言 |
| `pageColumnConfig` | 弹窗页面列配置（弹窗内按钮执行 SQL 时取主键/密码字段用） |

> `masterKeyValue` 已 `@Deprecated`，被 `parentData` + `dataMapping` 多字段关联取代。

### 4.4 SQL 安全 `SqlParserUtil`

**所有动态 SQL 执行路径必经此校验，不可绕过：**
- 白名单：仅 `SELECT` / `INSERT` / `UPDATE` / `DELETE`
- 黑名单：禁 `DROP` / `TRUNCATE` / `ALTER` / `CREATE` / `GRANT` / `REVOKE` / `EXEC`
- 占位符：`#{\w+}` 正则匹配
- 多语句：`ButtonConfigDO.allowMultipleSql` + `maxSqlCount`（上限 50）

### 4.5 存储过程 `ProcedureExecutor`

`buttonConfigType=procedure` 时由 `ProcedureExecutor` 执行：
- 基于 `JdbcTemplate` + `CallableStatement`
- 参数配置 `ProcedureParamConfigDO`：`IN` / `OUT` / `INOUT`，`#{field}` 占位符取值
- 名称正则校验、最多 50 参数、30s 超时
- 返回 `resultSet` / `outParams` / `both`

---

## 五、前端实现

### 5.1 动态页面渲染链路

```
登录 → /api/sys/menu/user/tree（菜单树）
     → userStore.menusList → SidebarMenuItem 递归渲染侧边栏
点击菜单 → MainView.vue（Tab 多页签）
        → SystemDataPage.vue（壳页面，含骨架屏）
        → /api/sys/menu/config（取 MenuConfigDO）
        → 按 pageType 渲染查询栏 + 表格 + 按钮栏 + 从表/树
        → /api/sys/menu/query（列表数据）
```

### 5.2 关键组件

| 组件 | 职责 |
|---|---|
| `views/system/SystemDataPage.vue` | 动态页面壳（核心渲染器） |
| `components/MainView.vue` | Tab 多页签主内容区 |
| `components/ButtonPageContent.vue` | 按钮弹窗子页面（dialog/drawer） |
| `components/ButtonFormDialog.vue` | 按钮表单对话框 |
| `components/ButtonFormFieldEditor.vue` | 按钮表单字段编辑器 |
| `components/ProcedureParamEditor.vue` | 存储过程参数编辑器 |
| `components/TableSettingsDialog.vue` | 表格列设置 |
| `layout/SidebarMenuItem.vue` | 菜单树递归渲染 |

### 5.3 类型定义与 API

`modules/system/api/menu.ts` 定义全部 TS 类型（与后端 `*DO` 一一对应）+ 约 25 个 API 方法。**改后端 `*DO` 必须同步改这里的 TS 类型，否则前端渲染会崩。**

### 5.4 权限

- 登录响应携带 `buttonIds`；`userStore.hasButtonPermission(buttonId)` 控制按钮显隐
- `admin` 用户全通过（硬编码，见 `MenuController.isSuperAdmin()`）
- 菜单可见性由 `/user/tree` 按角色过滤

---

## 六、使用示例

### 6.1 新建一个简单列表页

**步骤 1**：编写列表查询 SQL（支持 `#{param}` 占位符）
```sql
SELECT
  id, product_code AS productCode, product_name AS productName,
  category, price, stock_qty AS stockQty, create_time AS createTime
FROM wms_product
WHERE deleted = 0
  AND product_code LIKE CONCAT('%', #{productCode}, '%')
ORDER BY create_time DESC
```

**步骤 2**：在菜单管理界面新建菜单，填入：
- `page_type = simple`
- `table_name = wms_product`
- `sql_text` = 上述 SQL
- `config_json`：配置列（`productCode` 设为查询条件、`ControlType_String`）+ 按钮（新增/编辑/删除，`buttonConfigType=sql`）

**步骤 3**：分配角色权限（`sys_role_menu` + `sys_role_button`）

### 6.2 新建主从表页

- `page_type = master_detail`
- 主表 `sql_text` + 列配置如常
- `config_json.detailTables` 配置从表：
  ```json
  {
    "tableLabel": "订单明细",
    "sqlText": "SELECT * FROM order_detail WHERE order_id = #{orderId}",
    "dataMapping": [
      { "sourceField": "id", "targetField": "order_id" }
    ],
    "columnList": [...]
  }
  ```
- 前端点击主表行 → 自动用行数据的 `id` 作为 `parentData` 查询从表

### 6.3 配置一个执行 SQL 的新增按钮

```json
{
  "buttonCode": "MenuType_AddButton",
  "buttonName": "新增",
  "buttonConfigType": "sql",
  "showForm": true,
  "selectionMode": "none",
  "sqlText": "INSERT INTO wms_product (id, product_code, product_name, price) VALUES (#{id}, #{productCode}, #{productName}, #{price})",
  "colorType": "primary"
}
```
- `#{id}` 若对应列 `isPrimaryKey=true`，后端自动填雪花 ID
- `#{productCode}` 等从表单输入收集

### 6.4 批量删除按钮（`${ids}` 占位符）

```json
{
  "buttonConfigType": "sql",
  "selectionMode": "multiple",
  "requireSelection": true,
  "showForm": false,
  "sqlText": "UPDATE wms_product SET deleted = 1 WHERE id IN (${ids})"
}
```
`${ids}` 会被替换为选中行的主键逗号分隔列表（非参数化，仅限主键场景）。

---

## 七、设计取舍与边界

### 7.1 为什么不用硬编码 Controller

- **开发效率**：新增业务页面从"写 4 个文件 + 路由 + 权限"降到"配置一条 SQL + 一份 JSON"
- **一致性**：所有页面共享同一套查询/分页/导出/i18n/权限逻辑
- **可移植**：菜单配置可 `export/import` 整体搬迁

### 7.2 何时**不应**用配置（需写代码）

- 引入**新控件类型**（如富文本、地图）——需扩展 `ControlType_*` + 前端渲染分支
- 引入**新按钮行为**（如调用第三方 webhook）——需扩展 `buttonConfigType`
- 引入**新页面类型**——需改 `pageType` 枚举 + `MenuService` + 前端壳
- 复杂的跨表事务/业务校验——建议封装成存储过程（`procedure`）或独立 API（`api`）

### 7.3 安全边界

- 动态 SQL **只做参数化**（`#{}`），**不拼字符串**；`${ids}` 仅限主键批量场景
- `SqlParserUtil` 白名单是最后防线，不可绕过
- 菜单配置入口本身受 RBAC 保护（仅管理员角色可见菜单管理页）

---

## 八、参考资源

- `AGENTS.md` — 项目协作指南与架构地图（**先读**）
- 后端代码：
  - `modules/system/service/MenuService.java`（引擎核心）
  - `modules/system/dto/config/`（配置 DO 体系）
  - `utils/SqlParserUtil.java`（SQL 安全）
- 前端代码：
  - `views/system/SystemDataPage.vue`（动态页面壳）
  - `modules/system/api/menu.ts`（类型 + API）
- API 文档：运行后端后访问 `http://localhost:8080/doc.html`（Knife4j）
