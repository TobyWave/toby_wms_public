package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 系统配置更新请求DTO
 */
@Data
@Schema(description = "系统配置更新请求")
public class SysConfigUpdateRequest {

    @Schema(description = "配置ID")
    @NotNull(message = "配置ID不能为空")
    private Long id;

    @Schema(description = "配置值")
    private String configValue;
}
