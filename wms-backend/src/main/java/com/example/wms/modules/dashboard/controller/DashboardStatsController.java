package com.example.wms.modules.dashboard.controller;

import com.example.wms.common.Result;
import com.example.wms.modules.dashboard.dto.DashboardStatsResponse;
import com.example.wms.modules.dashboard.service.DashboardStatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 首页统计数据Controller
 */
@Tag(name = "首页统计数据", description = "首页统计数据接口")
@RestController
@RequestMapping("/api/dashboard/stats")
@SecurityRequirement(name = "Bearer")
public class DashboardStatsController {

    @Autowired
    private DashboardStatsService dashboardStatsService;

    @Operation(summary = "获取首页概览数据")
    @GetMapping("/overview")
    public Result<DashboardStatsResponse> getOverview() {
        DashboardStatsResponse stats = dashboardStatsService.getOverview();
        return Result.success(stats);
    }

    @Operation(summary = "获取库存统计数据")
    @GetMapping("/inventory")
    public Result<String> getInventoryStats(
            @Parameter(description = "开始日期") @RequestParam(required = false) String startDate,
            @Parameter(description = "结束日期") @RequestParam(required = false) String endDate) {
        String stats = dashboardStatsService.getInventoryStats(startDate, endDate);
        return Result.success(stats);
    }

    @Operation(summary = "获取入库统计数据")
    @GetMapping("/inbound")
    public Result<String> getInboundStats(
            @Parameter(description = "开始日期") @RequestParam(required = false) String startDate,
            @Parameter(description = "结束日期") @RequestParam(required = false) String endDate) {
        String stats = dashboardStatsService.getInboundStats(startDate, endDate);
        return Result.success(stats);
    }

    @Operation(summary = "获取出库统计数据")
    @GetMapping("/outbound")
    public Result<String> getOutboundStats(
            @Parameter(description = "开始日期") @RequestParam(required = false) String startDate,
            @Parameter(description = "结束日期") @RequestParam(required = false) String endDate) {
        String stats = dashboardStatsService.getOutboundStats(startDate, endDate);
        return Result.success(stats);
    }

    @Operation(summary = "获取库位利用率")
    @GetMapping("/location-usage")
    public Result<String> getLocationUsage() {
        String stats = dashboardStatsService.getLocationUsage();
        return Result.success(stats);
    }

    @Operation(summary = "获取订单完成率")
    @GetMapping("/order-completion")
    public Result<String> getOrderCompletion(
            @Parameter(description = "开始日期") @RequestParam(required = false) String startDate,
            @Parameter(description = "结束日期") @RequestParam(required = false) String endDate) {
        String stats = dashboardStatsService.getOrderCompletion(startDate, endDate);
        return Result.success(stats);
    }

    @Operation(summary = "获取作业效率统计")
    @GetMapping("/operation-efficiency")
    public Result<String> getOperationEfficiency(
            @Parameter(description = "开始日期") @RequestParam(required = false) String startDate,
            @Parameter(description = "结束日期") @RequestParam(required = false) String endDate) {
        String stats = dashboardStatsService.getOperationEfficiency(startDate, endDate);
        return Result.success(stats);
    }
}
