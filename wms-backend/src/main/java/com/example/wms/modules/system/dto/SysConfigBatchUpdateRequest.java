package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 批量更新系统配置请求DTO
 */
@Data
@Schema(description = "批量更新系统配置请求")
public class SysConfigBatchUpdateRequest {

    @Schema(description = "配置更新列表", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "配置更新列表不能为空")
    @Valid
    private List<SysConfigUpdateRequest> items;
}
