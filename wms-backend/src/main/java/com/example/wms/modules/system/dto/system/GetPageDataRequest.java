package com.example.wms.modules.system.dto.system;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * 获取页面数据请求
 */
@Data
public class GetPageDataRequest {
    @NotNull(message = "菜单ID不能为空")
    private Long menuId;

    private Map<String, String> query;

    private Long current = 1L;

    private Long size = 10L;

    private String sortField;

    private String sortOrder;
}
