package com.example.wms.modules.dashboard.controller;

import com.example.wms.common.Result;
import com.example.wms.modules.dashboard.service.DashboardWebSocketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 首页测试Controller
 * 用于测试WebSocket推送等功能
 */
@Tag(name = "首页测试", description = "首页功能测试接口")
@RestController
@RequestMapping("/api/dashboard/test")
@SecurityRequirement(name = "Bearer")
public class DashboardTestController {

    @Autowired
    private DashboardWebSocketService dashboardWebSocketService;

    @Operation(summary = "手动触发WebSocket数据推送（测试用）")
    @PostMapping("/push-data")
    public Result<String> triggerPush() {
        dashboardWebSocketService.pushAllData();
        return Result.success("数据推送成功");
    }

    @Operation(summary = "测试接口")
    @PostMapping("/ping")
    public Result<String> ping() {
        return Result.success("pong");
    }
}
