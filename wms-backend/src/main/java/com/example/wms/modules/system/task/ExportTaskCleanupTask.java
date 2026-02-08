package com.example.wms.modules.system.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wms.entity.SysExportTask;
import com.example.wms.modules.system.mapper.ExportTaskMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.LocalDateTime;

/**
 * 导出任务清理定时任务
 * 由定时任务管理系统统一调度
 * 原Spring @Scheduled注解已移除，改用sys_scheduled_task表配置
 */
@Slf4j
@Component
public class ExportTaskCleanupTask {

    @Autowired
    private ExportTaskMapper exportTaskMapper;

    /**
     * 清理过期导出任务
     * 通过定时任务管理系统配置调度（默认：每天凌晨2点）
     */
    public void cleanupExpiredExportTasks() {
        log.info("开始清理过期导出任务...");

        try {
            // 计算7天前的时间
            LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);

            // 查询已下载且结束时间超过7天的任务
            LambdaQueryWrapper<SysExportTask> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysExportTask::getDownloaded, 1);
            wrapper.lt(SysExportTask::getEndTime, weekAgo);

            var expiredTasks = exportTaskMapper.selectList(wrapper);

            if (expiredTasks == null || expiredTasks.isEmpty()) {
                log.info("没有需要清理的过期导出任务");
                return;
            }

            int deletedCount = 0;
            int fileDeletedCount = 0;

            for (SysExportTask task : expiredTasks) {
                try {
                    // 删除文件
                    if (task.getFilePath() != null) {
                        File file = new File(task.getFilePath());
                        if (file.exists()) {
                            if (file.delete()) {
                                fileDeletedCount++;
                                log.debug("删除导出文件: {}", task.getFilePath());
                            } else {
                                log.warn("删除导出文件失败: {}", task.getFilePath());
                            }
                        }
                    }

                    // 删除数据库记录
                    exportTaskMapper.deleteById(task.getId());
                    deletedCount++;

                    log.debug("清理导出任务: id={}, name={}", task.getId(), task.getTaskName());
                } catch (Exception e) {
                    log.error("清理导出任务失败: id={}, name={}", task.getId(), task.getTaskName(), e);
                }
            }

            log.info("导出任务清理完成，共清理{}条记录，删除{}个文件", deletedCount, fileDeletedCount);
        } catch (Exception e) {
            log.error("清理过期导出任务时发生错误", e);
        }
    }

    /**
     * 清理孤儿导出任务记录（垃圾数据清理）
     * 用于清理数据库中存在但文件已被手动删除的记录
     * 通过定时任务管理系统配置调度（默认：每小时执行一次）
     */
    public void cleanupOrphanedRecords() {
        log.debug("开始清理孤儿导出任务记录...");

        try {
            // 查询所有已完成的任务
            LambdaQueryWrapper<SysExportTask> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysExportTask::getStatus, "completed");
            wrapper.isNotNull(SysExportTask::getFilePath);

            var tasks = exportTaskMapper.selectList(wrapper);

            if (tasks == null || tasks.isEmpty()) {
                return;
            }

            int deletedCount = 0;

            for (SysExportTask task : tasks) {
                if (task.getFilePath() != null) {
                    File file = new File(task.getFilePath());
                    // 如果文件不存在，删除数据库记录
                    if (!file.exists()) {
                        exportTaskMapper.deleteById(task.getId());
                        deletedCount++;
                        log.debug("清理孤儿记录: id={}, name={}, filePath={}",
                            task.getId(), task.getTaskName(), task.getFilePath());
                    }
                }
            }

            if (deletedCount > 0) {
                log.info("孤儿记录清理完成，共清理{}条记录", deletedCount);
            }
        } catch (Exception e) {
            log.error("清理孤儿导出任务记录时发生错误", e);
        }
    }
}
