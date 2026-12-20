package com.example.wms.modules.system.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wms.common.Result;
import com.example.wms.entity.SysOperLog;
import com.example.wms.modules.system.service.OperLogService;
import com.example.wms.security.AuthExpressions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 操作日志控制器
 *
 * @author WMS System
 * @since 2026-01-29
 */
@Tag(name = "操作日志")
@RestController
@RequestMapping("/api/system/oper-log")
public class OperLogController {

    @Autowired
    private OperLogService operLogService;

    /**
     * 分页查询操作日志
     *
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param query 查询条件
     * @return 分页结果
     */
    @Operation(summary = "分页查询操作日志")
    @GetMapping("/page")
    @PreAuthorize(AuthExpressions.OPER_LOG)
    public Result<IPage<SysOperLog>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize,
            SysOperLog query) {

        Page<SysOperLog> page = new Page<>(pageNum, pageSize);
        IPage<SysOperLog> result = operLogService.selectLogPage(page, query);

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
    @PreAuthorize(AuthExpressions.OPER_LOG)
    public Result<SysOperLog> getById(@PathVariable Long id) {
        SysOperLog operLog = operLogService.getById(id);
        return Result.success(operLog);
    }

    /**
     * 删除操作日志
     *
     * @param id 日志ID
     * @return 删除结果
     */
    @Operation(summary = "删除操作日志")
    @DeleteMapping("/{id}")
    @PreAuthorize(AuthExpressions.OPER_LOG)
    public Result<Void> delete(@PathVariable Long id) {
        operLogService.removeById(id);
        return Result.success();
    }

    /**
     * 批量删除操作日志
     *
     * @param ids 日志ID列表
     * @return 删除结果
     */
    @Operation(summary = "批量删除操作日志")
    @DeleteMapping("/batch")
    @PreAuthorize(AuthExpressions.OPER_LOG)
    public Result<Void> deleteBatch(@RequestBody Long[] ids) {
        operLogService.removeBatchByIds(java.util.Arrays.asList(ids));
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
    @PreAuthorize(AuthExpressions.OPER_LOG)
    public Result<Integer> cleanExpiredLogs(@PathVariable Integer monthsAgo) {
        int count = operLogService.cleanExpiredLogs(monthsAgo);
        return Result.success(count);
    }
}
