package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 菜单树拖拽调整父级与同级排序请求。
 */
@Data
public class MenuTreeMoveRequest {

    @NotNull(message = "菜单ID不能为空")
    private Long menuId;

    /**
     * 目标父菜单 ID，null 或 0 表示根菜单。
     */
    private Long targetParentId;

    /**
     * 目标父节点下调整后的同级菜单 ID 顺序列表。
     */
    @NotEmpty(message = "同级排序列表不能为空")
    private List<Long> orderedSiblingIds;
}
