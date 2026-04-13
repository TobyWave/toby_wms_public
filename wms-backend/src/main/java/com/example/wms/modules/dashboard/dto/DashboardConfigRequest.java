package com.example.wms.modules.dashboard.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 首页配置创建/更新请求
 */
@Data
@Schema(description = "首页配置创建/更新请求")
public class DashboardConfigRequest {

    @Schema(description = "配置ID（更新时必填）")
    private Long id;

    @NotBlank(message = "配置名称不能为空")
    @Schema(description = "配置名称", required = true)
    private String configName;

    @NotBlank(message = "配置类型不能为空")
    @Schema(description = "配置类型: blank, background, dashboard", required = true)
    private String configType;

    @Schema(description = "背景图片URL")
    private String backgroundImage;

    @Schema(description = "布局配置（JSON字符串）")
    private String layoutConfig;

    @Schema(description = "图表配置（JSON字符串）")
    private String chartConfig;

    @Schema(description = "主题配置（JSON字符串）")
    private String themeConfig;

    @NotNull(message = "是否启用不能为空")
    @Schema(description = "是否启用: 0=禁用, 1=启用", required = true)
    private Integer isActive;
}
