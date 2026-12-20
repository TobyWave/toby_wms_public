package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * 菜单多语言配置请求
 */
@Data
public class MenuI18nRequest {
    private String revision;


    /**
     * 菜单ID
     */
    @NotNull(message = "菜单ID不能为空")
    private Long menuId;

    /**
     * 多语言配置
     */
    @NotNull(message = "多语言配置不能为空")
    private Map<String, Object> i18nConfig;

}
