-- 为通知表添加链接类型和打开方式字段
-- 执行此 SQL 前，请先确认字段是否已存在

ALTER TABLE `sys_notification`
ADD COLUMN `link_type` VARCHAR(20) DEFAULT 'custom' COMMENT '链接类型: menu-菜单项, custom-自定义链接' AFTER `link_text`,
ADD COLUMN `link_target` VARCHAR(20) DEFAULT 'current' COMMENT '打开方式: current-当前标签页, new-新标签页' AFTER `link_type`;

-- 添加索引以提高查询性能
ALTER TABLE `sys_notification`
ADD INDEX `idx_user_link_type` (`user_id`, `link_type`);
