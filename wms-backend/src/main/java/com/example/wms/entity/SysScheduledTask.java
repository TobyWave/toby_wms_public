package com.example.wms.entity;

import com.example.wms.common.WmsTables;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 定时任务配置实体
 */
@Data
@TableName(WmsTables.SCHEDULED_TASK)
public class SysScheduledTask {

    /**
     * 任务ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 任务名称
     */
    private String taskName;

    /**
     * 任务编码（唯一标识）
     */
    private String taskCode;

    /**
     * 任务分组
     */
    private String taskGroup;

    /**
     * Cron表达式
     */
    private String cronExpression;

    /**
     * Spring Bean名称
     */
    private String beanName;

    /**
     * 方法名称
     */
    private String methodName;

    /**
     * 方法参数（JSON格式）
     */
    private String methodParams;

    /**
     * 任务描述
     */
    private String description;

    /**
     * 状态: 0=停止, 1=运行中, 2=暂停
     */
    private Integer status;

    /**
     * 是否允许并发: 0=否, 1=是
     */
    private Integer concurrent;

    /**
     * 错失执行策略: SKIP=跳过, EXECUTE=立即执行
     */
    private String misfirePolicy;

    /**
     * 超时时间（秒），0表示不限制
     */
    private Integer timeout;

    /**
     * 失败重试次数
     */
    private Integer retryTimes;

    /**
     * 重试间隔（秒）
     */
    private Integer retryInterval;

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
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 删除标识: 0=未删除, 1=已删除
     */
    @TableLogic
    private Integer deleted;
}
