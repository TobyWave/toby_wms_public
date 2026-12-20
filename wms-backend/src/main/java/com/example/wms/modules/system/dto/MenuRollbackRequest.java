package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 菜单回滚请求
 */
@Data
public class MenuRollbackRequest {
    private String revision;


    /**
     * 归档ID
     */
    @NotNull(message = "归档ID不能为空")
    private Long archiveId;

    /**
     * 变更说明（回滚原因）
     */
    private String changeDescription;
}
