# SQL配置菜单系统 - 测试指南

## 前提条件

1. 数据库已创建并运行
2. 已执行初始化脚本：`wms-backend/src/main/resources/db/dynamic-menu-init.sql`
3. 后端服务正在运行
4. 前端服务正在运行

## 测试步骤

### 步骤1：登录系统

使用admin账号登录：
- 用户名：`admin`
- 密码：`123456`

### 步骤2：查看菜单

登录成功后，在左侧菜单栏应该能看到：

1. **首页**
2. **系统管理**（展开后应该看到）：
   - 用户管理
   - 角色管理
   - 菜单管理
   - **扩展菜单管理** ← 新增的入口
3. **动态菜单**（根据数据库中的配置）：
   - 入库单管理
   - 出库单管理
   - 库存查询

### 步骤3：访问扩展菜单管理

1. 点击 **系统管理 -> 扩展菜单管理**
2. 应该看到菜单配置管理界面
3. 界面包含：
   - 查询表单（中文名称、类型编码、状态）
   - 操作按钮（新增菜单、查询、重置）
   - 菜单列表表格（树形结构）
   - 分页组件

### 步骤4：创建新的动态菜单

#### 4.1 点击"新增菜单"按钮

#### 4.2 填写基本信息：
```
上级菜单：不选择（顶级菜单）
中文名称：产品管理
英文名称：Product Management
菜单图标：Box
类型编码：MenuType_Menu
菜单位置：MenuPosition_Sidebar
排序号：1
路由路径：/dynamic/product
数据源：wms_product
```

#### 4.3 输入SQL查询语句：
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

#### 4.4 点击"根据SQL生成列配置"

系统会自动解析SQL并生成列配置，包括：
- field: 字段名
- nameCN: 中文名称
- nameEN: 英文名称
- width: 列宽
- isHidden: 是否隐藏
- isReadonly: 是否只读
- isSearchable: 是否可查询
- isFuzzySearchable: 是否可模糊查询
- controlTypeCode: 控件类型

#### 4.5 配置列属性

例如配置"产品编码"列：
```
字段名：productCode
中文名称：产品编码
英文名称：Product Code
列宽：150
隐藏：否
只读：是
可查询：是
模糊查询：是
控件类型：TextBox
```

#### 4.6 配置按钮

可以添加以下按钮：
- 新增（MenuType_AddButton）
- 编辑（MenuType_EditButton）
- 查看（MenuType_ViewButton）
- 删除（MenuType_DeleteButton）
- 导出（MenuType_ExportButton）

#### 4.7 点击"确定"保存

### 步骤5：访问动态菜单

保存成功后：

1. 刷新页面或重新登录
2. 在左侧菜单栏应该能看到新添加的"产品管理"菜单
3. 点击"产品管理"菜单

### 步骤6：使用动态页面

页面应该包含：

#### 查询区域
- 根据配置的"可查询"列自动生成查询表单
- 支持"查询"和"重置"按钮

#### 按钮栏
- 根据配置的按钮列表显示操作按钮
- 例如：新增、编辑、查看、删除、导出、刷新

#### 数据表格
- 根据列配置自动渲染表格
- 支持分页
- 每行有操作按钮（编辑、查看、删除）

## 故障排查

### 问题1：看不到"扩展菜单管理"菜单

**可能原因：**
1. 后端服务未启动
2. 数据库未初始化
3. 用户权限不足

**解决方案：**
1. 检查后端服务是否运行：访问 `http://localhost:8080/api/sys/menu-ext/tree`
2. 检查数据库是否初始化：
```sql
USE wms;
SELECT * FROM sys_menu_ext WHERE is_deleted = 0;
```
3. 确认使用admin账号登录

### 问题2：扩展菜单API调用失败

**检查API：**
```bash
# 获取用户菜单树
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/sys/menu-ext/user/tree

# 获取所有菜单树
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/sys/menu-ext/tree
```

**预期响应：**
```json
{
  "code": 200,
  "message": "success",
  "data": [...]
}
```

### 问题3：动态页面不显示

**检查路由：**
访问 `http://localhost:5173/dynamic/1001`

**检查控制台：**
- 打开浏览器开发者工具（F12）
- 查看Console是否有错误
- 查看Network标签，确认API调用是否成功

### 问题4：SQL查询失败

**常见错误：**
1. 表不存在 - 需要先创建对应的业务表
2. 字段名错误 - 检查SQL中的字段别名
3. 语法错误 - 检查SQL语法

**测试SQL：**
```sql
-- 简单测试（不需要真实表）
SELECT 1 AS id, 'test' AS name
```

## 数据库准备

如果需要测试完整功能，需要创建业务表：

### 创建产品表示例

```sql
USE wms;

CREATE TABLE IF NOT EXISTS `wms_product` (
  `id` BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '产品ID',
  `product_code` VARCHAR(50) NOT NULL COMMENT '产品编码',
  `product_name` VARCHAR(100) NOT NULL COMMENT '产品名称',
  `category` VARCHAR(50) DEFAULT NULL COMMENT '产品分类',
  `price` DECIMAL(10,2) DEFAULT 0 COMMENT '价格',
  `stock_qty` INT(11) DEFAULT 0 COMMENT '库存数量',
  `is_deleted` TINYINT(1) DEFAULT 0 COMMENT '删除标识',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='产品表';

-- 插入测试数据
INSERT INTO `wms_product` (`product_code`, `product_name`, `category`, `price`, `stock_qty`) VALUES
('P001', '产品A', '电子产品', 1999.00, 100),
('P002', '产品B', '电子产品', 2999.00, 50),
('P003', '产品C', '办公用品', 99.00, 500);
```

## 示例菜单配置

### 入库单管理（已包含在初始化脚本中）

菜单ID：1001
路由：`/dynamic/inbound-order`

### 出库单管理（已包含在初始化脚本中）

菜单ID：1002
路由：`/dynamic/outbound-order`

### 库存查询（已包含在初始化脚本中）

菜单ID：1003
路由：`/dynamic/inventory-query`

## 验证清单

- [ ] 用户登录成功
- [ ] 左侧菜单显示"扩展菜单管理"
- [ ] 能打开扩展菜单管理页面
- [ ] 能创建新的动态菜单
- [ ] SQL自动生成列配置功能正常
- [ ] 新创建的菜单显示在左侧菜单栏
- [ ] 点击动态菜单能正常打开页面
- [ ] 查询功能正常
- [ ] 分页功能正常
- [ ] 按钮显示正确

## 调试技巧

### 1. 查看前端状态

在浏览器控制台执行：
```javascript
// 查看用户菜单
import { useUserStore } from '@/store/modules/user'
const userStore = useUserStore()
console.log('静态菜单:', userStore.menus)
console.log('扩展菜单:', userStore.extMenus)
```

### 2. 查看API响应

打开Network标签，筛选XHR请求：
- `/api/sys/menu-ext/user/tree` - 获取用户扩展菜单
- `/api/sys/menu-ext/1001/config` - 获取菜单配置
- `/api/sys/menu-ext/query` - 动态查询数据

### 3. 查看后端日志

检查后端控制台输出，确认：
- SQL是否正确执行
- 参数是否正确传递
- 异常堆栈信息
