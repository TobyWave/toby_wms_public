package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 按菜单读取帮助文档。
 */
@Data
public class HelpDocGetRequest {

    @NotNull(message = "菜单ID不能为空")
    private Long menuId;
    private String locale;
}
