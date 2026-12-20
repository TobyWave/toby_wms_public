package com.example.wms.modules.system.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.wms.annotation.Log;
import com.example.wms.annotation.Log.BusinessType;
import com.example.wms.common.Result;
import com.example.wms.modules.system.dto.*;
import com.example.wms.modules.system.service.ScheduledTaskService;
import com.example.wms.security.AuthExpressions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 定时任务管理Controller
 */
@Tag(name = "定时任务管理", description = "定时任务管理接口")
@RestController
@RequestMapping("/api/sys/scheduled-task")
@SecurityRequirement(name = "Bearer")
@PreAuthorize(AuthExpressions.SCHEDULED_TASK)
public class ScheduledTaskController {

    @Autowired
    private ScheduledTaskService scheduledTaskService;

    // ==================== 任务管理 ====================

    @Operation(summary = "分页查询定时任务列表")
    @GetMapping("/list")
    public Result<IPage<ScheduledTaskResponse>> getTaskList(ScheduledTaskQueryRequest request) {
        IPage<ScheduledTaskResponse> page = scheduledTaskService.getTaskList(request);
        return Result.success(page);
    }

    @Operation(summary = "根据ID获取定时任务")
    @GetMapping("/{id}")
    public Result<ScheduledTaskResponse> getTaskById(
            @Parameter(description = "任务ID") @PathVariable Long id) {
        ScheduledTaskResponse response = scheduledTaskService.getTaskById(id);
        return Result.success(response);
    }

    @Operation(summary = "创建定时任务")
    @PostMapping("/create")
    @Log(module = "定时任务管理", businessType = BusinessType.INSERT, description = "创建定时任务")
    public Result<ScheduledTaskResponse> createTask(@Valid @RequestBody ScheduledTaskCreateRequest request) {
        ScheduledTaskResponse response = scheduledTaskService.createTask(request);
        return Result.success(response);
    }

    @Operation(summary = "更新定时任务")
    @PutMapping("/update")
    @Log(module = "定时任务管理", businessType = BusinessType.UPDATE, description = "更新定时任务")
    public Result<Void> updateTask(@Valid @RequestBody ScheduledTaskUpdateRequest request) {
        scheduledTaskService.updateTask(request);
        return Result.success();
    }

    @Operation(summary = "删除定时任务")
    @PostMapping("/delete")
    @Log(module = "定时任务管理", businessType = BusinessType.DELETE, description = "删除定时任务")
    public Result<Void> deleteTask(@Valid @RequestBody TaskIdRequest request) {
        scheduledTaskService.deleteTask(request.getTaskId());
        return Result.success();
    }

    // ==================== 任务控制 ====================

    @Operation(summary = "批量启动定时任务")
    @PostMapping("/start-batch")
    @Log(module = "定时任务管理", businessType = BusinessType.OTHER, description = "批量启动定时任务")
    public Result<Void> startTasks(@Valid @RequestBody TaskIdsRequest request) {
        scheduledTaskService.batchStartTasks(request.getTaskIdList());
        return Result.success();
    }

    @Operation(summary = "批量停止定时任务")
    @PostMapping("/stop-batch")
    @Log(module = "定时任务管理", businessType = BusinessType.OTHER, description = "批量停止定时任务")
    public Result<Void> stopTasks(@Valid @RequestBody TaskIdsRequest request) {
        scheduledTaskService.batchStopTasks(request.getTaskIdList());
        return Result.success();
    }

    @Operation(summary = "批量暂停定时任务")
    @PostMapping("/pause-batch")
    @Log(module = "定时任务管理", businessType = BusinessType.OTHER, description = "批量暂停定时任务")
    public Result<Void> pauseTasks(@Valid @RequestBody TaskIdsRequest request) {
        scheduledTaskService.batchPauseTasks(request.getTaskIdList());
        return Result.success();
    }

    @Operation(summary = "批量恢复定时任务")
    @PostMapping("/resume-batch")
    @Log(module = "定时任务管理", businessType = BusinessType.OTHER, description = "批量恢复定时任务")
    public Result<Void> resumeTasks(@Valid @RequestBody TaskIdsRequest request) {
        scheduledTaskService.batchResumeTasks(request.getTaskIdList());
        return Result.success();
    }

    @Operation(summary = "批量立即执行任务")
    @PostMapping("/execute-now-batch")
    @Log(module = "定时任务管理", businessType = BusinessType.OTHER, description = "批量立即执行任务")
    public Result<Void> executeNowBatch(@Valid @RequestBody TaskIdsRequest request) {
        scheduledTaskService.batchExecuteNow(request.getTaskIdList());
        return Result.success();
    }

    // ==================== 执行日志 ====================

    @Operation(summary = "查询任务执行日志")
    @GetMapping("/logs")
    @PreAuthorize(AuthExpressions.SCHEDULED_TASK + " or @lowCodeAccessService.hasMenuGrant('scheduled-task-log')")
    public Result<IPage<ScheduledTaskLogResponse>> getExecutionLogs(
            @Parameter(description = "任务ID") @RequestParam Long taskId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "页大小") @RequestParam(defaultValue = "20") Integer pageSize) {
        IPage<ScheduledTaskLogResponse> page = scheduledTaskService.getExecutionLogs(taskId, pageNum, pageSize);
        return Result.success(page);
    }
}
