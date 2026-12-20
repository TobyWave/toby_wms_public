package com.example.wms.entity;

import com.example.wms.common.WmsTables;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 按钮权限实体类
 * 对应表: fts_sys_button
 */
@Data
@TableName(WmsTables.BUTTON)
public class SysButton {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 所属菜单ID
     */
    private Long menuId;

    /**
     * 父按钮ID（用于弹窗子按钮与弹窗从表按钮归属区分）
     */
    private Long parentButtonId;

    /**
     * 按钮编码（如：ButtonType_AddButton）
     */
    private String buttonCode;

    /**
     * 按钮名称
     */
    private String buttonName;

    /**
     * 按钮类型（main=主表按钮,detail=从表按钮,dialog=弹窗按钮）
     */
    private String buttonType;

    /**
     * 从表索引（从表按钮或弹窗从表按钮使用）
     */
    private Integer detailTableIndex;

    /**
     * 图标
     */
    private String icon;

    /**
     * 排序号
     */
    private Integer sortNumber;

    /**
     * 状态: 0=禁用, 1=启用
     */
    private Integer status;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 备注
     */
    private String remark;

}
