package com.example.wms.entity;

import com.example.wms.common.WmsTables;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志实体
 *
 * @author WMS System
 * @since 2026-01-29
 */
@Data
@TableName(WmsTables.OPER_LOG)
public class SysOperLog {

    /**
     * 日志ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 模块名称
     */
    private String module;
    private String operationName;
    private String operationTarget;
    private String beforeData;
    private String afterData;

    /**
     * 业务类型（INSERT/UPDATE/DELETE/QUERY/EXPORT等）
     */
    private String businessType;

    /**
     * 方法名称
     */
    private String method;

    /**
     * 请求方式
     */
    private String requestMethod;

    /**
     * 请求URL
     */
    private String operUrl;

    /**
     * 主机地址
     */
    private String operIp;

    /**
     * 操作地点
     */
    private String operLocation;

    /**
     * 请求参数
     */
    private String operParam;

    /**
     * 返回参数
     */
    private String jsonResult;

    /**
     * 操作状态: 0=失败, 1=成功
     */
    private Integer status;

    /**
     * 错误消息
     */
    private String errorMsg;

    /**
     * 消耗时间(毫秒)
     */
    private Long costTime;

    /**
     * 操作时间
     */
    private LocalDateTime operTime;

    /**
     * 操作用户ID
     */
    private Long operUserId;

    /**
     * 操作用户名称
     */
    private String operUsername;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 创建人
     */
    @TableField(fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 更新人
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 删除标识: 0=未删除, 1=已删除
     */
    @TableLogic
    private Integer deleted;
}
