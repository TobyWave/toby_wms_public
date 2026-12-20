package com.example.wms.entity;

import com.example.wms.common.WmsTables;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 首页配置实体
 */
@Data
@TableName(WmsTables.DASHBOARD_CONFIG)
public class DashboardConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 配置名称
     */
    private String configName;

    /**
     * 配置类型: blank=空白页面, background=背景图片, dashboard=大屏模式
     */
    private String configType;

    /**
     * 背景图片URL
     */
    private String backgroundImage;

    /**
     * 布局配置
     */
    private String layoutConfig;

    /**
     * 图表配置
     */
    private String chartConfig;

    /**
     * 主题配置
     */
    private String themeConfig;

    /**
     * 是否为默认配置: 0=否, 1=是
     */
    private Integer isDefault;

    /**
     * 是否启用: 0=禁用, 1=启用
     */
    private Integer isActive;

    /**
     * 创建人
     */
    private String createBy;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private String updateBy;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 备注
     */
    private String remark;

    /**
     * 删除标识: 0=未删除, 1=已删除
     */
    @TableLogic
    private Integer deleted;
}
