package com.example.wms.entity;

import com.example.wms.common.WmsTables;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 接口访问日志实体
 *
 * @author WMS System
 * @since 2026-01-29
 */
@Data
@TableName(WmsTables.API_LOG)
public class SysApiLog {

    /**
     * 日志ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * API名称
     */
    private String apiName;

    /**
     * API路径
     */
    private String apiPath;

    /**
     * 请求方式
     */
    private String requestMethod;

    /**
     * 请求IP
     */
    private String requestIp;

    /**
     * 浏览器类型
     */
    private String requestBrowser;

    /**
     * 操作系统
     */
    private String requestOs;

    /**
     * 请求参数
     */
    private String requestParam;

    /**
     * 响应结果
     */
    private String responseResult;

    /**
     * 响应状态: 0=失败, 1=成功
     */
    private Integer status;

    /**
     * HTTP状态码
     */
    private Integer httpCode;

    /**
     * 消耗时间(毫秒)
     */
    private Long costTime;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 请求时间
     */
    private LocalDateTime requestTime;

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
