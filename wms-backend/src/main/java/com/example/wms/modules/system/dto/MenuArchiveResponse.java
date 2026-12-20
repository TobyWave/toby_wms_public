package com.example.wms.modules.system.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 菜单归档响应DTO
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MenuArchiveResponse {
    private Long id;
    private Long menuId;
    private String pageName;
    private String configJson;
    private String sqlText;
    private String i18nJson;
    private String tableName;
    private String pageType;
    private String changeDescription;
    private LocalDateTime archiveTime;
    private String archiveBy;
    private LocalDateTime updateTime;
}
