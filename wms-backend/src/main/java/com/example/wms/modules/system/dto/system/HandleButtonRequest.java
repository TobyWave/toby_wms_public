package com.example.wms.modules.system.dto.system;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 处理按钮请求（新增、编辑、删除等）
 */
@Data
public class HandleButtonRequest {
    @NotNull(message = "菜单ID不能为空")
    private Long menuId;

    private Map<String, Object> value;

    private Map<String, String> query;

    private List<Long> selectedIds;
}
