# SQL配置菜单系统设计方案

## 一、项目概述

基于C# WMS源码设计的SQL配置菜单系统，通过配置SQL语句和JSON配置，动态生成数据管理页面，无需编写代码即可创建CRUD页面。

### 核心特性
- **零代码开发**：通过SQL配置和JSON配置快速生成数据管理页面
- **动态列配置**：支持多种控件类型（文本框、下拉框、日期选择器等）
- **权限集成**：与现有RBAC权限系统无缝集成
- **灵活查询**：支持动态SQL查询和分页
- **按钮配置**：可配置页面按钮（新增、编辑、删除、导出等）

---

## 二、数据库设计

### 2.1 核心表结构

#### sys_menu_ext（扩展菜单表）
```sql
CREATE TABLE `sys_menu_ext` (
  `id` BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
  `name_cn` VARCHAR(50) NOT NULL COMMENT '中文名称',
  `name_en` VARCHAR(50) DEFAULT NULL COMMENT '英文名称',
  `icon` VARCHAR(50) DEFAULT NULL COMMENT '菜单图标',
  `type_code` VARCHAR(50) NOT NULL COMMENT '类型编码',
  `menu_position_code` VARCHAR(50) DEFAULT NULL COMMENT '菜单位置编码',
  `sort_number` INT(11) DEFAULT 0 COMMENT '排序号',
  `parent_id` BIGINT(20) DEFAULT 0 COMMENT '父菜单ID',
  `url` VARCHAR(200) DEFAULT NULL COMMENT '路由路径',
  `data_source` VARCHAR(100) DEFAULT NULL COMMENT '数据源(表名或视图名)',
  `sql_text` TEXT DEFAULT NULL COMMENT 'SQL查询语句',
  `config_json` TEXT DEFAULT NULL COMMENT '菜单配置JSON',
  `is_enabled` TINYINT(1) DEFAULT 1 COMMENT '是否启用',
  `is_deleted` TINYINT(1) DEFAULT 0 COMMENT '删除标识',
  `create_by` VARCHAR(50) DEFAULT NULL COMMENT '创建人',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` VARCHAR(50) DEFAULT NULL COMMENT '更新人',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='扩展菜单表-SQL配置菜单';
```

#### sys_role_menu_ext（角色菜单关联表）
```sql
CREATE TABLE `sys_role_menu_ext` (
  `id` BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `role_id` BIGINT(20) NOT NULL COMMENT '角色ID',
  `menu_id` BIGINT(20) NOT NULL COMMENT '扩展菜单ID',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `create_by` VARCHAR(50) DEFAULT NULL COMMENT '创建人',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_menu` (`role_id`, `menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='扩展角色菜单关联表';
```

### 2.2 初始化数据

SQL初始化脚本位置：
```
wms-backend/src/main/resources/db/dynamic-menu-init.sql
```

包含三个示例菜单：
1. **入库单管理** (ID: 1001) - 完整CRUD示例
2. **出库单管理** (ID: 1002) - 完整CRUD示例
3. **库存查询** (ID: 1003) - 只读查询示例

---

## 三、后端实现

### 3.1 已创建文件清单

#### 实体类（Entity）
```
src/main/java/com/example/wms/entity/
├── SysMenuExt.java              # 扩展菜单实体
└── SysRoleMenuExt.java          # 角色菜单关联实体
```

#### Mapper接口
```
src/main/java/com/example/wms/modules/system/mapper/
├── MenuExtMapper.java           # 扩展菜单Mapper
└── RoleMenuExtMapper.java       # 角色菜单关联Mapper
```

#### DTO类
```
src/main/java/com/example/wms/modules/system/dto/
├── MenuExtResponse.java         # 菜单响应DTO
├── MenuExtCreateRequest.java    # 创建菜单请求DTO
├── MenuExtUpdateRequest.java    # 更新菜单请求DTO
├── MenuExtQueryRequest.java     # 查询菜单请求DTO
└── DynamicQueryRequest.java     # 动态查询请求DTO

src/main/java/com/example/wms/modules/system/dto/config/
├── MenuConfigDO.java            # 菜单配置对象
├── ColumnConfigDO.java          # 列配置对象
├── ColumnRuleDO.java            # 列验证规则对象
└── ButtonConfigDO.java          # 按钮配置对象
```

#### Service层
```
src/main/java/com/example/wms/modules/system/service/
└── MenuExtService.java          # 扩展菜单Service
```

#### Controller层
```
src/main/java/com/example/wms/modules/system/controller/
└── MenuExtController.java       # 扩展菜单Controller
```

### 3.2 API接口清单

| 接口路径 | 方法 | 说明 |
|---------|------|------|
| /api/sys/menu-ext/user/tree | GET | 获取用户菜单树 |
| /api/sys/menu-ext/tree | GET | 获取所有菜单树 |
| /api/sys/menu-ext/page | GET | 分页查询菜单列表 |
| /api/sys/menu-ext/{id} | GET | 根据ID获取菜单详情 |
| /api/sys/menu-ext/{id}/config | GET | 根据ID获取菜单配置 |
| /api/sys/menu-ext | POST | 新增菜单 |
| /api/sys/menu-ext | PUT | 修改菜单 |
| /api/sys/menu-ext/{id} | DELETE | 删除菜单 |
| /api/sys/menu-ext/query | POST | 动态查询数据 |
| /api/sys/menu-ext/generate-columns | POST | 根据SQL生成列配置 |

### 3.3 config_json配置格式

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

## 四、前端实现（待开发）

### 4.1 需要创建的文件

#### API接口封装
```
src/api/menu-ext.ts
```

#### 通用动态页面组件
```
src/components/DynamicPage.vue           # 动态页面主组件
src/components/DynamicTable.vue          # 动态表格组件
src/components/DynamicForm.vue           # 动态表单组件
src/components/DynamicSearch.vue         # 动态查询组件
src/components/DynamicButtonBar.vue      # 动态按钮栏组件
```

#### 菜单配置管理页面
```
src/views/system/MenuExtManagement.vue   # 扩展菜单管理页面
src/components/MenuExtColumnDialog.vue   # 列配置对话框
src/components/MenuExtSqlEditor.vue      # SQL编辑器组件
```

#### 动态路由集成
```
src/router/dynamic.ts                    # 动态路由处理
src/store/modules/menuExt.ts             # 扩展菜单状态管理
```

### 4.2 核心组件设计

#### DynamicPage.vue - 动态页面主组件

**功能：**
- 根据菜单ID加载菜单配置
- 渲染查询区域、表格、按钮栏
- 处理新增、编辑、删除、导出等操作

**核心逻辑：**
```typescript
// 1. 加载菜单配置
const loadMenuConfig = async (menuId: string) => {
  const { data } = await getMenuConfig(menuId)
  menuConfig.value = data
  // 根据配置渲染查询条件、表格列、按钮
}

// 2. 动态查询
const handleQuery = async (params: any) => {
  const { data } = await queryDynamicData({
    menuId: currentMenuId.value,
    pageNum: currentPage.value,
    pageSize: pageSize.value,
    params
  })
  tableData.value = data.records
  total.value = data.total
}
```

#### DynamicTable.vue - 动态表格组件

**功能：**
- 根据列配置动态渲染表格
- 支持列宽、显示/隐藏、只读等配置
- 支持多种控件类型渲染

**控件类型映射：**
| controlTypeCode | 组件 | 说明 |
|-----------------|------|------|
| TextBox | el-input | 文本框 |
| DropDownList | el-select | 下拉框 |
| DatePicker | el-date-picker | 日期选择器 |
| DateTimePicker | el-date-picker | 日期时间选择器 |
| TextArea | el-input type="textarea" | 多行文本框 |
| CheckBox | el-checkbox | 复选框 |
| RadioButton | el-radio | 单选框 |

### 4.3 动态路由集成方案

#### 方案一：使用动态路由（推荐）

```typescript
// router/index.ts
// 在路由守卫中动态添加路由
router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore()

  // 加载动态菜单
  const dynamicMenus = await loadDynamicMenus()

  // 动态添加路由
  dynamicMenus.forEach(menu => {
    router.addRoute({
      path: menu.url,
      component: () => import('@/components/DynamicPage.vue'),
      meta: {
        menuId: menu.id,
        title: menu.nameCn
      }
    })
  })

  next()
})
```

#### 方案二：使用通配符路由（简单）

```typescript
// router/index.ts
{
  path: '/dynamic/:menuId',
  component: () => import('@/components/DynamicPage.vue'),
  meta: { requiresAuth: true }
}
```

### 4.4 菜单数据集成

修改现有菜单加载逻辑，合并静态菜单和动态菜单：

```typescript
// store/modules/user.ts
const loadMenus = async () => {
  // 1. 加载静态菜单
  const staticMenus = await getStaticMenus()

  // 2. 加载动态菜单
  const dynamicMenus = await getDynamicMenus()

  // 3. 合并菜单
  return [...staticMenus, ...dynamicMenus]
}
```

---

## 五、使用示例

### 5.1 创建一个新的动态菜单

#### 步骤1：准备SQL查询语句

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

#### 步骤2：配置列信息

```json
{
  "field": "productCode",
  "nameCN": "产品编码",
  "nameEN": "Product Code",
  "width": "150",
  "isHidden": false,
  "isReadonly": true,
  "isSearchable": true,
  "isFuzzySearchable": true,
  "controlTypeCode": "TextBox"
}
```

#### 步骤3：通过API或数据库插入菜单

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
```

#### 步骤4：分配角色权限

```sql
INSERT INTO sys_role_menu_ext (role_id, menu_id) VALUES (1, LAST_INSERT_ID());
```

### 5.2 前端访问

用户登录后，菜单中会自动显示"产品管理"，点击后动态生成页面。

---

## 六、后续开发步骤

### 6.1 后端待完成
- [ ] 集成Spring Security获取当前用户ID
- [ ] 实现动态数据的新增、编辑、删除接口
- [ ] 实现数据导出功能
- [ ] 添加SQL注入防护
- [ ] 添加操作日志记录

### 6.2 前端待完成
- [ ] 创建API接口封装（menu-ext.ts）
- [ ] 创建DynamicPage.vue主组件
- [ ] 创建DynamicTable.vue表格组件
- [ ] 创建DynamicForm.vue表单组件
- [ ] 创建DynamicSearch.vue查询组件
- [ ] 创建MenuExtManagement.vue菜单配置页面
- [ ] 集成到现有路由系统
- [ ] 集成到现有权限系统

### 6.3 测试
- [ ] 单元测试
- [ ] 集成测试
- [ ] 性能测试
- [ ] 安全测试

---

## 七、技术亮点

1. **零代码开发**：通过SQL和JSON配置快速生成页面
2. **灵活扩展**：支持自定义控件类型和验证规则
3. **权限集成**：与现有RBAC系统无缝集成
4. **动态路由**：支持运行时动态添加路由
5. **配置管理**：提供可视化的菜单配置界面

---

## 八、参考资源

### C# WMS源码位置
- 后端：`D:\Study\Develop\toby-fms\wms\`
- 前端：`D:\Study\Develop\toby-fms\wms\wms-client-vue3\`

### 关键参考文件
- `MenuManagement.vue` - 菜单管理界面
- `MenuPO.cs` - 菜单实体模型
- `MenuConfigDO.cs` - 菜单配置对象

---

## 九、总结

本设计方案基于C# WMS源码的SQL配置菜单设计，结合Spring Boot + Vue3技术栈，实现了一套完整的零代码动态页面生成系统。

**已完成：**
- 数据库表设计和初始化脚本
- 后端实体类、Mapper、Service、Controller
- DTO和配置对象

**待完成：**
- 前端通用动态页面组件
- 菜单配置管理界面
- 动态路由集成
- 权限系统集成

通过该系统，可以大幅提升开发效率，减少重复代码编写，实现快速业务功能开发。
