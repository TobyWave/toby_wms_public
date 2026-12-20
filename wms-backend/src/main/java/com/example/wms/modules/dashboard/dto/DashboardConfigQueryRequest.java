package com.example.wms.modules.dashboard.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 首页配置查询请求
 */
@Data
@Schema(description = "首页配置查询请求")
public class DashboardConfigQueryRequest {

    @Schema(description = "页码", example = "1")
    private Integer page = 1;

    @Schema(description = "每页大小", example = "10")
    private Integer pageSize = 10;

    @Schema(description = "配置类型: blank, background, dashboard")
    private String configType;

    @Schema(description = "是否启用: 0=禁用, 1=启用")
    private Integer isActive;
}
