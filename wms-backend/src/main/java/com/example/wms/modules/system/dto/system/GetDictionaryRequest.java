package com.example.wms.modules.system.dto.system;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * 获取数据字典请求
 */
@Data
public class GetDictionaryRequest {
    @NotNull(message = "菜单ID不能为空")
    private Long menuId;

    private Map<String, Object> value;
}
