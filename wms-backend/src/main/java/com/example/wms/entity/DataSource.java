package com.example.wms.entity;

import com.example.wms.common.WmsTables;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据源配置实体（通用）
 */
@Data
@TableName(WmsTables.DATA_SOURCE)
public class DataSource implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 数据源名称
     */
    private String name;

    /**
     * 数据源类型: api=API接口, websocket=WebSocket, static=静态数据, sql=只读查询
     */
    private String type;

    private String sourceCode;
    private Long accessMenuId;
    private String sqlText;

    /**
     * API地址或WebSocket地址
     */
    private String url;

    /**
     * HTTP方法: GET, POST, PUT, DELETE
     */
    private String method;

    /**
     * 请求头
     */
    private String headers;

    /**
     * 请求参数
     */
    private String params;

    /**
     * 刷新间隔（秒）
     */
    private Integer refreshInterval;

    /**
     * 静态数据
     */
    private String staticData;

    /**
     * 是否启用: 0=禁用, 1=启用
     */
    private Integer isActive;

    /**
     * 创建人
     */
    @TableField(fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    @TableField(fill = FieldFill.UPDATE)
    private String updateBy;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.UPDATE)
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
