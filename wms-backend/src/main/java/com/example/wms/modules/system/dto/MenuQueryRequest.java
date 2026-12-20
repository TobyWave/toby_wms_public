package com.example.wms.modules.system.dto;

import lombok.Data;

/**
 * 菜单查询请求DTO
 */
@Data
public class MenuQueryRequest {

    /**
     * 菜单ID
     */
    private Long id;

    /**
     * 页面名称(模糊查询)
     */
    private String pageName;

    /**
     * 类型编码
     */
    private String typeCode;

    /**
     * 父菜单ID
     */
    private Long parentId;

    /**
     * 状态
     */
    private Integer status;

}
