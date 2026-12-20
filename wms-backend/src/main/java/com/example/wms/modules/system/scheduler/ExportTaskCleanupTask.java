package com.example.wms.modules.system.scheduler;

import com.example.wms.exception.BusinessException;
import org.springframework.stereotype.Component;

/**
 * 导出清理任务入口。
 * 兼容已有定时任务配置，统一使用导出服务的过期清理逻辑。
 */
@Component("exportTaskCleanupTask")
@ScheduledTaskBean
public class ExportTaskCleanupTask {

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.example.wms.modules.system.service.ExportTaskService tasks;

    static final String OFFLINE_MESSAGE =
            "异步导出记录模块已下线，请在任务管理台禁用该历史任务或重新实现清理逻辑";

    @ScheduledTaskMethod
    public void cleanupExpiredExportTasks() {
        if (tasks == null) throw new BusinessException(OFFLINE_MESSAGE);
        tasks.cleanup();
    }

    @ScheduledTaskMethod
    public void cleanupOrphanedRecords() {
        if (tasks == null) throw new BusinessException(OFFLINE_MESSAGE);
        tasks.cleanup();
    }
}
