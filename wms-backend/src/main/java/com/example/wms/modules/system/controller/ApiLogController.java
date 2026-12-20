package com.example.wms.modules.system.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wms.common.Result;
import com.example.wms.entity.SysApiLog;
import com.example.wms.modules.system.service.ApiLogService;
import com.example.wms.security.AuthExpressions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 接口日志控制器
 *
 * @author WMS System
 * @since 2026-01-29
 */
@Tag(name = "接口日志")
@RestController
@RequestMapping("/api/system/api-log")
public class ApiLogController {

    @Autowired
    private ApiLogService apiLogService;

    /**
     * 分页查询接口日志
     *
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param query 查询条件
     * @return 分页结果
     */
    @Operation(summary = "分页查询接口日志")
    @GetMapping("/page")
    @PreAuthorize(AuthExpressions.API_LOG)
    public Result<IPage<SysApiLog>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize,
            SysApiLog query) {

        Page<SysApiLog> page = new Page<>(pageNum, pageSize);
        IPage<SysApiLog> result = apiLogService.selectLogPage(page, query);

        return Result.success(result);
    }

    /**
     * 根据ID查询日志详情
     *
     * @param id 日志ID
     * @return 日志详情
     */
    @Operation(summary = "查询日志详情")
    @GetMapping("/{id}")
    @PreAuthorize(AuthExpressions.API_LOG)
    public Result<SysApiLog> getById(@PathVariable Long id) {
        SysApiLog apiLog = apiLogService.getById(id);
        return Result.success(apiLog);
    }

    /**
     * 删除接口日志
     *
     * @param id 日志ID
     * @return 删除结果
     */
    @Operation(summary = "删除接口日志")
    @DeleteMapping("/{id}")
    @PreAuthorize(AuthExpressions.API_LOG)
    public Result<Void> delete(@PathVariable Long id) {
        apiLogService.removeById(id);
        return Result.success();
    }

    /**
     * 批量删除接口日志
     *
     * @param ids 日志ID列表
     * @return 删除结果
     */
    @Operation(summary = "批量删除接口日志")
    @DeleteMapping("/batch")
    @PreAuthorize(AuthExpressions.API_LOG)
    public Result<Void> deleteBatch(@RequestBody Long[] ids) {
        apiLogService.removeBatchByIds(java.util.Arrays.asList(ids));
        return Result.success();
    }

    /**
     * 清理过期日志
     *
     * @param monthsAgo 清理多少个月前的日志
     * @return 清理结果
     */
    @Operation(summary = "清理过期日志")
    @DeleteMapping("/clean/{monthsAgo}")
    @PreAuthorize(AuthExpressions.API_LOG)
    public Result<Integer> cleanExpiredLogs(@PathVariable Integer monthsAgo) {
        int count = apiLogService.cleanExpiredLogs(monthsAgo);
        return Result.success(count);
    }
}
