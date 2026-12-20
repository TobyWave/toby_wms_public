package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "角色修改请求")
public class RoleUpdateRequest {

    @NotNull(message = "角色ID不能为空")
    @Schema(description = "角色ID", example = "1")
    private Long id;

    @Size(max = 50, message = "角色名称长度不能超过50个字符")
    @Schema(description = "角色名称", example = "管理员")
    private String name;

    @Size(max = 50, message = "角色编码长度不能超过50个字符")
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$", message = "角色编码只能包含字母、数字、下划线和连字符")
    @Schema(description = "角色编码", example = "admin")
    private String code;

    @Size(max = 200, message = "描述长度不能超过200个字符")
    @Schema(description = "角色描述", example = "系统管理员")
    private String description;

    @Schema(description = "状态：0-禁用，1-启用", example = "1")
    private Integer status;
}
