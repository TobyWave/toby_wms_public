-- 首页配置表
CREATE TABLE IF NOT EXISTS sys_dashboard_config (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  config_name VARCHAR(100) NOT NULL COMMENT '配置名称',
  config_type ENUM('blank', 'background', 'dashboard') DEFAULT 'blank' COMMENT '配置类型: blank=空白页面, background=背景图片, dashboard=大屏模式',
  background_image VARCHAR(500) COMMENT '背景图片URL',
  layout_config JSON COMMENT '布局配置',
  chart_config JSON COMMENT '图表配置',
  theme_config JSON COMMENT '主题配置',
  is_default TINYINT(1) DEFAULT 0 COMMENT '是否为默认配置: 0=否, 1=是',
  is_active TINYINT(1) DEFAULT 1 COMMENT '是否启用: 0=禁用, 1=启用',
  create_by VARCHAR(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  remark VARCHAR(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  UNIQUE KEY uk_default (is_default, deleted) COMMENT '只能有一个默认配置(未删除状态下)',
  KEY idx_config_type (config_type),
  KEY idx_is_active (is_active),
  KEY idx_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='首页配置表（系统级）';

-- 数据源配置表（通用，可用于大屏、报表、统计等场景）
CREATE TABLE IF NOT EXISTS sys_data_source (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  name VARCHAR(100) NOT NULL COMMENT '数据源名称',
  type ENUM('api', 'websocket', 'static') NOT NULL COMMENT '数据源类型: api=API接口, websocket=WebSocket, static=静态数据',
  url VARCHAR(500) COMMENT 'API地址或WebSocket地址',
  method VARCHAR(10) COMMENT 'HTTP方法: GET, POST, PUT, DELETE',
  headers JSON COMMENT '请求头',
  params JSON COMMENT '请求参数',
  refresh_interval INT COMMENT '刷新间隔（秒）',
  static_data JSON COMMENT '静态数据',
  is_active TINYINT(1) DEFAULT 1 COMMENT '是否启用: 0=禁用, 1=启用',
  create_by VARCHAR(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by VARCHAR(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted TINYINT(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  remark VARCHAR(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  KEY idx_type (type),
  KEY idx_is_active (is_active),
  KEY idx_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据源配置表（通用）';

-- 插入默认配置
INSERT INTO sys_dashboard_config (config_name, config_type, is_default, is_active, create_by, update_by)
VALUES ('默认首页', 'blank', 1, 1, 'admin', 'admin')
ON DUPLICATE KEY UPDATE config_name = config_name;
