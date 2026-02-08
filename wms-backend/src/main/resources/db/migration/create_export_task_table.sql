-- 导出任务表
CREATE TABLE `sys_export_task` (
    `id` BIGINT NOT NULL COMMENT '任务ID',
    `task_name` VARCHAR(200) NOT NULL COMMENT '任务名称',
    `menu_id` BIGINT NOT NULL COMMENT '菜单ID',
    `export_mode` VARCHAR(20) NOT NULL COMMENT '导出模式: current/selected/all',
    `include_detail` TINYINT DEFAULT 1 COMMENT '是否包含从表',
    `total_count` INT DEFAULT 0 COMMENT '总记录数',
    `exported_count` INT DEFAULT 0 COMMENT '已导出记录数',
    `status` VARCHAR(20) NOT NULL COMMENT '任务状态: pending/processing/completed/failed',
    `file_path` VARCHAR(500) COMMENT '导出文件路径',
    `error_message` TEXT COMMENT '错误信息',
    `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
    `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
    `created_by` VARCHAR(50) COMMENT '创建人',
    `created_time` DATETIME NOT NULL COMMENT '创建时间',
    `start_time` DATETIME COMMENT '开始时间',
    `end_time` DATETIME COMMENT '结束时间',
    PRIMARY KEY (`id`),
    INDEX `idx_user_status` (`created_by`, `status`),
    INDEX `idx_created_time` (`created_time` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='导出任务表';
