package com.example.wms.modules.system.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 树数据响应DTO
 * 用于返回树表关联页面中左侧树的数据
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TreeDataResponse {

    /**
     * 节点ID（对应树配置中的valueField）
     */
    private String id;

    /**
     * 显示文本（对应树配置中的labelField）
     */
    private String label;

    /**
     * 图标（可选）
     */
    private String icon;

    /**
     * 子节点列表
     */
    private List<TreeDataResponse> children;

    /**
     * 原始数据（包含该节点的所有字段数据）
     * 用于在点击节点时获取完整数据
     */
    private Map<String, Object> data;

    /**
     * 是否禁用该节点
     */
    private Boolean disabled;

    /**
     * 节点层级（从0开始）
     */
    private Integer level;
}
