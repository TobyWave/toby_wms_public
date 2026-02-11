package com.example.wms.modules.system.controller;

import com.example.wms.annotation.Log;
import com.example.wms.annotation.Log.BusinessType;
import com.example.wms.common.Result;
import com.example.wms.modules.system.dto.SysConfigResponse;
import com.example.wms.modules.system.dto.SysConfigUpdateRequest;
import com.example.wms.modules.system.service.SysConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 系统配置Controller
 */
@Tag(name = "系统配置管理", description = "系统配置管理接口")
@RestController
@RequestMapping("/api/sys/config")
@SecurityRequirement(name = "Bearer")
public class SysConfigController {

    @Autowired
    private SysConfigService sysConfigService;

    @Operation(summary = "获取所有配置")
    @GetMapping("/all")
    public Result<List<SysConfigResponse>> getAllConfigs() {
        List<SysConfigResponse> configs = sysConfigService.getAllConfigs();
        return Result.success(configs);
    }

    @Operation(summary = "获取公开配置")
    @GetMapping("/public")
    public Result<Map<String, String>> getPublicConfigs() {
        Map<String, String> configs = sysConfigService.getPublicConfigs();
        return Result.success(configs);
    }

    @Operation(summary = "根据配置键获取配置")
    @GetMapping("/key/{configKey}")
    public Result<SysConfigResponse> getConfigByKey(
            @Parameter(description = "配置键") @PathVariable String configKey) {
        SysConfigResponse config = sysConfigService.getConfigByKey(configKey);
        return Result.success(config);
    }

    @Operation(summary = "更新配置")
    @PutMapping("/update")
    @Log(module = "系统配置管理", businessType = BusinessType.UPDATE, description = "更新系统配置")
    public Result<SysConfigResponse> updateConfig(
            @Valid @RequestBody SysConfigUpdateRequest request) {
        SysConfigResponse config = sysConfigService.updateConfig(request);
        return Result.success(config);
    }
}
