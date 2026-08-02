# TOBY-WMS

> 低代码 / 零代码 WMS（仓储管理）平台 — 业务页面由数据库中的「菜单配置」驱动，前端动态渲染，无硬编码业务 CRUD Controller。

<!-- 本文件为公开仓库 README，详细架构与协作指南见 [AGENTS.md](./AGENTS.md) -->

[![License](https://img.shields.io/badge/license-MIT-blue.svg)](#许可证)
[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.1.12-green.svg)](https://spring.io/projects/spring-boot)
[![Vue](https://img.shields.io/badge/Vue-3.4-brightgreen.svg)](https://vuejs.org/)
[![Vite](https://img.shields.io/badge/Vite-5-646cff.svg)](https://vitejs.dev/)

---

## ⚠️ 安全声明

本仓库为**公开开源版本**，已通过历史清洗移除所有真实凭据。仓库内所有密码、密钥、IP 均为**占位符**，部署前必须替换：

- 数据库密码占位符：`changeme`（部署时由 `DB_PASSWORD` 环境变量注入）
- JWT 密钥占位符：`dev-only-jwt-secret-...`（部署时由 `JWT_SECRET` 环境变量注入，≥32 字节）
- 服务器 IP 占位符：`203.0.113.123`（RFC 5737 文档专用段，部署时换成真实地址）

发现安全漏洞？请勿公开报告，参见 [SECURITY.md](./SECURITY.md)。

---

## ✨ 核心特色

- **配置驱动业务页面**：菜单、列、按钮、表单、SQL 全部存数据库（`sys_menu` 表），改业务不必写 Controller
- **低代码引擎**：后端 `MenuService`（3000+ 行）负责动态查询、SQL 执行、从表关联、树形数据、大数据导出
- **四种页面类型**：简单列表 / 主从表 / 树表关联 / 目录节点
- **四种按钮配置**：SQL / API / 弹窗子页面 / 存储过程
- **BI 大屏**：基于 VChart（非 ECharts）+ `vue-grid-layout` 拖拽布局 + WebSocket 实时刷新
- **多语言**：zh-CN / en-US / th-TH
- **动态定时任务**：数据库配置 cron，启动时自动恢复

## 🏗️ 技术栈

| 层 | 技术 |
|----|------|
| 后端框架 | Spring Boot 3.1.12, Java 21 |
| ORM | MyBatis-Plus 3.5.5（注解为主，动态 SQL 走 JdbcTemplate） |
| 数据库 | MySQL 8 |
| 安全 | Spring Security + JWT（jjwt 0.12.5，24h 过期） |
| 实时 | Spring WebSocket（STOMP，JWT 鉴权） |
| 文档 | Knife4j 4.5.0（OpenAPI 3，`/doc.html`） |
| Excel | Apache POI 5.2.5（含 SXSSF 大数据导出） |
| 前端框架 | Vue 3.4（`<script setup lang="ts">` Composition API） |
| 语言 | TypeScript 5.2（`strict: true`） |
| 构建 | Vite 5 |
| UI | Element Plus 2.7 |
| 状态 | Pinia（setup 风格） |
| 图表 | VChart（`@visactor/vchart`） |

## 📂 项目结构

```
toby_wms_public/
├── wms-backend/        # Spring Boot 3 后端（Maven 单模块）
├── wms-frontend/       # Vue 3 + Vite 前端
├── docs/               # 设计文档（SQL 配置菜单系统设计方案等）
├── AGENTS.md           # AI 代理协作指南（也适合人类开发者读）
├── SECURITY.md         # 安全策略
└── README.md           # 本文件
```

## 🚀 快速开始

### 环境要求

- JDK 21
- Maven 3.6+
- Node.js 18+ / npm
- MySQL 8

### 后端

```bash
cd wms-backend
mvn clean install          # 编译
mvn spring-boot:run        # 启动（端口 8080）
```

数据库初始化：执行 `wms-backend/src/main/resources/db/toby_wms_init.sql`

> **配置覆盖**：dev profile 给了零配置启动的默认值（DB 密码 `changeme`、JWT secret 占位符）。
> 生产部署必须用环境变量注入真实凭据，详见 `wms-backend/config/application-prod.yml`。

### 前端

```bash
cd wms-frontend
npm install
npm run dev      # 开发，端口 9001，自动代理 /api → localhost:8080
npm run build    # 类型检查 + 构建
```

## 📖 文档

- [AGENTS.md](./AGENTS.md) — 项目架构地图、编码约定、协作指南（**强烈推荐先读**）
- [docs/SQL配置菜单系统设计方案.md](./docs/) — 低代码引擎设计原理
- [SECURITY.md](./SECURITY.md) — 安全策略与漏洞报告

## 🔧 核心概念

### 配置驱动模型

`sys_menu` 表存菜单配置，关键字段：

| 字段 | 含义 |
|------|------|
| `sql_text` | 列表查询 SQL |
| `config_json` | 列 / 按钮 / 从表 / 树配置 JSON |
| `i18n_json` | 多语言文案 |
| `table_name` | 主表名 |
| `page_type` | 页面类型：`simple` / `master_detail` / `tree_table` / `directory` |

### 动态查询入口

`POST /api/sys/menu/query` 接收 `DynamicQueryRequest`，由 `MenuService.queryDynamicData`（约 720 行核心方法）执行：参数注入 → SQL 白名单校验（`SqlParserUtil`）→ 分页 → 排序 → i18n 翻译。

## 📝 开发约定摘要

- **统一响应**：`Result<T> = { code, message, data }`，成功 `code=200`
- **DTO 后缀**：请求 `*Request`，响应 `*Response`，配置对象 `*DO`
- **审计字段自动填充**：`create_time/create_by/update_time/update_by` 由 MyBatis-Plus `MetaObjectHandler` 自动填
- **逻辑删除**：字段 `deleted`（0/1），`@TableLogic`
- **主键**：雪花算法 `assign_id`
- **超级管理员**：硬编码 `username == "admin"` 跳过权限校验
- **控件类型前缀**：`ControlType_Date` / `ControlType_Select` / `ControlType_TextBox` 等（不要用裸名）

详见 [AGENTS.md](./AGENTS.md) §3.4 / §4.5。

## 📌 与内部版的差异

本公开仓库是内部私有仓库 `toby_wms` 的**清洗版**：

- ✅ 移除了所有真实凭据（生产 IP、数据库密码、Knife4j 口令）
- ✅ 历史已通过 `git filter-repo` 重写，敏感字符串在所有 commit 中均为 0 命中
- ⚠️ Commit hash 与内部版不同（历史重写的必然结果）
- ✅ 业务功能、代码逻辑、文档完全一致

## 许可证

MIT License（详见 LICENSE 文件，如未单独包含则以本节为准）。

Copyright (c) 2026 TobyWave
