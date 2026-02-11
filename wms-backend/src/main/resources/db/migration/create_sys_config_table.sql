-- 系统配置表
CREATE TABLE IF NOT EXISTS `sys_config` (
  `id` BIGINT NOT NULL COMMENT '配置ID',
  `config_key` VARCHAR(100) NOT NULL COMMENT '配置键',
  `config_value` TEXT COMMENT '配置值',
  `config_type` VARCHAR(50) DEFAULT 'string' COMMENT '配置类型：string/number/boolean/json/image',
  `config_name` VARCHAR(200) NOT NULL COMMENT '配置名称',
  `config_group` VARCHAR(100) DEFAULT 'default' COMMENT '配置分组',
  `description` VARCHAR(500) COMMENT '配置描述',
  `is_public` TINYINT(1) DEFAULT '0' COMMENT '是否公开（0=需要管理员权限，1=所有用户可访问）',
  `sort_number` INT DEFAULT '0' COMMENT '排序号',
  `status` TINYINT(1) DEFAULT '1' COMMENT '状态（0=禁用，1=启用）',
  `create_by` VARCHAR(50) COMMENT '创建人',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` VARCHAR(50) COMMENT '更新人',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT(1) DEFAULT '0' COMMENT '删除标识',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`),
  INDEX `idx_config_group` (`config_group`),
  INDEX `idx_status` (`status`),
  INDEX `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统配置表';

-- 插入初始配置数据
INSERT INTO `sys_config` VALUES
(1, 'system.logo', NULL, 'image', '系统Logo', 'system', '系统左上角显示的Logo图片', 1, 1, 1, 'admin', NOW(), NULL, NULL, 0),
(2, 'system.name', 'WMS管理系统', 'string', '系统名称', 'system', '系统显示名称', 1, 2, 1, 'admin', NOW(), NULL, NULL, 0),
(3, 'system.short_name', 'WMS', 'string', '系统简称', 'system', '侧边栏折叠时显示的简称', 1, 3, 1, 'admin', NOW(), NULL, NULL, 0),
(4, 'system.watermark.enabled', '0', 'boolean', '启用水印', 'system', '是否启用系统水印', 1, 4, 1, 'admin', NOW(), NULL, NULL, 0),
(5, 'system.watermark.text', 'WMS管理系统', 'string', '水印文字', 'system', '水印显示的文字内容', 1, 5, 1, 'admin', NOW(), NULL, NULL, 0),
(6, 'system.watermark.image', NULL, 'image', '水印图片', 'system', '水印显示的图片（优先使用图片）', 1, 6, 1, 'admin', NOW(), NULL, NULL, 0);
