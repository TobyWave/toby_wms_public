package com.example.wms.modules.system.dto.system;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 获取页面配置请求
 */
@Data
public class GetPageConfigRequest {
    @NotNull(message = "菜单ID不能为空")
    private Long menuId;
}
