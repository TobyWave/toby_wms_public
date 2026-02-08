# SQL配置菜单系统 - 前后端集成完成

## 概述

基于C# WMS源码设计的SQL配置菜单系统已完成前后端开发和集成。通过配置SQL语句和JSON配置，可以动态生成数据管理页面，无需编写代码即可创建CRUD页面。

---

## 已完成的工作

### 后端部分

#### 1. 数据库设计
**文件：** `wms-backend/src/main/resources/db/dynamic-menu-init.sql`

- `sys_menu_ext` - 扩展菜单表（支持SQL配置、列配置JSON）
- `sys_role_menu_ext` - 角色菜单关联表
- 包含三个完整的示例数据（入库单、出库单、库存查询）

#### 2. 实体类
**文件：** `wms-backend/src/main/java/com/example/wms/entity/`
- `SysMenuExt.java` - 扩展菜单实体
- `SysRoleMenuExt.java` - 角色菜单关联实体

#### 3. Mapper接口
**文件：** `wms-backend/src/main/java/com/example/wms/modules/system/mapper/`
- `MenuExtMapper.java` - 扩展菜单Mapper（包含自定义SQL查询）
- `RoleMenuExtMapper.java` - 角色菜单关联Mapper

#### 4. DTO类
**文件：** `wms-backend/src/main/java/com/example/wms/modules/system/dto/`
- `MenuExtResponse.java` - 菜单响应DTO
- `MenuExtCreateRequest.java` - 创建菜单请求DTO
- `MenuExtUpdateRequest.java` - 更新菜单请求DTO
- `MenuExtQueryRequest.java` - 查询菜单请求DTO
- `DynamicQueryRequest.java` - 动态查询请求DTO
- `config/MenuConfigDO.java` - 菜单配置对象
- `config/ColumnConfigDO.java` - 列配置对象
- `config/ColumnRuleDO.java` - 列验证规则对象
- `config/ButtonConfigDO.java` - 按钮配置对象

#### 5. Service层
**文件：** `wms-backend/src/main/java/com/example/wms/modules/system/service/`
- `MenuExtService.java` - 扩展菜单Service
  - 菜单树构建
  - 动态SQL查询
  - 列配置自动生成
  - 分页查询

#### 6. Controller层
**文件：** `wms-backend/src/main/java/com/example/wms/modules/system/controller/`
- `MenuExtController.java` - 扩展菜单Controller
  - 10个REST API接口

### 前端部分

#### 1. API接口封装
**文件：** `wms-frontend/src/modules/system/api/menuExt.ts`
- 完整的TypeScript类型定义
- 10个API方法封装
- 工具函数（配置解析、类型映射）

#### 2. 动态页面组件
**文件：** `wms-frontend/src/components/`
- `DynamicTable.vue` - 动态表格组件（支持多种控件类型）
- `DynamicSearch.vue` - 动态查询组件（支持展开/收起）
- `DynamicButtonBar.vue` - 动态按钮栏组件
- `DynamicPage.vue` - 动态页面主组件（整合所有子组件）

#### 3. 菜单配置管理界面
**文件：** `wms-frontend/src/modules/system/views/menu-ext/MenuExtView.vue`
- 完整的CRUD功能
- 树形菜单展示
- 列配置对话框
- SQL自动生成列配置
- 可视化配置界面

#### 4. 路由集成
**文件：** `wms-frontend/src/router/index.ts`
- 添加扩展菜单管理路由
- 添加动态页面通配符路由 `/dynamic/:menuId`

#### 5. 状态管理集成
**文件：** `wms-frontend/src/store/modules/user.ts`
- 添加扩展菜单状态管理
- 登录时自动加载扩展菜单

#### 6. 权限控制集成
**文件：** `wms-frontend/src/router/permission.ts`
- 扩展菜单权限验证
- 动态路由权限检查
- 超级管理员跳过权限检查

---

## 核心API接口

| 接口路径 | 方法 | 说明 |
|---------|------|------|
| `/api/sys/menu-ext/user/tree` | GET | 获取用户菜单树 |
| `/api/sys/menu-ext/tree` | GET | 获取所有菜单树 |
| `/api/sys/menu-ext/page` | GET | 分页查询菜单列表 |
| `/api/sys/menu-ext/{id}` | GET | 根据ID获取菜单详情 |
| `/api/sys/menu-ext/{id}/config` | GET | 根据ID获取菜单配置 |
| `/api/sys/menu-ext` | POST | 新增菜单 |
| `/api/sys/menu-ext` | PUT | 修改菜单 |
| `/api/sys/menu-ext/{id}` | DELETE | 删除菜单 |
| `/api/sys/menu-ext/query` | POST | 动态查询数据 |
| `/api/sys/menu-ext/generate-columns` | POST | 根据SQL生成列配置 |

---

## config_json配置格式

```json
{
  "columnList": [
    {
      "field": "orderNo",
      "nameCN": "入库单号",
      "nameEN": "Order No",
      "width": "150",
      "isHidden": false,
      "isReadonly": true,
      "isSearchable": true,
      "isFuzzySearchable": true,
      "controlTypeCode": "TextBox"
    },
    {
      "field": "orderStatus",
      "nameCN": "订单状态",
      "nameEN": "Status",
      "width": "100",
      "isHidden": false,
      "isReadonly": false,
      "isSearchable": true,
      "isFuzzySearchable": false,
      "controlTypeCode": "DropDownList",
      "dataSource": "SELECT 1 AS value, '待入库' AS label UNION ALL SELECT 2 AS value, '已入库' AS label"
    }
  ],
  "buttonList": [
    {
      "buttonCode": "MenuType_AddButton",
      "nameCN": "新增",
      "nameEN": "Add",
      "icon": "Plus",
      "type_code": "MenuType_AddButton",
      "sortNumber": 1
    }
  ]
}
```

---

## 使用流程

### 1. 创建动态菜单

#### 方式一：通过菜单配置界面

1. 登录系统，进入"系统管理 -> 扩展菜单管理"
2. 点击"新增菜单"
3. 填写基本信息：
   - 中文名称：产品管理
   - 类型编码：MenuType_Menu
   - 路由路径：/dynamic/product
   - 数据源：wms_product
4. 输入SQL查询语句：
```sql
SELECT
  id AS "id",
  product_code AS "productCode",
  product_name AS "productName",
  category AS "category",
  price AS "price",
  stock_qty AS "stockQty",
  create_time AS "createTime"
FROM wms_product
WHERE is_deleted = 0
${params}
```
5. 点击"根据SQL生成列配置"
6. 配置列属性（是否可查询、控件类型等）
7. 配置按钮（新增、编辑、删除、导出等）
8. 保存

#### 方式二：直接插入数据库

```sql
INSERT INTO sys_menu_ext (
  name_cn, name_en, icon, type_code, sort_number,
  url, data_source, sql_text, config_json
) VALUES (
  '产品管理', 'Product', 'Box', 'MenuType_Menu', 1,
  '/dynamic/product', 'wms_product',
  'SELECT ... ${params}',
  '{"columnList": [...], "buttonList": [...]}'
);

-- 分配角色权限
INSERT INTO sys_role_menu_ext (role_id, menu_id)
SELECT 1, LAST_INSERT_ID();
```

### 2. 访问动态菜单

1. 用户登录后，菜单中会自动显示配置的动态菜单
2. 点击菜单，系统会：
   - 加载菜单配置（列配置、按钮配置）
   - 根据配置动态渲染查询区域、表格、按钮栏
   - 执行SQL查询数据
3. 用户可以进行：
   - 查询（根据可查询列）
   - 新增/编辑/删除（根据配置的按钮）
   - 导出数据

---

## 控件类型支持

| controlTypeCode | 组件 | 说明 |
|-----------------|------|------|
| TextBox | el-input | 文本框 |
| DropDownList | el-select | 下拉框 |
| DatePicker | el-date-picker | 日期选择器 |
| DateTimePicker | el-date-picker | 日期时间选择器 |
| TextArea | el-input type="textarea" | 多行文本框 |
| CheckBox | el-checkbox | 复选框 |
| RadioButton | el-radio | 单选框 |

---

## 菜单类型

| typeCode | 说明 |
|----------|------|
| MenuType_Menu | 菜单页面 |
| MenuType_AddButton | 添加按钮 |
| MenuType_EditButton | 编辑按钮 |
| MenuType_ViewButton | 查看按钮 |
| MenuType_DeleteButton | 删除按钮 |
| MenuType_ExportButton | 导出按钮 |
| MenuType_ImportButton | 导入按钮 |
| MenuType_OperationButton | 操作按钮 |

---

## 文件清单

### 后端文件
```
wms-backend/src/main/java/com/example/wms/
├── entity/
│   ├── SysMenuExt.java
│   └── SysRoleMenuExt.java
├── modules/system/
│   ├── mapper/
│   │   ├── MenuExtMapper.java
│   │   └── RoleMenuExtMapper.java
│   ├── dto/
│   │   ├── MenuExtResponse.java
│   │   ├── MenuExtCreateRequest.java
│   │   ├── MenuExtUpdateRequest.java
│   │   ├── MenuExtQueryRequest.java
│   │   ├── DynamicQueryRequest.java
│   │   └── config/
│   │       ├── MenuConfigDO.java
│   │       ├── ColumnConfigDO.java
│   │       ├── ColumnRuleDO.java
│   │       └── ButtonConfigDO.java
│   ├── service/
│   │   └── MenuExtService.java
│   └── controller/
│       └── MenuExtController.java
└── resources/db/
    └── dynamic-menu-init.sql
```

### 前端文件
```
wms-frontend/src/
├── modules/system/
│   ├── api/
│   │   └── menuExt.ts
│   └── views/menu-ext/
│       └── MenuExtView.vue
├── components/
│   ├── DynamicPage.vue
│   ├── DynamicTable.vue
│   ├── DynamicSearch.vue
│   └── DynamicButtonBar.vue
├── router/
│   ├── index.ts (已更新)
│   └── permission.ts (已更新)
├── store/modules/
│   └── user.ts (已更新)
└── api/
    └── index.ts (已更新)
```

---

## 后续开发建议

### 1. 数据操作功能
目前动态查询已完成，建议添加：
- 动态新增接口（根据SQL INSERT模板）
- 动态编辑接口（根据SQL UPDATE模板）
- 动态删除接口（根据SQL DELETE模板）
- 数据导出功能（Excel、CSV）

### 2. 权限细化
- 按钮级别的权限控制
- 列级别的权限控制（数据脱敏）
- 数据行级权限控制

### 3. 性能优化
- 菜单配置缓存
- SQL查询结果缓存
- 分页优化（大数据量场景）

### 4. 安全增强
- SQL注入防护增强
- 敏感数据脱敏
- 操作日志记录

### 5. 用户体验
- 表格列宽拖拽调整
- 列显示/隐藏配置
- 查询条件保存
- 导入数据功能

---

## 技术亮点

1. **零代码开发**：通过SQL配置和JSON配置快速生成页面
2. **灵活扩展**：支持自定义控件类型和验证规则
3. **权限集成**：与现有RBAC系统无缝集成
4. **动态路由**：支持运行时动态添加路由
5. **配置管理**：提供可视化的菜单配置界面
6. **类型安全**：完整的TypeScript类型定义

---

## 总结

SQL配置菜单系统已完整实现并集成到现有系统中。通过该系统，开发人员可以通过配置SQL和JSON快速创建数据管理页面，大幅提升开发效率。

**已完成：**
- 数据库表设计和初始化脚本
- 后端实体类、Mapper、Service、Controller
- 前端API接口封装
- 动态页面组件（表格、查询、按钮栏、主页面）
- 菜单配置管理界面
- 路由集成
- 状态管理集成
- 权限控制集成

**待完成：**
- 动态数据的新增、编辑、删除接口
- 数据导出功能
- 操作日志记录
- 性能优化
