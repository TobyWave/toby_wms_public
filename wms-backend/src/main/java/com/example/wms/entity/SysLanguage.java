package com.example.wms.entity;

import com.example.wms.common.WmsTables;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 语言配置实体类
 * 用于系统的多语言配置管理
 */
@Data
@TableName(WmsTables.LANGUAGE)
public class SysLanguage {

    /**
     * 语言ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 语言代码
     * 如: zh-CN, en-US, th-TH
     */
    private String code;

    /**
     * 语言名称
     * 如: 简体中文, English, 泰语
     */
    private String name;

    /**
     * 本地语言名称
     * 如: 简体中文, English, ภาษาไทย
     */
    private String nativeName;

    /**
     * 国旗图标 emoji
     * 如: 🇨🇳, 🇺🇸, 🇹🇭
     */
    private String icon;

    /**
     * 是否默认语言
     */
    @TableField("is_default")
    private Boolean isDefault;

    /**
     * 排序号
     */
    @TableField("sort_number")
    private Integer sortNumber;

    /**
     * 状态
     * 0=禁用, 1=启用
     */
    private Integer status;

    /**
     * 删除标识
     * 0=未删除, 1=已删除
     */
    @TableLogic
    @TableField("deleted")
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
