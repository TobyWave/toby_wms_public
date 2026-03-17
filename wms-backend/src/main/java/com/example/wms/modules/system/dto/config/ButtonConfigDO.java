package com.example.wms.modules.system.dto.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

/**
 * 按钮配置对象
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ButtonConfigDO {

    /**
     * 按钮ID
     */
    private Long id;

    /**
     * 按钮编码
     */
    private String buttonCode;

    /**
     * 按钮名称
     */
    private String buttonName;

    /**
     * 图标
     */
    private String icon;

    /**
     * 类型编码
     */
    private String typeCode;

    /**
     * 菜单位置编码
     */
    private String menuPositionCode;

    /**
     * 排序号
     */
    private Integer sortNumber;

    /**
     * 页面类型：component（组件）或 url（页面路径）
     */
    private String pageType;

    /**
     * 组件名或路径值
     * pageType=component 时，存储组件名（如 RoleMenuDialog）
     * pageType=url 时，存储页面路径（如 /system/role-menu-permission）
     */
    private String pageValue;

    /**
     * SQL语句
     */
    private String sqlText;

    /**
     * API地址
     */
    private String apiUrl;

    /**
     * API请求方式 (GET, POST, PUT, DELETE)
     */
    private String apiMethod;

    /**
     * API请求参数 (JSON格式)
     */
    private String apiParams;

    /**
     * 配置类型：sql（SQL语句）、api（API接口）、page（页面配置）
     * 用于明确标识按钮使用的配置方式，避免通过推断判断
     */
    private String buttonConfigType;

    /**
     * 弹窗页面配置
     * 当 pageType 为 "configPage" 时使用
     * 与 pageType/pageValue 互斥
     */
    private ButtonPageConfigDO pageConfig;
}
