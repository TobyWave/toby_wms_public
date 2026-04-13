# WMS首页配置功能 - 后端部署说明

## 已完成的后端开发

### 1. 数据库表 ✅
SQL文件位置: `src/main/resources/db/migration/V202504100__create_dashboard_tables.sql`

包含表:
- `dashboard_config` - 首页配置表
- `dashboard_data_source` - 大屏数据源配置表

### 2. 实体类 (Entity) ✅
- `DashboardConfig.java` - 首页配置实体
- `DashboardDataSource.java` - 数据源配置实体

### 3. 数据访问层 (Mapper) ✅
- `DashboardConfigMapper.java` + XML
- `DashboardDataSourceMapper.java`

### 4. 数据传输对象 (DTO) ✅
- `DashboardConfigQueryRequest` - 查询请求
- `DashboardConfigRequest` - 创建/更新请求
- `DashboardConfigResponse` - 响应
- `DashboardStatsResponse` - 统计数据响应
- `PageResponse` - 分页响应

### 5. 服务层 (Service) ✅
- `DashboardConfigService` + Impl - 首页配置服务
- `DashboardStatsService` + Impl - 统计数据服务
- `DashboardWebSocketService` - WebSocket推送服务

### 6. 控制器 (Controller) ✅
- `DashboardConfigController` - 首页配置API
- `DashboardStatsController` - 统计数据API
- `DashboardTestController` - 测试API

## API接口列表

### 首页配置管理 API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/dashboard/config/default` | 获取默认首页配置 |
| GET | `/api/dashboard/config` | 获取配置列表(分页) |
| GET | `/api/dashboard/config/{id}` | 获取指定配置详情 |
| POST | `/api/dashboard/config` | 创建新配置 |
| PUT | `/api/dashboard/config/{id}` | 更新配置 |
| DELETE | `/api/dashboard/config/{id}` | 删除配置 |
| POST | `/api/dashboard/config/{id}/set-default` | 设为默认配置 |

### 统计数据 API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/dashboard/stats/overview` | 获取首页概览数据 |
| GET | `/api/dashboard/stats/inventory` | 获取库存统计 |
| GET | `/api/dashboard/stats/inbound` | 获取入库统计 |
| GET | `/api/dashboard/stats/outbound` | 获取出库统计 |
| GET | `/api/dashboard/stats/location-usage` | 获取库位利用率 |
| GET | `/api/dashboard/stats/order-completion` | 获取订单完成率 |
| GET | `/api/dashboard/stats/operation-efficiency` | 获取作业效率 |

### WebSocket推送

- **连接地址**: `ws://localhost:8080/ws/notifications`
- **订阅频道**:
  - `/topic/dashboard/overview` - 概览数据推送
  - `/topic/dashboard/inventory` - 库存数据推送
  - `/topic/dashboard/inbound` - 入库数据推送
  - `/topic/dashboard/outbound` - 出库数据推送

- **推送频率**: 每30秒自动推送一次（可通过配置调整）

## 部署步骤

### 1. 执行数据库脚本

```sql
-- 执行迁移脚本
source wms-backend/src/main/resources/db/migration/V202504100__create_dashboard_tables.sql;
```

或者直接在数据库中执行脚本内容。

### 2. 编译项目

```bash
cd wms-backend
mvn clean compile
```

### 3. 启动应用

```bash
mvn spring-boot:run
```

### 4. 验证API

访问 Swagger UI 测试API:
```
http://localhost:8080/doc.html
```

或使用 curl 测试:

```bash
# 获取默认配置
curl -X GET "http://localhost:8080/api/dashboard/config/default" \
  -H "Authorization: Bearer YOUR_TOKEN"

# 获取统计数据
curl -X GET "http://localhost:8080/api/dashboard/stats/overview" \
  -H "Authorization: Bearer YOUR_TOKEN"

# 触发WebSocket推送测试
curl -X POST "http://localhost:8080/api/dashboard/test/push-data" \
  -H "Authorization: Bearer YOUR_TOKEN"
```

## 功能验证清单

### 基础功能验证

- [ ] API接口可正常访问
- [ ] 可以创建首页配置
- [ ] 可以更新首页配置
- [ ] 可以删除首页配置
- [ ] 可以设为默认配置
- [ ] 可以获取统计数据

### WebSocket验证

- [ ] WebSocket连接成功
- [ ] 可以订阅数据频道
- [ ] 可以接收实时数据推送
- [ ] 手动推送功能正常

### 前后端联调

- [ ] 前端可以正常加载配置
- [ ] 前端可以正常保存配置
- [ ] 前端大屏模式正常显示
- [ ] 前端实时数据更新正常

## 注意事项

1. **统计数据实现**: 当前 `DashboardStatsServiceImpl` 中的统计数据是模拟数据，需要根据实际业务表实现真实的统计查询。

2. **权限控制**: 所有API都需要Bearer Token认证，确保用户已登录。

3. **文件上传**: 背景图片上传功能使用现有的文件上传接口 `/api/file/upload`。

4. **性能优化**: WebSocket定时推送每30秒执行一次，生产环境建议根据实际需求调整频率或改为事件驱动。

5. **数据安全**: 配置中的敏感信息（如API密钥）应加密存储。

## 后续优化建议

1. **统计数据实现**: 根据实际业务表实现真实的统计查询逻辑
2. **缓存机制**: 对统计数据添加Redis缓存，提高性能
3. **数据源配置**: 实现数据源配置功能，支持动态配置API数据源
4. **权限细化**: 添加配置管理的权限控制
5. **审计日志**: 记录配置变更历史
6. **导入导出**: 支持配置的导入导出功能

## 故障排查

### 问题1: API返回404
- 检查Controller是否被正确扫描
- 确认应用已正常启动

### 问题2: WebSocket连接失败
- 检查WebSocketConfig配置
- 确认SockJS客户端配置正确
- 检查网络防火墙设置

### 问题3: 数据库表不存在
- 确认已执行数据库迁移脚本
- 检查数据库连接配置

### 问题4: 统计数据返回空
- 检查Service实现中的业务逻辑
- 确认业务表中是否有数据
