-- ========================================
-- 迁移导出任务清理定时任务到定时任务管理系统
-- ========================================

-- 1. 清理过期导出任务（每天凌晨2点执行）
INSERT INTO `sys_scheduled_task` (
    `id`,
    `task_name`,
    `task_code`,
    `task_group`,
    `cron_expression`,
    `bean_name`,
    `method_name`,
    `method_params`,
    `description`,
    `status`,
    `concurrent`,
    `misfire_policy`,
    `timeout`,
    `retry_times`,
    `retry_interval`,
    `create_by`,
    `create_time`
) VALUES (
    -- 使用雪花算法生成的ID，替换下面占位符
    [雪花ID1],
    '清理过期导出任务',
    'CLEANUP_EXPIRED_EXPORT_TASKS',
    'CLEANUP',
    '0 0 2 * * ?',
    'exportTaskCleanupTask',
    'cleanupExpiredExportTasks',
    NULL,
    '每天凌晨2点清理已下载超过7天的导出任务及其文件',
    1,  -- 1=运行中（启动后自动运行）
    0,  -- 不允许并发
    'EXECUTE',  -- 错失立即执行
    300,  -- 超时时间5分钟
    2,  -- 失败重试2次
    60,  -- 重试间隔60秒
    'system',
    NOW()
);

-- 2. 清理孤儿导出任务记录（每小时执行一次）
INSERT INTO `sys_scheduled_task` (
    `id`,
    `task_name`,
    `task_code`,
    `task_group`,
    `cron_expression`,
    `bean_name`,
    `method_name`,
    `method_params`,
    `description`,
    `status`,
    `concurrent`,
    `misfire_policy`,
    `timeout`,
    `retry_times`,
    `retry_interval`,
    `create_by`,
    `create_time`
) VALUES (
    -- 使用雪花算法生成的ID，替换下面占位符
    [雪花ID2],
    '清理孤儿导出任务记录',
    'CLEANUP_ORPHANED_EXPORT_RECORDS',
    'CLEANUP',
    '0 0 * * * ?',
    'exportTaskCleanupTask',
    'cleanupOrphanedRecords',
    NULL,
    '每小时清理一次数据库中存在但文件已被手动删除的记录',
    1,  -- 1=运行中
    0,  -- 不允许并发
    'SKIP',  -- 错失跳过
    180,  -- 超时时间3分钟
    1,  -- 失败重试1次
    30,  -- 重试间隔30秒
    'system',
    NOW()
);

-- ========================================
-- 使用说明
-- ========================================
-- 1. 将 [雪花ID1] 和 [雪花ID2] 替换为实际的雪花ID（使用项目的雪花算法生成）
-- 2. 执行此SQL后，需要在 ExportTaskCleanupTask.java 中移除 @Scheduled 注解
-- 3. 重启应用后，任务会自动恢复运行（因为 status=1）
-- 4. 可以在定时任务管理界面中查看和控制这些任务

-- ========================================
-- Cron 表达式说明
-- ========================================
-- 0 0 2 * * ?   => 每天凌晨2点执行
-- 0 0 * * * ?   => 每小时执行一次（整点）
-- 格式：秒 分 时 日 月 周
