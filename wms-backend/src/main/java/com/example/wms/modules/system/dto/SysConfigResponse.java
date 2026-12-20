package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 系统配置响应DTO
 */
@Data
@Schema(description = "系统配置响应")
public class SysConfigResponse {

    @Schema(description = "配置ID")
    private Long id;

    @Schema(description = "配置键")
    private String configKey;

    @Schema(description = "配置值")
    private String configValue;

    @Schema(description = "配置类型")
    private String configType;

    @Schema(description = "配置名称")
    private String configName;

    @Schema(description = "配置分组")
    private String configGroup;

    @Schema(description = "配置描述")
    private String description;

    @Schema(description = "是否公开")
    private Integer isPublic;

    @Schema(description = "排序号")
    private Integer sortNumber;

    @Schema(description = "状态")
    private Integer status;
}
