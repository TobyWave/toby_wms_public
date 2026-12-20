package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 角色ID请求
 */
@Data
public class RoleIdRequest {

    /**
     * 角色ID
     */
    @NotNull(message = "角色ID不能为空")
    private Long roleId;

}
