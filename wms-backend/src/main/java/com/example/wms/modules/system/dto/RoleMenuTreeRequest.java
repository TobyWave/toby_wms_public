package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 角色菜单树请求
 */
@Data
public class RoleMenuTreeRequest {

    /**
     * 角色ID
     */
    @NotNull(message = "角色ID不能为空")
    private Long roleId;

    /**
     * 语言代码
     */
    private String locale = "zh-CN";

}
