package com.example.wms.modules.system.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.wms.annotation.Log;
import com.example.wms.common.Result;
import com.example.wms.modules.system.dto.*;
import com.example.wms.modules.system.service.AsyncExportService;
import com.example.wms.modules.system.service.WebSocketService;
import com.example.wms.security.LoginUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/**
 * 导出任务Controller
 */
@Tag(name = "导出任务", description = "异步导出任务管理接口")
@RestController
@RequestMapping("/api/sys/export")
@SecurityRequirement(name = "Bearer")
@Slf4j
public class ExportController {

    @Autowired
    private AsyncExportService asyncExportService;

    @Autowired
    private WebSocketService webSocketService;

    /**
     * 获取当前登录用户名
     */
    private String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null ? authentication.getName() : null;
    }

    /**
     * 从 Spring Security上下文获取当前登录用户ID
     * 支持 LoginUser 和 UsernamePasswordAuthenticationToken（WebSocket 连接）
     */
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null) {
            // 支持 LoginUser（HTTP 请求）
            if (authentication.getPrincipal() instanceof LoginUser) {
                LoginUser loginUser = (LoginUser) authentication.getPrincipal();
                return loginUser.getUserId();
            }
            // 支持 UsernamePasswordAuthenticationToken（WebSocket 连接）
            // WebSocketAuthChannelInterceptor 将 userId 存储在 details 或 name 中
            if (authentication.getDetails() instanceof Long) {
                return (Long) authentication.getDetails();
            }
            // 从 Principal 的 name 获取（现在是 userId 字符串）
            if (authentication.getName() != null) {
                try {
                    return Long.parseLong(authentication.getName());
                } catch (NumberFormatException e) {
                    // 忽略解析错误
                }
            }
        }
        // 如果无法获取，返回默认值（不应该发生，因为所有接口都需要认证）
        return 1L;
    }

    @Operation(summary = "创建导出任务")
    @PostMapping("/create")
    @Log(module = "导出任务", businessType = Log.BusinessType.OTHER, description = "创建导出任务")
    public Result<Long> createExportTask(@Valid @RequestBody CreateExportTaskRequest request) {
        Long taskId = asyncExportService.createExportTask(request, getCurrentUsername());
        return Result.success(taskId);
    }

    @Operation(summary = "查询导出任务详情")
    @PostMapping("/get-by-id")
    public Result<ExportTaskResponse> getExportTask(@RequestBody ExportTaskIdRequest request) {
        ExportTaskResponse response = asyncExportService.getExportTask(request.getTaskId());
        return Result.success(response);
    }

    @Operation(summary = "分页查询导出任务")
    @PostMapping("/page")
    public Result<IPage<ExportTaskResponse>> getExportTasks(@RequestBody ExportTaskQueryRequest request) {
        IPage<ExportTaskResponse> response = asyncExportService.queryExportTasks(request, getCurrentUsername());
        return Result.success(response);
    }

    @Operation(summary = "删除导出任务")
    @PostMapping("/delete")
    @Log(module = "导出任务", businessType = Log.BusinessType.DELETE, description = "删除导出任务")
    public Result<Void> deleteExportTask(@RequestBody ExportTaskIdRequest request) {
        asyncExportService.deleteExportTask(request.getTaskId(), getCurrentUsername());
        return Result.success();
    }

    @Operation(summary = "获取未下载任务数量")
    @GetMapping("/pending-count")
    public Result<Integer> getPendingCount() {
        int count = asyncExportService.getPendingCount(getCurrentUsername());
        return Result.success(count);
    }

    @Operation(summary = "下载导出文件")
    @SecurityRequirement(name = "Bearer")
    @GetMapping("/download/{taskId}")
    public void downloadExportFile(@PathVariable Long taskId, HttpServletResponse response) throws IOException {
        ExportTaskResponse task = asyncExportService.getExportTask(taskId);
        if (task == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        if (!"completed".equals(task.getStatus()) || task.getFilePath() == null) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        File file = new File(task.getFilePath());
        if (!file.exists()) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        // 标记任务为已下载
        asyncExportService.markAsDownloaded(taskId);

        // 推送更新后的待下载数量
        try {
            Long userId = getCurrentUserId();
            if (userId != null) {
                int pendingCount = asyncExportService.getPendingCount(getCurrentUsername());
                webSocketService.sendExportPendingCountToUser(userId, pendingCount);
            }
        } catch (Exception e) {
            log.error("Failed to send export pending count update", e);
        }

        // 设置响应头
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        // 对文件名进行 URL 编码以支持中文
        String encodedFileName = java.net.URLEncoder.encode(file.getName(), "UTF-8").replaceAll("\\+", "%20");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename*=UTF-8''" + encodedFileName);

        // 写入文件
        Files.copy(file.toPath(), response.getOutputStream());
    }

    @Operation(summary = "测试WebSocket推送")
    @GetMapping("/test-websocket-push")
    public Result<Void> testWebSocketPush() {
        log.info("========== Test WebSocket Push ==========");
        Long userId = getCurrentUserId();
        log.info("Current userId: {}", userId);

        if (userId != null) {
            // 测试消息1: 发送到 export-pending-count
            try {
                webSocketService.sendExportPendingCountToUser(userId, 999);
                log.info("Test message 1 sent successfully");
            } catch (Exception e) {
                log.error("Test message 1 failed", e);
            }

            // 测试消息2: 直接发送到完整路径
            String directPath = "/user/" + userId + "/queue/export-pending-count";
            try {
                webSocketService.broadcast(directPath, new WebSocketService.ExportPendingCountMessage(888));
                log.info("Test message 2 sent successfully to: {}", directPath);
            } catch (Exception e) {
                log.error("Test message 2 failed", e);
            }
        }

        log.info("========== Test WebSocket Push END ==========");
        return Result.success();
    }
}
