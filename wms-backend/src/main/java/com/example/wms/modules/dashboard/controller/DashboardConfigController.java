package com.example.wms.modules.dashboard.controller;

import com.example.wms.annotation.Log;
import com.example.wms.annotation.Log.BusinessType;
import com.example.wms.common.Result;
import com.example.wms.modules.dashboard.dto.DashboardConfigQueryRequest;
import com.example.wms.modules.dashboard.dto.DashboardConfigRequest;
import com.example.wms.modules.dashboard.dto.DashboardConfigResponse;
import com.example.wms.modules.dashboard.dto.PageResponse;
import com.example.wms.modules.dashboard.service.DashboardConfigService;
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
 * 首页配置Controller
 */
@Tag(name = "首页配置管理", description = "首页配置管理接口")
@RestController
@RequestMapping("/api/dashboard/config")
@SecurityRequirement(name = "Bearer")
public class DashboardConfigController {

    @Autowired
    private DashboardConfigService dashboardConfigService;

    @Operation(summary = "获取默认首页配置")
    @GetMapping("/default")
    public Result<DashboardConfigResponse> getDefaultConfig() {
        DashboardConfigResponse config = dashboardConfigService.getDefaultConfig();
        return Result.success(config);
    }

    @Operation(summary = "获取首页配置列表")
    @GetMapping
    @PreAuthorize(AuthExpressions.HOMEPAGE_CONFIG)
    public Result<PageResponse<DashboardConfigResponse>> getConfigList(
            @Parameter(description = "查询参数") DashboardConfigQueryRequest request) {
        PageResponse<DashboardConfigResponse> response = dashboardConfigService.getConfigList(request);
        return Result.success(response);
    }

    @Operation(summary = "获取指定配置详情")
    @GetMapping("/{id}")
    @PreAuthorize(AuthExpressions.HOMEPAGE_CONFIG)
    public Result<DashboardConfigResponse> getConfigById(
            @Parameter(description = "配置ID") @PathVariable Long id) {
        DashboardConfigResponse config = dashboardConfigService.getConfigById(id);
        return Result.success(config);
    }

    @Operation(summary = "创建新配置")
    @PostMapping
    @PreAuthorize(AuthExpressions.HOMEPAGE_CONFIG)
    @Log(module = "首页配置", businessType = BusinessType.INSERT, description = "创建首页配置")
    public Result<DashboardConfigResponse> createConfig(
            @Valid @RequestBody DashboardConfigRequest request) {
        DashboardConfigResponse config = dashboardConfigService.createConfig(request);
        return Result.success(config);
    }

    @Operation(summary = "更新配置")
    @PutMapping("/{id}")
    @PreAuthorize(AuthExpressions.HOMEPAGE_CONFIG)
    @Log(module = "首页配置", businessType = BusinessType.UPDATE, description = "更新首页配置")
    public Result<DashboardConfigResponse> updateConfig(
            @Parameter(description = "配置ID") @PathVariable Long id,
            @Valid @RequestBody DashboardConfigRequest request) {
        request.setId(id);
        DashboardConfigResponse config = dashboardConfigService.updateConfig(request);
        return Result.success(config);
    }

    @Operation(summary = "删除配置")
    @DeleteMapping("/{id}")
    @PreAuthorize(AuthExpressions.HOMEPAGE_CONFIG)
    @Log(module = "首页配置", businessType = BusinessType.DELETE, description = "删除首页配置")
    public Result<Void> deleteConfig(
            @Parameter(description = "配置ID") @PathVariable Long id) {
        dashboardConfigService.deleteConfig(id);
        return Result.success();
    }

    @Operation(summary = "设为默认配置")
    @PostMapping("/{id}/set-default")
    @PreAuthorize(AuthExpressions.HOMEPAGE_CONFIG)
    @Log(module = "首页配置", businessType = BusinessType.UPDATE, description = "设为默认配置")
    public Result<Void> setDefaultConfig(
            @Parameter(description = "配置ID") @PathVariable Long id) {
        dashboardConfigService.setDefaultConfig(id);
        return Result.success();
    }
}
