# 通知系统后端 API 需求文档

## 概述

本文档描述了通知系统所需的后端 API 接口规范。

## 基础信息

- **Base Path**: `/api`
- **认证方式**: Bearer Token (JWT)
- **响应格式**: JSON

## API 接口

### 1. 获取通知列表

**请求**
```
GET /api/notifications
```

**Query 参数**
| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| page | number | 否 | 页码，默认 1 |
| pageSize | number | 否 | 每页数量，默认 20 |
| unreadOnly | boolean | 否 | 是否只获取未读，默认 false |
| type | string | 否 | 按类型筛选 (system/task/warning/error/success/info) |

**响应**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "list": [
      {
        "id": "1",
        "type": "warning",
        "title": "库存预警",
        "titleParams": { "warehouse": "A仓库" },
        "content": "A仓库容量已达90%",
        "contentParams": { "capacity": 90 },
        "link": "/inventory",
        "linkText": "查看详情",
        "isRead": false,
        "priority": "urgent",
        "createdAt": "2024-01-01T12:00:00Z",
        "category": "actionable"
      }
    ],
    "total": 100,
    "unreadCount": 5
  }
}
```

### 2. 获取未读数量

**请求**
```
GET /api/notifications/unread-count
```

**响应**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "count": 5
  }
}
```

### 3. 标记为已读

**请求**
```
PUT /api/notifications/{id}/read
```

**路径参数**
| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| id | string | 是 | 通知ID |

**响应**
```json
{
  "code": 200,
  "message": "标记成功"
}
```

### 4. 全部标记为已读

**请求**
```
PUT /api/notifications/read-all
```

**响应**
```json
{
  "code": 200,
  "message": "全部标记成功"
}
```

### 5. 删除通知

**请求**
```
DELETE /api/notifications/{id}
```

**路径参数**
| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| id | string | 是 | 通知ID |

**响应**
```json
{
  "code": 200,
  "message": "删除成功"
}
```

### 6. 批量删除

**请求**
```
DELETE /api/notifications/batch
```

**请求体**
```json
{
  "ids": ["1", "2", "3"]
}
```

**响应**
```json
{
  "code": 200,
  "message": "批量删除成功",
  "data": {
    "deletedCount": 3
  }
}
```

## WebSocket 接口

### 连接端点

```
WS /ws/notifications?token={jwt_token}
```

### 消息格式

#### 服务端推送新通知
```json
{
  "type": "notification",
  "data": {
    "id": "1",
    "type": "warning",
    "title": "库存预警",
    "content": "A仓库容量已达90%",
    "isRead": false,
    "priority": "urgent",
    "createdAt": "2024-01-01T12:00:00Z",
    "category": "actionable"
  }
}
```

#### 服务端推送未读数量更新
```json
{
  "type": "unread_count",
  "data": {
    "count": 5
  }
}
```

## 数据模型

### Notification 对象

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| id | string | 是 | 通知ID |
| type | enum | 是 | 通知类型：system/task/warning/error/success/info |
| title | string | 是 | 标题 |
| titleParams | object | 否 | 标题参数（用于i18n） |
| content | string | 是 | 内容 |
| contentParams | object | 否 | 内容参数（用于i18n） |
| link | string | 否 | 跳转链接 |
| linkText | string | 否 | 链接文本 |
| isRead | boolean | 是 | 是否已读 |
| priority | enum | 是 | 优先级：low/normal/high/urgent |
| createdAt | string | 是 | 创建时间 (ISO 8601) |
| data | object | 否 | 额外数据 |
| category | string | 否 | 分类：actionable/informational |

## 通知类型说明

| type | 说明 | 优先级建议 | 图标 |
|------|------|-----------|------|
| system | 系统通知 | normal | 信息图标 |
| task | 任务通知 | high | 警告图标 |
| warning | 警告通知 | urgent | 警告图标 |
| error | 错误通知 | urgent | 错误图标 |
| success | 成功通知 | low | 成功图标 |
| info | 信息通知 | low | 信息图标 |

## 优先级说明

| priority | 说明 | 行为 |
|----------|------|------|
| low | 低优先级 | 仅展示，无特殊提示 |
| normal | 普通优先级 | 默认行为 |
| high | 高优先级 | 红色边框提示 |
| urgent | 紧急 | 红色边框+动画提醒 |

## 数据库表设计建议

```sql
CREATE TABLE notifications (
  id VARCHAR(36) PRIMARY KEY,
  user_id VARCHAR(36) NOT NULL,
  type ENUM('system', 'task', 'warning', 'error', 'success', 'info') NOT NULL,
  title VARCHAR(255) NOT NULL,
  title_params JSON,
  content TEXT NOT NULL,
  content_params JSON,
  link VARCHAR(500),
  link_text VARCHAR(100),
  is_read BOOLEAN DEFAULT FALSE,
  priority ENUM('low', 'normal', 'high', 'urgent') DEFAULT 'normal',
  category ENUM('actionable', 'informational'),
  data JSON,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_user_read (user_id, is_read),
  INDEX idx_user_created (user_id, created_at DESC),
  INDEX idx_user_priority (user_id, priority)
);
```

## 注意事项

1. 所有接口都需要 JWT 论证
2. WebSocket 连接需要在 URL 中携带 token
3. 通知内容支持 i18n，titleParams 和 contentParams 用于动态替换
4. 建议对已读超过30天的通知进行自动清理
5. WebSocket 断线时客户端会自动重连
