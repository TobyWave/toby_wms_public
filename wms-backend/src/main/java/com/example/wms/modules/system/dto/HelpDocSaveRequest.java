package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 保存菜单帮助文档。
 */
@Data
public class HelpDocSaveRequest {

    @NotNull(message = "菜单ID不能为空")
    private Long menuId;
    private Integer version;
    private String menuCode;
    private Boolean overwrite;
    private String locale;
    private java.util.List<HelpDocResponse.Faq> faq;
    private java.util.List<HelpDocResponse.Image> images;

    private String intro;
    private String steps;
    private String cautions;
    private Boolean auto;
}
