# 首页配置功能 - 安装和部署说明

## 已完成的工作

### 前端组件和功能
✅ 类型定义文件 (`src/modules/dashboard/types/dashboard-config.ts`)
✅ API服务 (`src/modules/dashboard/api/dashboard-config.ts`)
✅ Pinia Store (`src/modules/dashboard/stores/dashboard-config.ts`)
✅ WebSocket实时数据支持 (`src/utils/websocket.ts`)
✅ 动态首页容器组件 (`src/modules/dashboard/components/DynamicHome.vue`)
✅ 大屏预览器组件 (`src/modules/dashboard/components/DashboardViewer.vue`)
✅ 基础图表组件:
   - WmsNumberChart (数字指标)
   - WmsBarChart (柱状图)
   - WmsLineChart (折线图)
   - WmsPieChart (饼图)
   - WmsCardChart (卡片)
✅ 首页配置管理页面 (`src/views/system/HomePageConfig.vue`)
✅ 路由配置更新
✅ 首页视图更新

## 需要手动完成的步骤

### 1. 安装npm依赖包

由于网络/权限问题，需要手动运行以下命令安装依赖：

```bash
cd wms-frontend

# 方案1: 使用国内镜像
npm install go-view @visactor/vchart @visactor/vchart-theme vue-grid-layout@next --registry=https://registry.npmmirror.com --ignore-scripts

# 方案2: 如果方案1失败，先关闭IDE/编辑器，然后重试
# 或者以管理员权限运行命令
```

**注意**: 如果遇到文件权限问题，请确保：
- 关闭所有IDE和编辑器
- 关闭杀毒软件
- 以管理员身份运行命令行

### 2. 后端API开发

需要后端团队开发以下API接口：

#### 2.1 首页配置管理API

```
GET    /api/dashboard/config/default     # 获取默认首页配置
GET    /api/dashboard/config             # 获取配置列表(分页)
GET    /api/dashboard/config/:id         # 获取指定配置详情
POST   /api/dashboard/config             # 创建新配置
PUT    /api/dashboard/config/:id         # 更新配置
DELETE /api/dashboard/config/:id         # 删除配置
POST   /api/dashboard/config/:id/set-default  # 设为默认配置
```

#### 2.2 文件上传API

```
POST   /api/file/upload                  # 上传背景图片
```

#### 2.3 WMS统计数据API

```
GET    /api/dashboard/stats/overview     # 首页概览数据
GET    /api/dashboard/stats/inventory    # 库存统计
GET    /api/dashboard/stats/inbound      # 入库统计
GET    /api/dashboard/stats/outbound     # 出库统计
GET    /api/dashboard/stats/location-usage    # 库位利用率
GET    /api/dashboard/stats/order-completion  # 订单完成率
GET    /api/dashboard/stats/operation-efficiency  # 作业效率
```

#### 2.4 WebSocket实时数据推送

```
WS     /ws/dashboard                     # WebSocket连接地址
```

订阅频道:
- `/topic/dashboard/overview` - 概览数据推送
- `/topic/dashboard/inventory` - 库存变化推送
- `/topic/dashboard/inbound` - 入库实时数据
- `/topic/dashboard/outbound` - 出库实时数据

### 3. 数据库表创建

执行以下SQL创建数据库表：

```sql
-- 首页配置表
CREATE TABLE dashboard_config (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  config_name VARCHAR(100) NOT NULL COMMENT '配置名称',
  config_type ENUM('blank', 'background', 'dashboard') DEFAULT 'blank' COMMENT '配置类型',
  background_image VARCHAR(500) COMMENT '背景图片URL',
  layout_config JSON COMMENT '布局配置',
  chart_config JSON COMMENT '图表配置',
  theme_config JSON COMMENT '主题配置',
  is_default TINYINT(1) DEFAULT 0 COMMENT '是否为默认配置',
  is_active TINYINT(1) DEFAULT 1 COMMENT '是否启用',
  created_by BIGINT COMMENT '创建人ID',
  updated_by BIGINT COMMENT '更新人ID',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_default (is_default) COMMENT '只能有一个默认配置',
  KEY idx_config_type (config_type),
  KEY idx_is_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='首页配置表（系统级）';

-- 大屏数据源配置表
CREATE TABLE dashboard_data_source (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL COMMENT '数据源名称',
  type ENUM('api', 'websocket', 'static') NOT NULL COMMENT '数据源类型',
  url VARCHAR(500) COMMENT 'API地址或WebSocket地址',
  method VARCHAR(10) COMMENT 'HTTP方法（GET/POST等）',
  headers JSON COMMENT '请求头',
  params JSON COMMENT '请求参数',
  refresh_interval INT COMMENT '刷新间隔（秒）',
  is_active TINYINT(1) DEFAULT 1,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_type (type),
  KEY idx_is_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='大屏数据源配置';
```

### 4. 菜单配置

在系统菜单管理中添加"首页配置"菜单项：

- 菜单名称: 首页配置
- 路由路径: /system/homepage-config
- 组件路径: system/HomePageConfig
- 图标: Monitor
- 排序: 根据需要调整
- 父级菜单: 系统管理

### 5. 测试验证

#### 5.1 功能测试清单
- [ ] 访问首页，确认空白模式正常显示
- [ ] 创建背景图片配置，上传图片并预览
- [ ] 创建大屏配置，设置主题
- [ ] 配置设为默认，刷新首页验证生效
- [ ] 编辑配置功能正常
- [ ] 删除配置功能正常
- [ ] 大屏图表渲染正常（需要安装依赖后）

#### 5.2 性能测试
- [ ] 首页加载时间 < 3秒
- [ ] 图表渲染流畅
- [ ] 配置切换响应及时

## 功能说明

### 支持的首页模式

1. **空白模式** (blank)
   - 简单的空白页面，适合不需要大屏展示的场景

2. **背景图片模式** (background)
   - 全屏背景图片展示
   - 支持自定义上传图片
   - 适合品牌展示或简单场景

3. **大屏模式** (dashboard)
   - 完整的BI大屏展示
   - 支持多种图表类型（折线图、柱状图、饼图、仪表盘等）
   - 支持拖拽布局
   - 支持主题切换（明亮、暗黑、科技蓝）
   - 支持实时数据更新（WebSocket）

### 主题系统

支持三种预设主题：
- **明亮模式** (light): 白色背景，适合白天使用
- **暗黑模式** (dark): 深色背景，适合夜间使用
- **科技蓝** (tech): 蓝色科技感，适合监控大屏

## 常见问题

### Q: npm install 失败怎么办？
A:
1. 尝试使用国内镜像源: `--registry=https://registry.npmmirror.com`
2. 关闭IDE和杀毒软件后重试
3. 以管理员身份运行命令
4. 删除 node_modules 文件夹后重新安装

### Q: 图表不显示？
A:
1. 确认已安装所有依赖包
2. 检查浏览器控制台是否有错误
3. 确认后端API返回正确的数据格式
4. 检查图表配置是否正确

### Q: 实时数据不更新？
A:
1. 确认WebSocket连接已建立
2. 检查后端WebSocket服务是否正常运行
3. 确认订阅的频道名称正确
4. 检查浏览器控制台WebSocket连接状态

## 后续优化建议

1. **大屏设计器**: 开发可视化拖拽设计器，让用户可以通过拖拽方式设计大屏
2. **更多图表类型**: 添加更多图表类型（3D图表、地图、热力图等）
3. **模板系统**: 提供预设的大屏模板，用户可以快速选择使用
4. **导出功能**: 支持将大屏导出为图片或PDF
5. **多语言支持**: 添加多语言支持
6. **权限控制**: 添加更细粒度的权限控制

## 联系支持

如有问题，请联系开发团队或查看项目文档。
