-- ========================================
-- 迁移导出任务清理定时任务到定时任务管理系统
-- ========================================
-- 说明：执行此SQL后，原有的@Scheduled注解已从ExportTaskCleanupTask.java中移除
--      任务将由定时任务管理系统统一调度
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
    `create_time`,
    `update_time`,
    `deleted`
) VALUES (
    2018000000000000001,
    '清理过期导出任务',
    'CLEANUP_EXPIRED_EXPORT_TASKS',
    'CLEANUP',
    '0 0 2 * * ?',
    'exportTaskCleanupTask',
    'cleanupExpiredExportTasks',
    NULL,
    '每天凌晨2点清理已下载超过7天的导出任务及其文件',
    1,
    0,
    'EXECUTE',
    300,
    2,
    60,
    'system',
    NOW(),
    NOW(),
    0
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
    `create_time`,
    `update_time`,
    `deleted`
) VALUES (
    2018000000000000002,
    '清理孤儿导出任务记录',
    'CLEANUP_ORPHANED_EXPORT_RECORDS',
    'CLEANUP',
    '0 0 * * * ?',
    'exportTaskCleanupTask',
    'cleanupOrphanedRecords',
    NULL,
    '每小时清理一次数据库中存在但文件已被手动删除的记录',
    1,
    0,
    'SKIP',
    180,
    1,
    30,
    'system',
    NOW(),
    NOW(),
    0
);

-- ========================================
-- 验证 SQL
-- ========================================
-- 执行完成后，可以运行以下 SQL 验证：
-- SELECT * FROM sys_scheduled_task WHERE task_group = 'CLEANUP';

-- ========================================
-- 任务配置说明
-- ========================================
-- 任务1: 清理过期导出任务
--   - Cron: 0 0 2 * * ? (每天凌晨2点)
--   - 超时: 5分钟
--   - 重试: 2次，间隔60秒
--   - 状态: 运行中
--
-- 任务2: 清理孤儿导出任务记录
--   - Cron: 0 0 * * * ? (每小时整点)
--   - 超时: 3分钟
--   - 重试: 1次，间隔30秒
--   - 状态: 运行中
-- ========================================
