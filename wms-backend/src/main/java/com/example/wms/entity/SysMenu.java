package com.example.wms.entity;

import com.example.wms.common.WmsTables;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 菜单实体类 - SQL配置菜单
 * 对应表: fts_sys_menu
 */
@Data
@TableName(WmsTables.MENU)
public class SysMenu {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 页面名称
     */
    @TableField("page_name")
    private String pageName;
    private String menuCode;

    /**
     * 菜单图标
     */
    private String icon;

    /**
     * 类型编码
     * MenuType_Menu=菜单页面
     * ButtonType_AddButton=添加按钮
     * ButtonType_EditButton=编辑按钮
     * ButtonType_OperationButton=操作按钮
     * ButtonType_DeleteButton=删除按钮
     * ButtonType_SoftDeleteButton=软删除按钮
     * ButtonType_ExportButton=导出按钮
     * ButtonType_CustomDialog=自定义弹窗按钮
     */
    private String typeCode;

    /**
     * 菜单位置编码
     * MenuPosition_Top=顶部菜单
     * MenuPosition_Sidebar=侧边栏菜单
     */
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
     * internal=内部路由
     * external=外部链接(新窗口打开)
     * iframe=内嵌页面(iframe显示)
     */
    private String linkType;

    /**
     * SQL查询语句
     */
    private String sqlText;

    /**
     * 菜单配置JSON(存储列配置、按钮配置等)
     */
    private String configJson;

    /**
     * 多语言配置JSON
     * 存储菜单名称、列配置、按钮配置等多语言翻译
     */
    @TableField("i18n_json")
    private String i18nJson;

    /**
     * 数据库表名（用于生成按钮SQL）
     */
    @TableField("table_name")
    private String tableName;

    /**
     * 页面类型: simple=简单页面, master_detail=主从表页面, directory=菜单目录, tree_table=树表关联页面
     */
    @TableField("page_type")
    private String pageType;

    /**
     * 状态: 0=禁用, 1=启用
     */
    private Integer status;

    /**
     * 删除标识: 0=未删除, 1=已删除
     */
    @TableLogic
    private Integer deleted;

    /**
     * 创建人
     */
    private String createBy;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private String updateBy;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 备注
     */
    private String remark;

}
