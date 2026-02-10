# 通知系统后端API文档

## 概述

通知系统提供完整的RESTful API接口和WebSocket实时推送功能，支持用户通知的创建、查询、标记已读、删除等操作。

## 数据库表

### sys_notification

系统通知表，存储所有用户通知记录。

**表结构：**

```sql
CREATE TABLE `sys_notification` (
    `id` BIGINT NOT NULL COMMENT '通知ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `type` VARCHAR(20) NOT NULL COMMENT '通知类型',
    `title` VARCHAR(500) NOT NULL COMMENT '通知标题',
    `title_params` JSON COMMENT '标题参数（用于i18n模板替换）',
    `content` TEXT NOT NULL COMMENT '通知内容',
    `content_params` JSON COMMENT '内容参数（用于i18n模板替换）',
    `link` VARCHAR(500) COMMENT '跳转链接/路由',
    `link_text` VARCHAR(200) COMMENT '链接文本（i18n key）',
    `is_read` TINYINT DEFAULT 0 COMMENT '是否已读: 0-未读, 1-已读',
    `priority` VARCHAR(20) DEFAULT 'normal' COMMENT '优先级: low-低, normal-普通, high-高, urgent-紧急',
    `category` VARCHAR(20) DEFAULT 'informational' COMMENT '分类: actionable-可操作, informational-信息性',
    `data` JSON COMMENT '额外数据（JSON格式）',
    `read_time` DATETIME COMMENT '阅读时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标识: 0-正常, 1-已删除',
    `created_by` VARCHAR(50) COMMENT '创建人',
    `created_time` DATETIME NOT NULL COMMENT '创建时间',
    `updated_by` VARCHAR(50) COMMENT '更新人',
    `updated_time` DATETIME COMMENT '更新时间',
    PRIMARY KEY (`id`),
    INDEX `idx_user_read` (`user_id`, `is_read`),
    INDEX `idx_user_created` (`user_id`, `created_time` DESC),
    INDEX `idx_type` (`type`),
    INDEX `idx_priority` (`priority`),
    INDEX `idx_created_time` (`created_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统通知表';
```

**字段说明：**

| 字段名 | 类型 | 说明 |
|-------|------|------|
| id | BIGINT | 通知ID，使用雪花算法生成 |
| user_id | BIGINT | 接收通知的用户ID |
| type | VARCHAR(20) | 通知类型：system/task/warning/error/success/info |
| title | VARCHAR(500) | 通知标题，支持i18n key |
| title_params | JSON | 标题参数，用于i18n模板替换 |
| content | TEXT | 通知内容，支持i18n key |
| content_params | JSON | 内容参数，用于i18n模板替换 |
| link | VARCHAR(500) | 跳转链接或前端路由 |
| link_text | VARCHAR(200) | 链接文本的i18n key |
| is_read | TINYINT | 是否已读：0-未读，1-已读 |
| priority | VARCHAR(20) | 优先级：low/normal/high/urgent |
| category | VARCHAR(20) | 分类：actionable/informational |
| data | JSON | 额外数据，JSON格式存储 |
| read_time | DATETIME | 阅读时间 |
| deleted | TINYINT | 逻辑删除标识：0-正常，1-已删除 |
| created_by | VARCHAR(50) | 创建人 |
| created_time | DATETIME | 创建时间 |
| updated_by | VARCHAR(50) | 更新人 |
| updated_time | DATETIME | 更新时间 |

## REST API 接口

### 基础路径

```
/api/notifications
```

### 认证方式

所有接口都需要Bearer Token认证：

```
Authorization: Bearer {jwt_token}
```

### 接口列表

#### 1. 分页查询通知

**请求：**
```http
POST /api/notifications/page
Content-Type: application/json

{
  "pageNum": 1,
  "pageSize": 20,
  "type": "system",
  "unreadOnly": false,
  "priority": "urgent",
  "keyword": "库存"
}
```

**请求参数：**

| 参数名 | 类型 | 必填 | 说明 |
|-------|------|------|------|
| pageNum | Integer | 否 | 页码，默认1 |
| pageSize | Integer | 否 | 页大小，默认20 |
| type | String | 否 | 通知类型筛选 |
| unreadOnly | Boolean | 否 | 是否只查询未读，默认false |
| priority | String | 否 | 优先级筛选 |
| keyword | String | 否 | 搜索关键词 |

**响应：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [
      {
        "id": 1,
        "userId": 1,
        "type": "warning",
        "title": "notification.inventoryWarning.title",
        "titleParams": "{\"warehouse\": \"A仓库\"}",
        "content": "notification.inventoryWarning.content",
        "contentParams": "{\"capacity\": 90}",
        "link": "/inventory",
        "linkText": "notification.viewDetails",
        "isRead": 0,
        "priority": "urgent",
        "category": "actionable",
        "data": null,
        "readTime": null,
        "createdTime": "2024-02-09T10:30:00"
      }
    ],
    "total": 100,
    "current": 1,
    "size": 20
  }
}
```

#### 2. 获取未读数量

**请求：**
```http
GET /api/notifications/unread-count
```

**响应：**
```json
{
  "code": 200,
  "message": "success",
  "data": 5
}
```

#### 3. 根据ID获取通知

**请求：**
```http
POST /api/notifications/get-by-id
Content-Type: application/json

{
  "notificationId": 1
}
```

**响应：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "userId": 1,
    "type": "warning",
    "title": "notification.inventoryWarning.title",
    "titleParams": "{\"warehouse\": \"A仓库\"}",
    "content": "notification.inventoryWarning.content",
    "contentParams": "{\"capacity\": 90}",
    "link": "/inventory",
    "linkText": "notification.viewDetails",
    "isRead": 0,
    "priority": "urgent",
    "category": "actionable",
    "data": null,
    "readTime": null,
    "createdTime": "2024-02-09T10:30:00"
  }
}
```

#### 4. 标记为已读

**请求：**
```http
POST /api/notifications/{id}/read
```

**路径参数：**
- id: 通知ID

**响应：**
```json
{
  "code": 200,
  "message": "success"
}
```

#### 5. 全部标记为已读

**请求：**
```http
POST /api/notifications/read-all
```

**响应：**
```json
{
  "code": 200,
  "message": "success"
}
```

#### 6. 删除通知

**请求：**
```http
POST /api/notifications/delete
Content-Type: application/json

{
  "notificationId": 1
}
```

**响应：**
```json
{
  "code": 200,
  "message": "success"
}
```

#### 7. 批量删除通知

**请求：**
```http
POST /api/notifications/batch-delete
Content-Type: application/json

{
  "notificationIds": [1, 2, 3]
}
```

**响应：**
```json
{
  "code": 200,
  "message": "success"
}
```

#### 8. 获取统计信息

**请求：**
```http
GET /api/notifications/statistics
```

**响应：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 100,
    "unread": 5,
    "actionable": 2,
    "read": 95
  }
}
```

#### 9. 删除所有已读通知

**请求：**
```http
POST /api/notifications/delete-all-read
```

**响应：**
```json
{
  "code": 200,
  "message": "success"
}
```

#### 10. 创建通知（系统内部调用）

**请求：**
```http
POST /api/notifications/internal/create
Content-Type: application/json

{
  "userId": 1,
  "type": "warning",
  "title": "notification.inventoryWarning.title",
  "titleParams": "{\"warehouse\": \"A仓库\"}",
  "content": "notification.inventoryWarning.content",
  "contentParams": "{\"capacity\": 90}",
  "link": "/inventory",
  "linkText": "notification.viewDetails",
  "priority": "urgent",
  "category": "actionable",
  "data": "{\"warehouseId\": 1}"
}
```

**响应：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "userId": 1,
    "type": "warning",
    ...
  }
}
```

## WebSocket 接口

### 连接端点

```
ws://host:port/ws/notifications
```

支持SockJS备选：
```
http://host:port/ws/notifications
```

### STOMP 协议

#### 1. 连接

```javascript
const socket = new WebSocket('ws://host:port/ws/notifications');
const stompClient = Stomp.over(socket);

stompClient.connect(
  { Authorization: 'Bearer {token}' },
  () => {
    console.log('Connected');
  },
  (error) => {
    console.error('Connection error', error);
  }
);
```

#### 2. 订阅个人通知

```javascript
stompClient.subscribe('/user/queue/notifications', (message) => {
  const notification = JSON.parse(message.body);
  console.log('New notification:', notification);
});
```

#### 3. 订阅未读数量更新

```javascript
stompClient.subscribe('/user/queue/unread-count', (message) => {
  const data = JSON.parse(message.body);
  console.log('Unread count:', data.count);
});
```

### 消息格式

#### 新通知推送

```json
{
  "id": 1,
  "userId": 1,
  "type": "warning",
  "title": "notification.inventoryWarning.title",
  "titleParams": "{\"warehouse\": \"A仓库\"}",
  "content": "notification.inventoryWarning.content",
  "contentParams": "{\"capacity\": 90}",
  "link": "/inventory",
  "linkText": "notification.viewDetails",
  "isRead": 0,
  "priority": "urgent",
  "category": "actionable",
  "data": null,
  "readTime": null,
  "createdTime": "2024-02-09T10:30:00"
}
```

#### 未读数量更新

```json
{
  "count": 5
}
```

## 通知类型

| 类型值 | 说明 | 图标颜色 |
|-------|------|---------|
| system | 系统通知 | 蓝色 (#409eff) |
| task | 任务通知 | 橙色 (#e6a23c) |
| warning | 警告通知 | 橙色 (#e6a23c) |
| error | 错误通知 | 红色 (#f56c6c) |
| success | 成功通知 | 绿色 (#67c23a) |
| info | 信息通知 | 灰色 (#909399) |

## 优先级

| 优先级值 | 说明 | 显示效果 |
|---------|------|---------|
| low | 低 | 默认样式 |
| normal | 普通 | 默认样式 |
| high | 高 | 略微突出 |
| urgent | 紧急 | 红色边框+动画 |

## 分类

| 分类值 | 说明 | 处理建议 |
|-------|------|---------|
| actionable | 可操作 | 需要用户处理，显示在"可操作通知"分组 |
| informational | 信息性 | 仅供查看，显示在"信息性通知"分组 |

## 错误码

| 错误码 | 说明 |
|-------|------|
| 200 | 成功 |
| 400 | 请求参数错误 |
| 401 | 未认证 |
| 403 | 无权限 |
| 404 | 资源不存在 |
| 500 | 服务器内部错误 |

## 使用示例

### Java Service 创建通知

```java
@Autowired
private NotificationService notificationService;

public void sendInventoryWarning(Long userId, String warehouse, Integer capacity) {
    NotificationCreateRequest request = new NotificationCreateRequest();
    request.setUserId(userId);
    request.setType("warning");
    request.setTitle("notification.inventoryWarning.title");
    request.setTitleParams("{\"warehouse\": \"" + warehouse + "\"}");
    request.setContent("notification.inventoryWarning.content");
    request.setContentParams("{\"capacity\": " + capacity + "}");
    request.setLink("/inventory");
    request.setLinkText("notification.viewDetails");
    request.setPriority("urgent");
    request.setCategory("actionable");

    notificationService.createNotification(request);
}
```

### 前端调用API

```typescript
import { getNotifications, markAsRead } from '@/api/notification';

// 获取通知列表
const notifications = await getNotifications({
  pageNum: 1,
  pageSize: 20,
  unreadOnly: false
});

// 标记为已读
await markAsRead('123');
```

## 部署说明

1. 执行数据库迁移脚本创建 `sys_notification` 表
2. 确保WebSocket端点可以被访问
3. 配置CORS允许前端跨域访问
4. 建议使用Redis作为WebSocket会话存储（集群环境）

## 性能优化建议

1. 为高频查询字段添加索引
2. 定期清理已读超过30天的旧通知
3. 使用缓存存储未读数量
4. 考虑使用消息队列异步处理通知创建
5. 集群环境使用Redis存储WebSocket会话

## 安全建议

1. 验证用户只能访问自己的通知
2. 系统内部调用接口添加额外验证
3. 限制单次查询数量
4. 对通知内容进行XSS过滤
5. 使用HTTPS保护WebSocket连接
