package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 菜单归档列表查询请求
 */
@Data
public class MenuArchiveListRequest {

    /**
     * 菜单ID
     */
    @NotNull(message = "菜单ID不能为空")
    private Long menuId;
}
