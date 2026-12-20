package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 菜单管理编辑数据请求。revision 可选，传入时由服务端校验版本。
 */
@Data
public class MenuEditorRequest {

    @NotNull(message = "菜单ID不能为空")
    private Long menuId;

    private String revision;

    /** 命中后只返回标识和版本，避免重复传输大配置。 */
    private String cachedRevision;
}
