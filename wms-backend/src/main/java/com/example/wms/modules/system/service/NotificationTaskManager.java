package com.example.wms.modules.system.service;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 通知异步任务管理器
 * 使用内存存储任务状态，支持查询任务进度
 */
@Slf4j
@Component
public class NotificationTaskManager {

    /**
     * 任务状态
     */
    public enum TaskStatus {
        PENDING,    // 等待执行
        RUNNING,    // 执行中
        COMPLETED,  // 已完成
        FAILED      // 失败
    }

    /**
     * 任务信息
     */
    @Data
    public static class TaskInfo {
        private Long batchId;
        private TaskStatus status;
        private Integer totalCount;
        private Integer processedCount;
        private Integer successCount;
        private Integer failedCount;
        private String errorMessage;
        private Long createdTime;
        private Long completedTime;

        public Integer getProgress() {
            if (totalCount == 0) return 0;
            return (processedCount * 100) / totalCount;
        }
    }

    /**
     * 任务存储（内存）
     */
    private final ConcurrentHashMap<Long, TaskInfo> tasks = new ConcurrentHashMap<>();

    /**
     * 创建任务
     */
    public TaskInfo createTask(Long batchId, Integer totalCount) {
        TaskInfo taskInfo = new TaskInfo();
        taskInfo.setBatchId(batchId);
        taskInfo.setStatus(TaskStatus.PENDING);
        taskInfo.setTotalCount(totalCount);
        taskInfo.setProcessedCount(0);
        taskInfo.setSuccessCount(0);
        taskInfo.setFailedCount(0);
        taskInfo.setCreatedTime(System.currentTimeMillis());

        tasks.put(batchId, taskInfo);
        return taskInfo;
    }

    /**
     * 获取任务
     */
    public TaskInfo getTask(Long batchId) {
        return tasks.get(batchId);
    }

    /**
     * 更新任务状态为执行中
     */
    public void markRunning(Long batchId) {
        TaskInfo taskInfo = tasks.get(batchId);
        if (taskInfo != null) {
            taskInfo.setStatus(TaskStatus.RUNNING);
        }
    }

    /**
     * 更新任务进度
     */
    public void updateProgress(Long batchId, int processedCount, int successCount, int failedCount) {
        TaskInfo taskInfo = tasks.get(batchId);
        if (taskInfo != null) {
            taskInfo.setProcessedCount(processedCount);
            taskInfo.setSuccessCount(successCount);
            taskInfo.setFailedCount(failedCount);
        }
    }

    /**
     * 标记任务完成
     */
    public void markCompleted(Long batchId) {
        TaskInfo taskInfo = tasks.get(batchId);
        if (taskInfo != null) {
            taskInfo.setStatus(TaskStatus.COMPLETED);
            taskInfo.setCompletedTime(System.currentTimeMillis());
        }
    }

    /**
     * 标记任务失败
     */
    public void markFailed(Long batchId, String errorMessage) {
        TaskInfo taskInfo = tasks.get(batchId);
        if (taskInfo != null) {
            taskInfo.setStatus(TaskStatus.FAILED);
            taskInfo.setErrorMessage(errorMessage);
            taskInfo.setCompletedTime(System.currentTimeMillis());
        }
    }

    /**
     * 清理已完成的任务（超过指定时间）
     */
    public void cleanupCompletedTasks(long maxAgeMillis) {
        long now = System.currentTimeMillis();
        tasks.entrySet().removeIf(entry -> {
            TaskInfo taskInfo = entry.getValue();
            if (taskInfo.getStatus() == TaskStatus.COMPLETED ||
                taskInfo.getStatus() == TaskStatus.FAILED) {
                Long completedTime = taskInfo.getCompletedTime();
                return completedTime != null && (now - completedTime) > maxAgeMillis;
            }
            return false;
        });
    }
}
