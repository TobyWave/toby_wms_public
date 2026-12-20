package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 菜单创建请求DTO
 */
@Data
public class MenuCreateRequest {

    @NotBlank(message = "页面名称不能为空")
    private String pageName;
    private String menuCode;

    private String icon;

    @NotBlank(message = "类型编码不能为空")
    private String typeCode;

    private String menuPositionCode;

    private Integer sortNumber;

    private Long parentId;

    private String url;

    private String linkType;

    private String sqlText;

    private String configJson;

    private String tableName;

    private String pageType;

    private Integer enableCheckbox;

    private Integer status;

    private String remark;

    /**
     * 国际化配置（JSON格式）
     */
    private String i18nJson;

}
