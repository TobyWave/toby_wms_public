package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wms.entity.SysScheduledTask;
import com.example.wms.entity.SysScheduledTaskLog;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.*;
import com.example.wms.modules.system.mapper.ScheduledTaskLogMapper;
import com.example.wms.modules.system.mapper.ScheduledTaskMapper;
import com.example.wms.modules.system.scheduler.DynamicTaskInvoker;
import com.example.wms.modules.system.scheduler.ScheduledTaskManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 定时任务Service
 */
@Slf4j
@Service
public class ScheduledTaskService {

    @Autowired
    private ScheduledTaskMapper scheduledTaskMapper;

    @Autowired
    private ScheduledTaskLogMapper scheduledTaskLogMapper;

    @Autowired
    private ScheduledTaskManager taskManager;

    @Autowired
    private DynamicTaskInvoker taskInvoker;

    // ==================== 任务管理 ====================

    /**
     * 分页查询任务列表
     */
    public IPage<ScheduledTaskResponse> getTaskList(ScheduledTaskQueryRequest request) {
        Page<SysScheduledTask> page = new Page<>(request.getPageNum(), request.getPageSize());
        LambdaQueryWrapper<SysScheduledTask> queryWrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(request.getTaskName())) {
            queryWrapper.like(SysScheduledTask::getTaskName, request.getTaskName());
        }
        if (StringUtils.hasText(request.getTaskCode())) {
            queryWrapper.like(SysScheduledTask::getTaskCode, request.getTaskCode());
        }
        if (StringUtils.hasText(request.getTaskGroup())) {
            queryWrapper.eq(SysScheduledTask::getTaskGroup, request.getTaskGroup());
        }
        if (request.getStatus() != null) {
            queryWrapper.eq(SysScheduledTask::getStatus, request.getStatus());
        }

        queryWrapper.orderByDesc(SysScheduledTask::getCreateTime);

        IPage<SysScheduledTask> taskPage = scheduledTaskMapper.selectPage(page, queryWrapper);

        // 转换为响应DTO
        Page<ScheduledTaskResponse> responsePage = new Page<>(
            taskPage.getCurrent(),
            taskPage.getSize(),
            taskPage.getTotal()
        );
        List<ScheduledTaskResponse> records = taskPage.getRecords().stream()
                .map(this::buildTaskResponse)
                .collect(Collectors.toList());
        responsePage.setRecords(records);

        return responsePage;
    }

    /**
     * 根据ID获取任务
     */
    public ScheduledTaskResponse getTaskById(Long id) {
        SysScheduledTask task = scheduledTaskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException("任务不存在");
        }
        return buildTaskResponse(task);
    }

    /**
     * 创建任务
     */
    @Transactional
    public ScheduledTaskResponse createTask(ScheduledTaskCreateRequest request) {
        // 检查任务编码唯一性
        LambdaQueryWrapper<SysScheduledTask> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysScheduledTask::getTaskCode, request.getTaskCode());
        if (scheduledTaskMapper.selectCount(queryWrapper) > 0) {
            throw new BusinessException("任务编码已存在");
        }

        // 验证Cron表达式
        validateCronExpression(request.getCronExpression());
        taskInvoker.validateInvocation(request.getBeanName(), request.getMethodName(), request.getMethodParams());

        SysScheduledTask task = new SysScheduledTask();
        BeanUtils.copyProperties(request, task);
        task.setStatus(0); // 默认停止状态

        scheduledTaskMapper.insert(task);

        log.info("创建定时任务成功: {}", task.getTaskName());
        return buildTaskResponse(task);
    }

    /**
     * 更新任务
     */
    @Transactional
    public void updateTask(ScheduledTaskUpdateRequest request) {
        SysScheduledTask existingTask = scheduledTaskMapper.selectById(request.getId());
        if (existingTask == null) {
            throw new BusinessException("任务不存在");
        }

        // 如果任务正在运行，不允许修改
        if (existingTask.getStatus() == 1) {
            throw new BusinessException("任务正在运行中，请先停止任务后再修改");
        }

        // 验证Cron表达式（如果修改了）
        if (StringUtils.hasText(request.getCronExpression()) &&
            !request.getCronExpression().equals(existingTask.getCronExpression())) {
            validateCronExpression(request.getCronExpression());
        }
        String beanName = StringUtils.hasText(request.getBeanName()) ? request.getBeanName() : existingTask.getBeanName();
        String methodName = StringUtils.hasText(request.getMethodName()) ? request.getMethodName() : existingTask.getMethodName();
        String methodParams = request.getMethodParams() != null ? request.getMethodParams() : existingTask.getMethodParams();
        taskInvoker.validateInvocation(beanName, methodName, methodParams);

        SysScheduledTask task = new SysScheduledTask();
        BeanUtils.copyProperties(request, task);

        scheduledTaskMapper.updateById(task);

        log.info("更新定时任务成功: id={}", request.getId());
    }

    /**
     * 删除任务
     */
    @Transactional
    public void deleteTask(Long id) {
        SysScheduledTask task = scheduledTaskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException("任务不存在");
        }

        // 如果任务正在运行，先停止
        if (task.getStatus() == 1) {
            taskManager.stopTask(id);
        }

        scheduledTaskMapper.deleteById(id);

        log.info("删除定时任务成功: id={}, name={}", id, task.getTaskName());
    }

    /**
     * 批量启动任务
     */
    @Transactional
    public void batchStartTasks(List<Long> taskIdList) {
        if (taskIdList == null || taskIdList.isEmpty()) {
            throw new BusinessException("任务ID列表不能为空");
        }

        int successCount = 0;
        int skipCount = 0;

        for (Long taskId : taskIdList) {
            try {
                SysScheduledTask task = scheduledTaskMapper.selectById(taskId);
                if (task == null) {
                    log.warn("任务不存在，跳过: taskId={}", taskId);
                    skipCount++;
                    continue;
                }

                if (task.getStatus() == 1) {
                    log.warn("任务已在运行中，跳过: taskId={}, taskName={}", taskId, task.getTaskName());
                    skipCount++;
                    continue;
                }

                // 启动任务
                taskManager.startTask(task);

                // 更新任务状态
                task.setStatus(1);
                scheduledTaskMapper.updateById(task);

                successCount++;
                log.info("任务已启动: {}", task.getTaskName());
            } catch (Exception e) {
                log.error("启动任务失败: taskId={}", taskId, e);
            }
        }

        log.info("批量启动任务完成: 成功={}, 跳过={}", successCount, skipCount);
    }

    /**
     * 批量停止任务
     */
    @Transactional
    public void batchStopTasks(List<Long> taskIdList) {
        if (taskIdList == null || taskIdList.isEmpty()) {
            throw new BusinessException("任务ID列表不能为空");
        }

        int successCount = 0;
        int skipCount = 0;

        for (Long taskId : taskIdList) {
            try {
                SysScheduledTask task = scheduledTaskMapper.selectById(taskId);
                if (task == null) {
                    log.warn("任务不存在，跳过: taskId={}", taskId);
                    skipCount++;
                    continue;
                }

                if (task.getStatus() == 0) {
                    log.warn("任务已停止，跳过: taskId={}, taskName={}", taskId, task.getTaskName());
                    skipCount++;
                    continue;
                }

                // 停止任务
                taskManager.stopTask(taskId);

                // 更新任务状态
                task.setStatus(0);
                scheduledTaskMapper.updateById(task);

                successCount++;
                log.info("任务已停止: {}", task.getTaskName());
            } catch (Exception e) {
                log.error("停止任务失败: taskId={}", taskId, e);
            }
        }

        log.info("批量停止任务完成: 成功={}, 跳过={}", successCount, skipCount);
    }

    /**
     * 批量暂停任务
     */
    @Transactional
    public void batchPauseTasks(List<Long> taskIdList) {
        if (taskIdList == null || taskIdList.isEmpty()) {
            throw new BusinessException("任务ID列表不能为空");
        }

        int successCount = 0;
        int skipCount = 0;

        for (Long taskId : taskIdList) {
            try {
                SysScheduledTask task = scheduledTaskMapper.selectById(taskId);
                if (task == null) {
                    log.warn("任务不存在，跳过: taskId={}", taskId);
                    skipCount++;
                    continue;
                }

                if (task.getStatus() != 1) {
                    log.warn("任务未在运行中，跳过: taskId={}, taskName={}", taskId, task.getTaskName());
                    skipCount++;
                    continue;
                }

                // 暂停任务
                taskManager.pauseTask(taskId);

                // 更新任务状态
                task.setStatus(2);
                scheduledTaskMapper.updateById(task);

                successCount++;
                log.info("任务已暂停: {}", task.getTaskName());
            } catch (Exception e) {
                log.error("暂停任务失败: taskId={}", taskId, e);
            }
        }

        log.info("批量暂停任务完成: 成功={}, 跳过={}", successCount, skipCount);
    }

    /**
     * 批量恢复任务
     */
    @Transactional
    public void batchResumeTasks(List<Long> taskIdList) {
        if (taskIdList == null || taskIdList.isEmpty()) {
            throw new BusinessException("任务ID列表不能为空");
        }

        int successCount = 0;
        int skipCount = 0;

        for (Long taskId : taskIdList) {
            try {
                SysScheduledTask task = scheduledTaskMapper.selectById(taskId);
                if (task == null) {
                    log.warn("任务不存在，跳过: taskId={}", taskId);
                    skipCount++;
                    continue;
                }

                if (task.getStatus() != 2) {
                    log.warn("任务未在暂停状态，跳过: taskId={}, taskName={}", taskId, task.getTaskName());
                    skipCount++;
                    continue;
                }

                // 恢复任务
                taskManager.resumeTask(task);

                // 更新任务状态
                task.setStatus(1);
                scheduledTaskMapper.updateById(task);

                successCount++;
                log.info("任务已恢复: {}", task.getTaskName());
            } catch (Exception e) {
                log.error("恢复任务失败: taskId={}", taskId, e);
            }
        }

        log.info("批量恢复任务完成: 成功={}, 跳过={}", successCount, skipCount);
    }

    /**
     * 批量立即执行任务
     */
    @Transactional
    public void batchExecuteNow(List<Long> taskIdList) {
        if (taskIdList == null || taskIdList.isEmpty()) {
            throw new BusinessException("任务ID列表不能为空");
        }

        int successCount = 0;
        int failCount = 0;

        for (Long taskId : taskIdList) {
            try {
                SysScheduledTask task = scheduledTaskMapper.selectById(taskId);
                if (task == null) {
                    log.warn("任务不存在，跳过: taskId={}", taskId);
                    failCount++;
                    continue;
                }

                // 创建执行日志
                Long logId = createExecutionLog(task);

                // 执行任务
                executeTask(task, logId);

                successCount++;
                log.info("立即执行任务完成: {}", task.getTaskName());
            } catch (Exception e) {
                failCount++;
                log.error("立即执行任务失败: taskId={}", taskId, e);
            }
        }

        log.info("批量立即执行任务完成: 成功={}, 失败={}", successCount, failCount);
    }

    // ==================== 执行日志管理 ====================

    /**
     * 创建执行日志
     */
    public Long createExecutionLog(SysScheduledTask task) {
        SysScheduledTaskLog log = new SysScheduledTaskLog();
        log.setTaskId(task.getId());
        log.setTaskName(task.getTaskName());
        log.setTaskCode(task.getTaskCode());
        log.setExecuteTime(LocalDateTime.now());
        log.setStartTime(LocalDateTime.now());
        log.setStatus("RUNNING");

        scheduledTaskLogMapper.insert(log);
        return log.getId();
    }

    /**
     * 执行任务（由调度器调用）
     */
    public void executeTask(SysScheduledTask task, Long logId) {
        String trace = org.slf4j.MDC.get("traceId");
        try (var ignored = org.slf4j.MDC.putCloseable("taskId", String.valueOf(task.getId()))) {
            if (trace == null) org.slf4j.MDC.put("traceId", "task-" + logId);
            runTask(task, logId);
        } finally {
            if (trace == null) org.slf4j.MDC.remove("traceId");
        }
    }

    private void runTask(SysScheduledTask task, Long logId) {
        SysScheduledTaskLog executionLog = scheduledTaskLogMapper.selectById(logId);

        try {
            taskInvoker.validateInvocation(task.getBeanName(), task.getMethodName(), task.getMethodParams());
            // 调用任务方法
            Object result = taskInvoker.invokeTask(task);

            // 更新执行日志 - 成功
            executionLog.setEndTime(LocalDateTime.now());
            executionLog.setDuration(Duration.between(executionLog.getStartTime(), executionLog.getEndTime()).toMillis());
            executionLog.setStatus("SUCCESS");
            executionLog.setResultMessage(result != null ? result.toString() : "执行成功");

        } catch (Exception e) {
            // 更新执行日志 - 失败
            executionLog.setEndTime(LocalDateTime.now());
            executionLog.setDuration(Duration.between(executionLog.getStartTime(), executionLog.getEndTime()).toMillis());
            executionLog.setStatus("FAILED");
            executionLog.setResultMessage("执行失败: " + e.getMessage());
            executionLog.setExceptionInfo(getExceptionStackTrace(e));

            log.error("任务执行失败: {}", task.getTaskName(), e);
        } finally {
            log.info("任务结束 taskId={} logId={} status={} durationMs={}", task.getId(), logId,
                    executionLog.getStatus(), executionLog.getDuration());
            scheduledTaskLogMapper.updateById(executionLog);
        }
    }

    /**
     * 分页查询执行日志
     */
    public IPage<ScheduledTaskLogResponse> getExecutionLogs(Long taskId, Integer pageNum, Integer pageSize) {
        Page<SysScheduledTaskLog> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysScheduledTaskLog> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysScheduledTaskLog::getTaskId, taskId);
        queryWrapper.orderByDesc(SysScheduledTaskLog::getExecuteTime);

        IPage<SysScheduledTaskLog> logPage = scheduledTaskLogMapper.selectPage(page, queryWrapper);

        // 转换为响应DTO
        Page<ScheduledTaskLogResponse> responsePage = new Page<>(
            logPage.getCurrent(),
            logPage.getSize(),
            logPage.getTotal()
        );
        List<ScheduledTaskLogResponse> records = logPage.getRecords().stream()
                .map(this::buildLogResponse)
                .collect(Collectors.toList());
        responsePage.setRecords(records);

        return responsePage;
    }

    // ==================== 私有方法 ====================

    /**
     * 构建任务响应对象
     */
    private ScheduledTaskResponse buildTaskResponse(SysScheduledTask task) {
        ScheduledTaskResponse response = new ScheduledTaskResponse();
        BeanUtils.copyProperties(task, response);

        // 添加下次执行时间计算
        if (task.getStatus() == 1) {
            LocalDateTime nextTime = taskManager.getNextExecutionTime(task.getCronExpression());
            response.setNextExecutionTime(nextTime);
        }

        return response;
    }

    /**
     * 构建日志响应对象
     */
    private ScheduledTaskLogResponse buildLogResponse(SysScheduledTaskLog log) {
        ScheduledTaskLogResponse response = new ScheduledTaskLogResponse();
        BeanUtils.copyProperties(log, response);
        return response;
    }

    /**
     * 验证Cron表达式
     */
    private void validateCronExpression(String cronExpression) {
        try {
            new CronTrigger(cronExpression);
        } catch (Exception e) {
            throw new BusinessException("Cron表达式无效: " + e.getMessage());
        }
    }

    /**
     * 获取异常堆栈信息
     */
    private String getExceptionStackTrace(Throwable e) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        e.printStackTrace(pw);
        return sw.toString();
    }

    /**
     */
    public void restoreRunningTasks() {
        LambdaQueryWrapper<SysScheduledTask> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysScheduledTask::getStatus, 1);

        List<SysScheduledTask> runningTasks = scheduledTaskMapper.selectList(queryWrapper);

        for (SysScheduledTask task : runningTasks) {
            try {
                taskManager.startTask(task);
                log.info("恢复定时任务: {}", task.getTaskName());
            } catch (Exception e) {
                log.error("恢复定时任务失败: {}", task.getTaskName(), e);
            }
        }
    }
}
