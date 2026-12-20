package com.example.wms.modules.system.controller;

import com.example.wms.common.Result;
import com.example.wms.modules.system.dto.ExportTaskResponse;
import com.example.wms.modules.system.dto.LargeDataExportRequest;
import com.example.wms.modules.system.service.ExportTaskService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/sys/export-tasks")
public class ExportTaskController {
    private final ExportTaskService tasks;

    @PostMapping
    @com.example.wms.annotation.Log(module = "后台导出", description = "提交后台导出",
            businessType = com.example.wms.annotation.Log.BusinessType.EXPORT)
    public Result<String> submit(@RequestBody LargeDataExportRequest request) {
        return Result.success(tasks.submit(request));
    }

    @GetMapping
    public Result<List<ExportTaskResponse>> list() {
        return Result.success(tasks.list());
    }

    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable long id) {
        tasks.cancel(id);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable long id) {
        tasks.delete(id);
        return Result.success();
    }

    @PostMapping("/{id}/retry")
    @com.example.wms.annotation.Log(module = "后台导出", description = "重试后台导出",
            businessType = com.example.wms.annotation.Log.BusinessType.EXPORT)
    public Result<String> retry(@PathVariable long id) {
        return Result.success(tasks.retry(id));
    }

    @GetMapping("/{id}/download")
    public void download(@PathVariable long id, HttpServletResponse response) throws IOException {
        var file = tasks.download(id);
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=export-" + id + ".xlsx");
        response.setHeader("Cache-Control", "no-store");
        Files.copy(file, response.getOutputStream());
    }
}
