-- MySQL 8.0.23+，仅用于新建的空数据库。
SET NAMES utf8mb4;

CREATE TABLE `fts_sys_api_log` (
  `id` bigint NOT NULL,
  `api_name` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `api_path` text COLLATE utf8mb4_unicode_ci,
  `request_method` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `request_ip` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `request_browser` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `request_os` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `request_param` longtext COLLATE utf8mb4_unicode_ci,
  `response_result` longtext COLLATE utf8mb4_unicode_ci,
  `status` tinyint DEFAULT NULL COMMENT '0 失败，1 成功',
  `http_code` int DEFAULT NULL,
  `cost_time` bigint DEFAULT NULL COMMENT '耗时（毫秒）',
  `user_id` bigint DEFAULT NULL,
  `username` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `request_time` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `create_by` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `update_by` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_deleted_request_time` (`deleted`,`request_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `fts_sys_button` (
  `id` bigint NOT NULL COMMENT '按钮ID',
  `menu_id` bigint NOT NULL COMMENT '所属菜单ID',
  `parent_button_id` bigint DEFAULT NULL COMMENT '父按钮ID（用于从表按钮）',
  `button_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '按钮编码（如：MenuType_AddButton）',
  `button_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '按钮名称',
  `button_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '按钮类型（main=主表按钮,detail=从表按钮）',
  `detail_table_index` int DEFAULT NULL COMMENT '从表索引（从表按钮使用）',
  `icon` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '图标',
  `sort_number` int DEFAULT '999' COMMENT '排序号',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `create_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_menu_id` (`menu_id`),
  KEY `idx_parent_button_id` (`parent_button_id`),
  KEY `idx_button_code` (`button_code`),
  KEY `idx_button_type` (`button_type`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='按钮权限表';

CREATE TABLE `fts_sys_config` (
  `id` bigint NOT NULL COMMENT '配置ID',
  `config_key` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '配置键',
  `config_value` text COLLATE utf8mb4_unicode_ci COMMENT '配置值',
  `config_type` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT 'string' COMMENT '配置类型：string/number/boolean/json/image',
  `config_name` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '配置名称',
  `config_group` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT 'default' COMMENT '配置分组',
  `description` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '配置描述',
  `is_public` tinyint(1) DEFAULT '0' COMMENT '是否公开（0=需要管理员权限，1=所有用户可访问）',
  `sort_number` int DEFAULT '0' COMMENT '排序号',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态（0=禁用，1=启用）',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`),
  KEY `idx_config_group` (`config_group`),
  KEY `idx_status` (`status`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置表';

CREATE TABLE `fts_sys_dashboard_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `config_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '配置名称',
  `config_type` enum('blank','background','dashboard') COLLATE utf8mb4_unicode_ci DEFAULT 'blank' COMMENT '配置类型: blank=空白页面, background=背景图片, dashboard=大屏模式',
  `background_image` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '背景图片URL',
  `layout_config` json DEFAULT NULL COMMENT '布局配置',
  `chart_config` json DEFAULT NULL COMMENT '图表配置',
  `theme_config` json DEFAULT NULL COMMENT '主题配置',
  `is_default` tinyint(1) DEFAULT '0' COMMENT '是否为默认配置: 0=否, 1=是',
  `is_active` tinyint(1) DEFAULT '1' COMMENT '是否启用: 0=禁用, 1=启用',
  `create_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `default_slot` tinyint GENERATED ALWAYS AS ((case when ((`is_default` = 1) and (`deleted` = 0)) then 1 else NULL end)) VIRTUAL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_default` (`default_slot`),
  KEY `idx_config_type` (`config_type`),
  KEY `idx_is_active` (`is_active`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='首页配置表（系统级）';

CREATE TABLE `fts_sys_data_source` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '数据源名称',
  `type` enum('api','websocket','static','sql') COLLATE utf8mb4_unicode_ci NOT NULL,
  `url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'API地址或WebSocket地址',
  `method` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'HTTP方法: GET, POST, PUT, DELETE',
  `headers` json DEFAULT NULL COMMENT '请求头',
  `params` json DEFAULT NULL COMMENT '请求参数',
  `refresh_interval` int DEFAULT NULL COMMENT '刷新间隔（秒）',
  `static_data` json DEFAULT NULL COMMENT '静态数据',
  `is_active` tinyint(1) DEFAULT '1' COMMENT '是否启用: 0=禁用, 1=启用',
  `create_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `source_code` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `access_menu_id` bigint DEFAULT NULL,
  `sql_text` text COLLATE utf8mb4_unicode_ci,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_bi_source_code` (`source_code`),
  KEY `idx_type` (`type`),
  KEY `idx_is_active` (`is_active`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据源配置表（通用）';

CREATE TABLE `fts_sys_dict_item` (
  `id` bigint NOT NULL COMMENT '字典项ID',
  `dict_type_id` bigint NOT NULL COMMENT '字典类型ID',
  `item_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典项编码',
  `item_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典项名称',
  `item_value` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典项值',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '描述',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `sort_number` int DEFAULT '0' COMMENT '排序号',
  `create_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  PRIMARY KEY (`id`),
  KEY `idx_dict_type_id` (`dict_type_id`),
  KEY `idx_item_code` (`item_code`),
  KEY `idx_status` (`status`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据字典项表';

CREATE TABLE `fts_sys_dict_type` (
  `id` bigint NOT NULL COMMENT '字典类型ID',
  `dict_code` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典类型编码',
  `dict_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典类型名称',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '描述',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `sort_number` int DEFAULT '0' COMMENT '排序号',
  `create_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dict_code` (`dict_code`),
  KEY `idx_status` (`status`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据字典类型表';

CREATE TABLE `fts_sys_export_task` (
  `id` bigint NOT NULL COMMENT '任务ID',
  `task_name` varchar(200) NOT NULL COMMENT '任务名称',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  `export_mode` varchar(20) NOT NULL COMMENT '导出模式: current/selected/all',
  `include_detail` tinyint DEFAULT '1' COMMENT '是否包含从表',
  `total_count` int DEFAULT '0' COMMENT '总记录数',
  `exported_count` int DEFAULT '0' COMMENT '已导出记录数',
  `status` varchar(20) NOT NULL COMMENT '任务状态: pending/processing/completed/failed',
  `file_path` varchar(500) DEFAULT NULL COMMENT '导出文件路径',
  `error_message` text COMMENT '错误信息',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `created_by` varchar(50) DEFAULT NULL COMMENT '创建人',
  `created_time` datetime NOT NULL COMMENT '创建时间',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `downloaded` tinyint DEFAULT '0' COMMENT '是否已下载: 0-未下载, 1-已下载',
  `owner_id` bigint DEFAULT NULL,
  `request_json` mediumtext,
  `menu_revision` char(64) DEFAULT NULL,
  `heartbeat` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_user_status` (`created_by`,`status`),
  KEY `idx_created_time` (`created_time` DESC),
  KEY `idx_export_owner_time` (`owner_id`,`deleted`,`created_time` DESC,`id` DESC),
  KEY `idx_export_status_heartbeat` (`status`,`heartbeat`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='导出任务表';

CREATE TABLE `fts_sys_language` (
  `id` bigint NOT NULL COMMENT '语言ID',
  `code` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '语言代码，如: zh-CN, en-US, th-TH',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '语言名称，如: 简体中文, English, 泰语',
  `native_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '本地语言名称',
  `icon` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '国旗图标emoji',
  `is_default` tinyint(1) DEFAULT '0' COMMENT '是否默认语言: 0=否, 1=是',
  `sort_number` int DEFAULT '0' COMMENT '排序号',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  `create_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_sort_number` (`sort_number`),
  KEY `idx_status` (`status`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='语言配置表';

CREATE TABLE `fts_sys_menu` (
  `id` bigint NOT NULL COMMENT '菜单ID',
  `page_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '页面名称',
  `icon` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单图标',
  `type_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '类型编码',
  `menu_position_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单位置编码',
  `sort_number` int DEFAULT '0' COMMENT '排序号',
  `parent_id` bigint DEFAULT '0' COMMENT '父菜单ID',
  `url` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单地址/路由路径',
  `link_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT 'internal' COMMENT '链接类型: internal=内部路由, external=外部链接, iframe=内嵌页面',
  `sql_text` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT 'SQL查询语句',
  `config_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT '菜单配置JSON',
  `i18n_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT '多语言配置JSON',
  `table_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '数据库表名，用于生成按钮SQL语句',
  `page_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT 'simple' COMMENT '页面类型: simple=简单页面, master_detail=主从表页面, directory=菜单目录',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  `create_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `menu_code` varchar(64) CHARACTER SET ascii COLLATE ascii_general_ci DEFAULT NULL COMMENT '菜单编码',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_menu_code` (`menu_code`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_type_code` (`type_code`),
  KEY `idx_status` (`status`),
  KEY `idx_deleted` (`deleted`),
  KEY `idx_sort_number` (`sort_number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜单表-SQL配置菜单';

CREATE TABLE `fts_sys_menu_archive` (
  `id` bigint NOT NULL COMMENT '归档ID',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  `page_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '页面名称',
  `icon` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单图标',
  `type_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '类型编码',
  `menu_position_code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单位置编码',
  `sort_number` int DEFAULT '0' COMMENT '排序号',
  `parent_id` bigint DEFAULT '0' COMMENT '父菜单ID',
  `url` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单地址/路由路径',
  `link_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT 'internal' COMMENT '链接类型',
  `sql_text` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT 'SQL查询语句',
  `config_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT '菜单配置JSON',
  `i18n_json` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci COMMENT '多语言配置JSON',
  `table_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '数据库表名',
  `page_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT 'simple' COMMENT '页面类型',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `change_description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '变更说明',
  `archive_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '归档时间',
  `archive_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '归档人',
  `create_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '原创建人',
  `create_time` datetime DEFAULT NULL COMMENT '原创建时间',
  `update_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '原更新人',
  `update_time` datetime DEFAULT NULL COMMENT '原更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_menu_id` (`menu_id`),
  KEY `idx_archive_time` (`archive_time`),
  KEY `idx_archive_menu_time` (`menu_id`,`archive_time` DESC,`id` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜单配置归档表';

CREATE TABLE `fts_sys_notification` (
  `id` bigint NOT NULL COMMENT '通知ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `type` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '通知类型: system-系统通知, task-任务通知, warning-警告通知, error-错误通知, success-成功通知, info-信息通知',
  `title` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '通知标题',
  `title_params` json DEFAULT NULL COMMENT '标题参数（用于i18n模板替换）',
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '通知内容',
  `content_params` json DEFAULT NULL COMMENT '内容参数（用于i18n模板替换）',
  `link` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '跳转链接/路由',
  `link_text` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '链接文本（i18n key）',
  `link_type` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT 'custom' COMMENT '链接类型: menu-菜单项, custom-自定义链接',
  `link_target` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT 'current' COMMENT '打开方式: current-当前标签页, new-新标签页',
  `is_read` tinyint DEFAULT '0' COMMENT '是否已读: 0-未读, 1-已读',
  `priority` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT 'normal' COMMENT '优先级: low-低, normal-普通, high-高, urgent-紧急',
  `category` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT 'informational' COMMENT '分类: actionable-可操作, informational-信息性',
  `data` json DEFAULT NULL COMMENT '额外数据（JSON格式）',
  `read_time` datetime DEFAULT NULL COMMENT '阅读时间',
  `deleted` tinyint DEFAULT '0' COMMENT '删除标识: 0-正常, 1-已删除',
  `created_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `created_time` datetime NOT NULL COMMENT '创建时间',
  `updated_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `updated_time` datetime DEFAULT NULL COMMENT '更新时间',
  `target_type` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT 'USER' COMMENT '目标类型: USER-单个用户, ROLE-按角色, ALL-全员广播',
  `target_id` bigint DEFAULT NULL COMMENT '目标ID: 当target_type=ROLE时存储角色ID',
  `batch_id` bigint DEFAULT NULL COMMENT '批量ID: 用于追踪同一次群发操作的通知记录',
  `menu_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_user_read` (`user_id`,`is_read`),
  KEY `idx_user_created` (`user_id`,`created_time` DESC),
  KEY `idx_type` (`type`),
  KEY `idx_priority` (`priority`),
  KEY `idx_created_time` (`created_time` DESC),
  KEY `idx_batch_target` (`batch_id`,`user_id`),
  KEY `idx_target` (`target_type`,`target_id`),
  KEY `idx_user_link_type` (`user_id`,`link_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统通知表';

CREATE TABLE `fts_sys_oper_log` (
  `id` bigint NOT NULL COMMENT '日志ID（雪花算法）',
  `module` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '模块名称',
  `business_type` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '业务类型 INSERT/UPDATE/DELETE/QUERY/EXPORT',
  `method` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '方法名称',
  `request_method` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '请求方式 GET/POST/PUT/DELETE',
  `oper_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '请求URL',
  `oper_ip` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '主机地址',
  `oper_location` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '操作地点',
  `oper_param` longtext COLLATE utf8mb4_unicode_ci COMMENT '请求参数(JSON)',
  `json_result` longtext COLLATE utf8mb4_unicode_ci COMMENT '返回参数(JSON)',
  `status` tinyint(1) DEFAULT NULL COMMENT '操作状态 0=失败 1=成功',
  `error_msg` text COLLATE utf8mb4_unicode_ci COMMENT '错误消息',
  `cost_time` bigint DEFAULT NULL COMMENT '消耗时间(毫秒)',
  `oper_time` datetime NOT NULL COMMENT '操作时间',
  `oper_user_id` bigint DEFAULT NULL COMMENT '操作用户ID',
  `oper_username` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '操作用户名',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识 0=未删 1=已删',
  `before_data` longtext COLLATE utf8mb4_unicode_ci COMMENT '修改前',
  `after_data` longtext COLLATE utf8mb4_unicode_ci COMMENT '修改后',
  `operation_name` text COLLATE utf8mb4_unicode_ci COMMENT '操作名称',
  `operation_target` text COLLATE utf8mb4_unicode_ci COMMENT '操作对象',
  `original_module` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL /*!80023 INVISIBLE */ COMMENT '拆分前的模块原文',
  PRIMARY KEY (`id`),
  KEY `idx_oper_time` (`oper_time`),
  KEY `idx_business_type_time` (`business_type`,`oper_time`),
  KEY `idx_user_time` (`oper_user_id`,`oper_time`),
  KEY `idx_username` (`oper_username`),
  KEY `idx_module` (`module`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志表';

CREATE TABLE `fts_sys_resource` (
  `resource_url` varchar(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `resource_key` varchar(32) NOT NULL,
  `content_type` varchar(64) NOT NULL,
  `file_data` mediumblob NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`resource_url`),
  KEY `idx_resource_time` (`resource_key`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `fts_sys_role` (
  `id` bigint NOT NULL COMMENT '角色ID',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色名称',
  `code` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色编码',
  `description` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '角色描述',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  `create_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_status` (`status`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';

CREATE TABLE `fts_sys_role_button` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `button_id` bigint NOT NULL COMMENT '按钮ID',
  `create_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_button` (`role_id`,`button_id`,`deleted`),
  KEY `idx_role_id` (`role_id`),
  KEY `idx_button_id` (`button_id`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色按钮关联表';

CREATE TABLE `fts_sys_role_menu` (
  `id` bigint NOT NULL COMMENT 'ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  `create_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_menu` (`role_id`,`menu_id`),
  KEY `idx_role_id` (`role_id`),
  KEY `idx_menu_id` (`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色菜单关联表';

CREATE TABLE `fts_sys_scheduled_task` (
  `id` bigint NOT NULL COMMENT '任务ID',
  `task_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务名称',
  `task_code` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务编码（唯一标识）',
  `task_group` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT 'DEFAULT' COMMENT '任务分组',
  `cron_expression` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Cron表达式',
  `bean_name` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'Spring Bean名称',
  `method_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '方法名称',
  `method_params` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '方法参数（JSON格式）',
  `description` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '任务描述',
  `status` tinyint DEFAULT '0' COMMENT '状态: 0=停止, 1=运行中, 2=暂停',
  `concurrent` tinyint DEFAULT '0' COMMENT '是否允许并发: 0=否, 1=是',
  `misfire_policy` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT 'EXECUTE' COMMENT '错失执行策略: SKIP=跳过, EXECUTE=立即执行',
  `timeout` int DEFAULT '0' COMMENT '超时时间（秒），0表示不限制',
  `retry_times` int DEFAULT '0' COMMENT '失败重试次数',
  `retry_interval` int DEFAULT '0' COMMENT '重试间隔（秒）',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_task_code` (`task_code`),
  KEY `idx_status` (`status`),
  KEY `idx_task_group` (`task_group`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='定时任务配置表';

CREATE TABLE `fts_sys_scheduled_task_log` (
  `id` bigint NOT NULL COMMENT '日志ID',
  `task_id` bigint NOT NULL COMMENT '任务ID',
  `task_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务名称',
  `task_code` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务编码',
  `execute_time` datetime NOT NULL COMMENT '执行时间',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `duration` bigint DEFAULT NULL COMMENT '执行耗时（毫秒）',
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '执行状态: SUCCESS=成功, FAILED=失败, RUNNING=执行中',
  `result_message` text COLLATE utf8mb4_unicode_ci COMMENT '执行结果信息',
  `exception_info` text COLLATE utf8mb4_unicode_ci COMMENT '异常堆栈信息',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  `create_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_task_id` (`task_id`),
  KEY `idx_task_code` (`task_code`),
  KEY `idx_execute_time` (`execute_time`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='定时任务执行日志表';

CREATE TABLE `fts_sys_user` (
  `id` bigint NOT NULL COMMENT '用户ID',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户名',
  `password` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '密码',
  `nickname` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '昵称',
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '邮箱',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '手机号',
  `avatar` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '头像URL',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  `create_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_status` (`status`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

CREATE TABLE `fts_sys_user_role` (
  `id` bigint NOT NULL COMMENT 'ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  `create_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关联表';

INSERT INTO fts_sys_role (id,name,code,status,deleted) VALUES (1,'超级管理员','ROLE_ADMIN',1,0);

INSERT INTO fts_sys_language (id,code,name,native_name,is_default,sort_number,status,deleted) VALUES (1,'zh-CN','简体中文','简体中文',1,1,1,0),(2,'en-US','英语','English',0,2,1,0),(3,'th-TH','泰语','ไทย',0,3,1,0);

INSERT INTO fts_sys_dict_type (id,dict_code,dict_name,status,deleted) VALUES (1,'user_status','启用状态',1,0);

INSERT INTO fts_sys_dict_item (id,dict_type_id,item_code,item_name,item_value,status,deleted) VALUES (1,1,'enabled','启用','1',1,0),(2,1,'disabled','禁用','0',1,0);

INSERT INTO `fts_sys_config` VALUES
(1, 'system.logo', NULL, 'image', '系统Logo', 'system', '系统左上角显示的Logo图片', 1, 1, 1, 'admin', NOW(), NULL, NULL, 0),
(7, 'system.logo.white_background', '1', 'boolean', 'Logo 自动添加白色背景', 'system', '显示 Logo 时添加白底', 1, 7, 1, 'admin', NOW(), NULL, NULL, 0),
(2, 'system.name', 'Toby 低代码平台', 'string', '系统名称', 'system', '系统显示名称', 1, 2, 1, 'admin', NOW(), NULL, NULL, 0),
(3, 'system.short_name', 'Toby', 'string', '系统简称', 'system', '侧边栏折叠时显示的简称', 1, 3, 1, 'admin', NOW(), NULL, NULL, 0),
(4, 'system.watermark.enabled', '0', 'boolean', '启用水印', 'system', '是否启用系统水印', 1, 4, 1, 'admin', NOW(), NULL, NULL, 0),
(5, 'system.watermark.text', 'Toby 低代码平台', 'string', '水印文字', 'system', '水印显示的文字内容', 1, 5, 1, 'admin', NOW(), NULL, NULL, 0),
(6, 'system.watermark.image', NULL, 'image', '水印图片', 'system', '水印显示的图片（优先使用图片）', 1, 6, 1, 'admin', NOW(), NULL, NULL, 0);

INSERT INTO fts_sys_config
    (id, config_key, config_value, config_type, config_name, config_group, description, is_public, sort_number, status, deleted)
SELECT 8, 'system.login.idle_minutes', '10', 'number', '空闲退出时间', 'system',
       '连续无操作后自动退出登录，单位为分钟，范围 1 到 1440', 1, 9, 1, 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM fts_sys_config WHERE config_key = 'system.login.idle_minutes');


INSERT INTO fts_sys_config (id,config_key,config_value,config_type,config_name,config_group,is_public,sort_number,status,deleted) VALUES (9,'system.favicon',NULL,'image','图标','system',1,9,1,0),(10,'system.browser_title','Toby 低代码平台','string','浏览器标题','system',1,10,1,0);

INSERT INTO fts_sys_config
    (id, config_key, config_value, config_type, config_name, config_group, description, is_public, sort_number, status, deleted)
SELECT 11, 'system.notification.popup_enabled', '0', 'boolean', '右下角弹窗提示', 'system',
       '开启后收到新的未读通知时在页面右下角弹窗提示', 1, 11, 1, 0
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM fts_sys_config WHERE config_key = 'system.notification.popup_enabled');

INSERT INTO fts_sys_menu (id,menu_code,page_name,icon,type_code,menu_position_code,sort_number,url,table_name,sql_text,config_json,status,deleted) VALUES
(1,'menu','菜单管理','Menu','MenuType_Menu','MenuPosition_Sidebar',1,'/system/menu','','','{"columnList": [], "buttonList": []}',1,0);

INSERT INTO fts_sys_button (id,menu_id,button_code,button_name,button_type,sort_number,status,deleted) VALUES (201,2,'btn_add','新增','main',1,1,0);

INSERT INTO fts_sys_button (id,menu_id,button_code,button_name,button_type,sort_number,status,deleted) VALUES (202,2,'btn_edit','编辑','main',2,1,0);

INSERT INTO fts_sys_button (id,menu_id,button_code,button_name,button_type,sort_number,status,deleted) VALUES (204,2,'AssignMenus','配置权限','main',4,1,0);

INSERT INTO fts_sys_menu (id,menu_code,page_name,icon,type_code,menu_position_code,sort_number,url,table_name,sql_text,config_json,status,deleted) VALUES
(2,'role','角色管理','Lock','MenuType_Menu','MenuPosition_Sidebar',2,'','fts_sys_role','SELECT id,name,code,description,status,remark FROM fts_sys_role WHERE deleted = 0','{"columnList": [{"field": "id", "columnName": "ID", "isPrimaryKey": true, "isSearchable": false, "controlTypeCode": "ControlType_String", "isHidden": true}, {"field": "name", "columnName": "角色名", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String", "isHidden": false, "validationRules": {"required": true}}, {"field": "code", "columnName": "角色编号", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String", "isHidden": false, "validationRules": {"required": true}}, {"field": "description", "columnName": "说明", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String", "isHidden": false}, {"field": "status", "columnName": "状态", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String", "isHidden": false}, {"field": "remark", "columnName": "备注", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String", "isHidden": false}], "buttonList": [{"buttonCode": "btn_add", "buttonName": "新增", "icon": "Plus", "typeCode": "ButtonType_AddButton", "menuPositionCode": "MenuPosition_ButtonBar", "sortNumber": 1, "sqlText": "INSERT INTO fts_sys_role (id,name,code,description,remark) VALUES (#{id},#{name},#{code},#{description},#{remark})", "apiUrl": "", "apiMethod": "", "apiParams": "", "id": 201, "buttonConfigType": "sql"}, {"icon": "Edit", "typeCode": "ButtonType_EditButton", "buttonCode": "btn_edit", "buttonName": "编辑", "sortNumber": 2, "menuPositionCode": "MenuPosition_Row", "id": 202, "buttonConfigType": "sql", "sqlText": "UPDATE fts_sys_role SET name=#{name},code=#{code},description=#{description},remark=#{remark},status=#{status} WHERE id=#{id}"}, {"icon": "Lock", "typeCode": "ButtonType_CustomDialog", "buttonCode": "AssignMenus", "buttonName": "配置权限", "sortNumber": 5, "menuPositionCode": "MenuPosition_Row", "pageType": "component", "pageValue": "RoleMenuDialog", "id": 204}]}',1,0);

INSERT INTO fts_sys_button (id,menu_id,button_code,button_name,button_type,sort_number,status,deleted) VALUES (301,3,'btn_add','新增','main',1,1,0);

INSERT INTO fts_sys_button (id,menu_id,button_code,button_name,button_type,sort_number,status,deleted) VALUES (302,3,'btn_edit','编辑','main',2,1,0);

INSERT INTO fts_sys_button (id,menu_id,button_code,button_name,button_type,sort_number,status,deleted) VALUES (304,3,'AssignRoles','分配角色','main',4,1,0);

INSERT INTO fts_sys_menu (id,menu_code,page_name,icon,type_code,menu_position_code,sort_number,url,table_name,sql_text,config_json,status,deleted) VALUES
(3,'user','用户管理','User','MenuType_Menu','MenuPosition_Sidebar',3,'','fts_sys_user','SELECT id,username,nickname,email,phone,status,remark FROM fts_sys_user WHERE deleted = 0','{"columnList": [{"field": "id", "columnName": "ID", "isPrimaryKey": true, "isSearchable": false, "controlTypeCode": "ControlType_String", "isHidden": true}, {"field": "username", "columnName": "用户名", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String", "isHidden": false, "validationRules": {"required": true}}, {"field": "password", "columnName": "密码", "controlTypeCode": "ControlType_Password", "isHidden": true, "validationRules": {"required": true}}, {"field": "nickname", "columnName": "姓名", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String", "isHidden": false, "validationRules": {"required": true}}, {"field": "email", "columnName": "邮箱", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String", "isHidden": false}, {"field": "phone", "columnName": "手机号", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String", "isHidden": false}, {"field": "status", "columnName": "状态", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String", "isHidden": false}, {"field": "remark", "columnName": "备注", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String", "isHidden": false}], "buttonList": [{"buttonCode": "btn_add", "buttonName": "新增", "icon": "Plus", "typeCode": "ButtonType_AddButton", "menuPositionCode": "MenuPosition_ButtonBar", "sortNumber": 1, "sqlText": "INSERT INTO fts_sys_user (id,username,nickname,email,phone,remark,password) VALUES (#{id},#{username},#{nickname},#{email},#{phone},#{remark},#{password})", "apiUrl": "", "apiMethod": "", "apiParams": "", "id": 301, "buttonConfigType": "sql"}, {"buttonCode": "btn_edit", "buttonName": "编辑", "icon": "Edit", "typeCode": "ButtonType_EditButton", "menuPositionCode": "MenuPosition_Row", "sortNumber": 2, "id": 302, "buttonConfigType": "sql", "sqlText": "UPDATE fts_sys_user SET username=#{username},nickname=#{nickname},email=#{email},phone=#{phone},remark=#{remark},status=#{status} WHERE id=#{id}"}, {"icon": "User", "typeCode": "ButtonType_CustomDialog", "buttonCode": "AssignRoles", "buttonName": "分配角色", "sortNumber": 5, "menuPositionCode": "MenuPosition_Row", "pageType": "component", "pageValue": "UserRoleDialog", "id": 304}]}',1,0);

INSERT INTO fts_sys_menu (id,menu_code,page_name,icon,type_code,menu_position_code,sort_number,url,table_name,sql_text,config_json,status,deleted) VALUES
(4,'dict','数据字典','Collection','MenuType_Menu','MenuPosition_Sidebar',4,'/system/dict','','','{"columnList": [], "buttonList": []}',1,0);

INSERT INTO fts_sys_menu (id,menu_code,page_name,icon,type_code,menu_position_code,sort_number,url,table_name,sql_text,config_json,status,deleted) VALUES
(5,'config','系统配置','Setting','MenuType_Menu','MenuPosition_Sidebar',5,'/system/config','','','{"columnList": [], "buttonList": []}',1,0);

INSERT INTO fts_sys_menu (id,menu_code,page_name,icon,type_code,menu_position_code,sort_number,url,table_name,sql_text,config_json,status,deleted) VALUES
(6,'homepage-config','首页与 BI','DataBoard','MenuType_Menu','MenuPosition_Sidebar',6,'/system/homepage-config','','','{"columnList": [], "buttonList": []}',1,0);

INSERT INTO fts_sys_menu (id,menu_code,page_name,icon,type_code,menu_position_code,sort_number,url,table_name,sql_text,config_json,status,deleted) VALUES
(7,'notifications','通知管理','Bell','MenuType_Menu','MenuPosition_Sidebar',7,'/notifications/manage','','','{"columnList": [], "buttonList": []}',1,0);

INSERT INTO fts_sys_menu (id,menu_code,page_name,icon,type_code,menu_position_code,sort_number,url,table_name,sql_text,config_json,status,deleted) VALUES
(8,'oper-log','操作日志','Document','MenuType_Menu','MenuPosition_Sidebar',8,'','fts_sys_oper_log','SELECT id,module,operation_name,operation_target,oper_username,oper_time,status FROM fts_sys_oper_log WHERE deleted = 0 AND (COALESCE(#{log_keyword}, '''') = '''' OR LOCATE(#{log_keyword}, CONCAT_WS(CHAR(10), module, operation_name, operation_target, before_data, after_data, business_type, oper_param, json_result, error_msg, oper_ip, oper_username, method, oper_url)) > 0)','{"columnList": [{"field": "id", "columnName": "id", "isPrimaryKey": true, "isSearchable": false, "controlTypeCode": "ControlType_String"}, {"field": "log_keyword", "columnName": "关键词", "isHidden": true, "isReadonly": true, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "module", "columnName": "module", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "operation_name", "columnName": "operation_name", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "operation_target", "columnName": "operation_target", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "oper_username", "columnName": "oper_username", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "oper_time", "columnName": "oper_time", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "status", "columnName": "status", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}], "buttonList": []}',1,0);

INSERT INTO fts_sys_menu (id,menu_code,page_name,icon,type_code,menu_position_code,sort_number,url,table_name,sql_text,config_json,status,deleted) VALUES
(9,'api-log','接口日志','Document','MenuType_Menu','MenuPosition_Sidebar',9,'','fts_sys_api_log','SELECT id,request_method,api_path,status,cost_time,create_time FROM fts_sys_api_log WHERE deleted = 0','{"columnList": [{"field": "id", "columnName": "id", "isPrimaryKey": true, "isSearchable": false, "controlTypeCode": "ControlType_String"}, {"field": "request_method", "columnName": "request_method", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "api_path", "columnName": "接口路径", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "status", "columnName": "status", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "cost_time", "columnName": "cost_time", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "create_time", "columnName": "create_time", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}], "buttonList": []}',1,0);

INSERT INTO fts_sys_menu (id,menu_code,page_name,icon,type_code,menu_position_code,sort_number,url,table_name,sql_text,config_json,status,deleted) VALUES
(10,'scheduled-task','定时任务','Timer','MenuType_Menu','MenuPosition_Sidebar',10,'','fts_sys_scheduled_task','SELECT id,task_name,task_code,cron_expression,status FROM fts_sys_scheduled_task WHERE deleted = 0','{"columnList": [{"field": "id", "columnName": "id", "isPrimaryKey": true, "isSearchable": false, "controlTypeCode": "ControlType_String"}, {"field": "task_name", "columnName": "task_name", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "task_code", "columnName": "task_code", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "cron_expression", "columnName": "cron_expression", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "status", "columnName": "status", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}], "buttonList": []}',1,0);

INSERT INTO fts_sys_menu (id,menu_code,page_name,icon,type_code,menu_position_code,sort_number,url,table_name,sql_text,config_json,status,deleted) VALUES
(11,'language','语言','ChatLineRound','MenuType_Menu','MenuPosition_Sidebar',11,'','fts_sys_language','SELECT id,code,name,native_name,status FROM fts_sys_language WHERE deleted = 0','{"columnList": [{"field": "id", "columnName": "id", "isPrimaryKey": true, "isSearchable": false, "controlTypeCode": "ControlType_String"}, {"field": "code", "columnName": "code", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "name", "columnName": "name", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "native_name", "columnName": "native_name", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}, {"field": "status", "columnName": "status", "isPrimaryKey": false, "isSearchable": true, "controlTypeCode": "ControlType_String"}], "buttonList": []}',1,0);

INSERT INTO fts_sys_role_menu (id,role_id,menu_id,status,deleted) SELECT id,1,id,1,0 FROM fts_sys_menu;

INSERT INTO fts_sys_role_button (id,role_id,button_id,deleted) SELECT id,1,id,0 FROM fts_sys_button;

-- 帮助文档按稳定菜单 ID 独立保存。MySQL 8，可重复执行。
CREATE TABLE IF NOT EXISTS fts_sys_help_doc (
    menu_id BIGINT NOT NULL,
    intro VARCHAR(1000) NOT NULL DEFAULT '',
    steps VARCHAR(8000) NOT NULL DEFAULT '',
    cautions VARCHAR(3000) NOT NULL DEFAULT '',
    `auto` TINYINT(1) NOT NULL DEFAULT 1,
    PRIMARY KEY (menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 中文正文继续由一期表维护，扩展表按语言保存图文、问答及非中文正文。
CREATE TABLE IF NOT EXISTS fts_sys_help_content (
    menu_id BIGINT NOT NULL,
    locale VARCHAR(8) NOT NULL,
    translation TEXT NULL,
    faq MEDIUMTEXT NOT NULL,
    images MEDIUMTEXT NOT NULL,
    PRIMARY KEY (menu_id, locale)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 先执行帮助一期和二期。存量正文第一次修改时才归档为版本 0。
CREATE TABLE IF NOT EXISTS fts_sys_help_version (
    menu_id BIGINT NOT NULL,
    locale VARCHAR(8) NOT NULL,
    version_no INT NOT NULL,
    action_type VARCHAR(16) NOT NULL,
    author VARCHAR(255) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    snapshot_json MEDIUMTEXT NOT NULL,
    PRIMARY KEY (menu_id, locale, version_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO fts_sys_menu (id,menu_code,page_name,icon,type_code,menu_position_code,sort_number,url,config_json,status,deleted)
SELECT 12,'ai-model','AI 模型管理','Cpu','MenuType_Menu','MenuPosition_Sidebar',12,'/system/ai-model','{}',1,0
WHERE NOT EXISTS (SELECT 1 FROM fts_sys_menu WHERE id=12 OR menu_code='ai-model');
INSERT INTO fts_sys_role_menu (id,role_id,menu_id,status,deleted)
SELECT 12,1,12,1,0 WHERE EXISTS (SELECT 1 FROM fts_sys_menu WHERE id=12 AND menu_code='ai-model')
AND NOT EXISTS (SELECT 1 FROM fts_sys_role_menu WHERE id=12 OR (role_id=1 AND menu_id=12));
