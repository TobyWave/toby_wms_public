package com.example.wms.entity;

import com.example.wms.common.WmsTables;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 菜单配置归档实体类
 * 对应表: fts_sys_menu_archive
 */
@Data
@TableName(WmsTables.MENU_ARCHIVE)
public class SysMenuArchive {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 菜单ID
     */
    private Long menuId;

    /**
     * 页面名称
     */
    @TableField("page_name")
    private String pageName;

    /**
     * 菜单图标
     */
    private String icon;

    /**
     * 类型编码
     */
    private String typeCode;

    /**
     * 菜单位置编码
     */
    @TableField("menu_position_code")
    private String menuPositionCode;

    /**
     * 排序号
     */
    private Integer sortNumber;

    /**
     * 父菜单ID
     */
    private Long parentId;

    /**
     * 菜单地址/路由路径
     */
    private String url;

    /**
     * 链接类型
     */
    private String linkType;

    /**
     * SQL查询语句
     */
    private String sqlText;

    /**
     * 菜单配置JSON
     */
    @TableField("config_json")
    private String configJson;

    /**
     * 多语言配置JSON
     */
    @TableField("i18n_json")
    private String i18nJson;

    /**
     * 数据库表名
     */
    @TableField("table_name")
    private String tableName;

    /**
     * 页面类型
     */
    @TableField("page_type")
    private String pageType;

    /**
     * 状态
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 变更说明
     */
    @TableField("change_description")
    private String changeDescription;

    /**
     * 归档时间
     */
    @TableField("archive_time")
    private LocalDateTime archiveTime;

    /**
     * 归档人
     */
    @TableField("archive_by")
    private String archiveBy;

    /**
     * 原创建人
     */
    private String createBy;

    /**
     * 原创建时间
     */
    private LocalDateTime createTime;

    /**
     * 原更新人
     */
    private String updateBy;

    /**
     * 原更新时间
     */
    private LocalDateTime updateTime;
}
