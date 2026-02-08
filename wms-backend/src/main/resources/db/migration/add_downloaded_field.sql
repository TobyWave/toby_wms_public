-- 添加下载标记字段
ALTER TABLE `sys_export_task` ADD COLUMN `downloaded` TINYINT DEFAULT 0 COMMENT '是否已下载: 0-未下载, 1-已下载' AFTER `end_time`;
