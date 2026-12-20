package com.example.wms.modules.system.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 菜单响应DTO
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MenuResponse {
    private Long id;
    private String revision;
    private String pageName;
    private String menuCode;
    private String icon;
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
    private Integer status;
    private String createBy;
    private String remark;
    private String i18nJson;
    private List<MenuResponse> children;
}
