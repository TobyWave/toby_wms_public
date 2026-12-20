package com.example.wms.modules.dashboard.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 首页配置响应
 */
@Data
@Schema(description = "首页配置响应")
public class DashboardConfigResponse {

    @Schema(description = "配置ID")
    private Long id;

    @Schema(description = "配置名称")
    private String configName;

    @Schema(description = "配置类型: blank, background, dashboard")
    private String configType;

    @Schema(description = "背景图片URL")
    private String backgroundImage;

    @Schema(description = "布局配置")
    private String layoutConfig;

    @Schema(description = "图表配置")
    private String chartConfig;

    @Schema(description = "主题配置")
    private String themeConfig;

    @Schema(description = "是否为默认配置")
    private Integer isDefault;

    @Schema(description = "是否启用")
    private Integer isActive;

    @Schema(description = "创建人")
    private String createBy;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新人")
    private String updateBy;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

    @Schema(description = "备注")
    private String remark;
}
