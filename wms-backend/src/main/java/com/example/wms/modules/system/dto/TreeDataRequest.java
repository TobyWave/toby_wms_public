package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * 树数据请求DTO
 * 用于获取树表关联页面中左侧树的数据
 */
@Data
public class TreeDataRequest {

    /**
     * 菜单ID
     */
    @NotNull(message = "菜单ID不能为空")
    private Long menuId;

    /**
     * 查询参数（可选）
     * 用于过滤树数据，如只查询某个状态的数据
     */
    private Map<String, Object> params;
}
