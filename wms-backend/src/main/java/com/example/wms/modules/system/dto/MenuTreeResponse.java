package com.example.wms.modules.system.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 菜单权限树响应DTO
 * 用于角色权限配置，包含是否被选中的标识
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MenuTreeResponse {
    /**
     * 菜单ID
     */
    private Long id;

    /**
     * 菜单名称
     */
    private String name;

    /**
     * 菜单类型 (1-目录, 2-菜单, 3-按钮)
     */
    private Integer type;

    /**
     * 类型编码
     */
    private String typeCode;

    /**
     * 按钮作用域类型 (main-主表, detail-从表, dialog-弹窗)
     */
    private String buttonType;

    /**
     * 从表索引（仅从表按钮或弹窗从表按钮有值）
     */
    private Integer detailTableIndex;

    /**
     * 从表名称（仅从表按钮或弹窗从表按钮在配置中存在名称时有值）
     */
    private String detailTableLabel;

    /**
     * 菜单URL
     */
    private String url;

    /**
     * 菜单图标
     */
    private String icon;

    /**
     * 父菜单ID
     */
    private Long parentId;

    /**
     * 排序号
     */
    private Integer sortNumber;

    /**
     * 是否被选中（用于权限配置）
     */
    private Boolean selected;

    /**
     * 子菜单列表
     */
    private List<MenuTreeResponse> children;
}
