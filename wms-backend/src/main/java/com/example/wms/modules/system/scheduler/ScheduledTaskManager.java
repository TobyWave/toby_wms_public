package com.example.wms.modules.system.scheduler;

import com.example.wms.entity.SysScheduledTask;
import com.example.wms.modules.system.service.ScheduledTaskService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

/**
 * 定时任务管理器
 * 负责管理所有定时任务的启动、停止、暂停、恢复
 */
@Slf4j
@Component
public class ScheduledTaskManager {

    @Autowired
    private TaskScheduler taskScheduler;

    @Lazy
    @Autowired
    private ScheduledTaskService scheduledTaskService;

    @Autowired
    private DynamicTaskInvoker taskInvoker;

    /**
     * 存储运行中的任务 Future
     * key: taskId, value: ScheduledFuture
     */
    private final Map<Long, ScheduledFuture<?>> runningTasks = new ConcurrentHashMap<>();

    /**
     * 存储正在执行的任务（用于并发控制）
     * key: taskId, value: 执行线程标识
     */
    private final Map<Long, String> executingTasks = new ConcurrentHashMap<>();

    /**
     * 启动任务
     *
     * @param task 任务配置
     */
    public void startTask(SysScheduledTask task) {
        Long taskId = task.getId();

        // 检查任务是否已在运行
        if (runningTasks.containsKey(taskId)) {
            log.warn("任务已在运行中: {}", task.getTaskName());
            return;
        }

        try {
            // 验证Cron表达式
            new CronTrigger(task.getCronExpression());

            // 创建并调度任务
            ScheduledFuture<?> future = taskScheduler.schedule(
                () -> executeTask(task),
                new CronTrigger(task.getCronExpression())
            );

            runningTasks.put(taskId, future);
            log.info("任务启动成功: {} (下次执行时间: {})",
                task.getTaskName(),
                getNextExecutionTime(task.getCronExpression()));

        } catch (Exception e) {
            log.error("任务启动失败: {}", task.getTaskName(), e);
            throw new RuntimeException("任务启动失败: " + e.getMessage(), e);
        }
    }

    /**
     * 停止任务
     *
     * @param taskId 任务ID
     */
    public void stopTask(Long taskId) {
        ScheduledFuture<?> future = runningTasks.get(taskId);
        if (future != null) {
            future.cancel(false);
            runningTasks.remove(taskId);
            executingTasks.remove(taskId);
            log.info("任务已停止: taskId={}", taskId);
        } else {
            log.warn("任务未在运行中，无需停止: taskId={}", taskId);
        }
    }

    /**
     * 暂停任务
     *
     * @param taskId 任务ID
     */
    public void pauseTask(Long taskId) {
        ScheduledFuture<?> future = runningTasks.get(taskId);
        if (future != null) {
            future.cancel(false);
            runningTasks.remove(taskId);
            log.info("任务已暂停: taskId={}", taskId);
        }
    }

    /**
     * 恢复任务
     *
     * @param task 任务配置
     */
    public void resumeTask(SysScheduledTask task) {
        if (!runningTasks.containsKey(task.getId())) {
            startTask(task);
        } else {
            log.warn("任务已在运行中，无需恢复: {}", task.getTaskName());
        }
    }

    /**
     * 执行任务
     *
     * @param task 任务配置
     */
    public synchronized void executeTask(SysScheduledTask task) {
        Long taskId = task.getId();

        // 并发控制
        if (task.getConcurrent() == 0 && executingTasks.containsKey(taskId)) {
            log.warn("任务正在执行中，跳过本次执行: {}", task.getTaskName());
            return;
        }

        // 创建执行日志
        Long logId = scheduledTaskService.createExecutionLog(task);

        // 标记任务正在执行
        String executionId = "EXEC-" + taskId + "-" + System.currentTimeMillis();
        executingTasks.put(taskId, executionId);

        // 在新线程中执行任务
        new Thread(com.example.wms.logging.RequestTraceFilter.decorate(() -> {
            try {
                scheduledTaskService.executeTask(task, logId);
            } finally {
                executingTasks.remove(taskId);
            }
        }), "ScheduledTask-" + task.getTaskCode()).start();
    }

    /**
     * 获取下次执行时间
     *
     * @param cronExpression Cron表达式
     * @return 下次执行时间
     */
    public LocalDateTime getNextExecutionTime(String cronExpression) {
        try {
            CronTrigger trigger = new CronTrigger(cronExpression);
            // 使用 SimpleTriggerContext 获取下次执行时间
            Date nextExecutionTime = trigger.nextExecutionTime(new org.springframework.scheduling.support.SimpleTriggerContext());
            return Instant.ofEpochMilli(nextExecutionTime.getTime())
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
        } catch (Exception e) {
            log.error("获取下次执行时间失败: {}", cronExpression, e);
            return null;
        }
    }

    /**
     * 检查任务是否正在运行
     *
     * @param taskId 任务ID
     * @return 是否正在运行
     */
    public boolean isTaskRunning(Long taskId) {
        return runningTasks.containsKey(taskId);
    }

    /**
     * 检查任务是否正在执行
     *
     * @param taskId 任务ID
     * @return 是否正在执行
     */
    public boolean isTaskExecuting(Long taskId) {
        return executingTasks.containsKey(taskId);
    }

    /**
     * 获取运行中的任务数量
     *
     * @return 任务数量
     */
    public int getRunningTaskCount() {
        return runningTasks.size();
    }

    /**
     * 应用关闭时清理资源
     */
    @PreDestroy
    public void destroy() {
        log.info("正在停止所有定时任务...");
        for (Map.Entry<Long, ScheduledFuture<?>> entry : runningTasks.entrySet()) {
            entry.getValue().cancel(false);
        }
        runningTasks.clear();
        executingTasks.clear();
        log.info("所有定时任务已停止");
    }
}
