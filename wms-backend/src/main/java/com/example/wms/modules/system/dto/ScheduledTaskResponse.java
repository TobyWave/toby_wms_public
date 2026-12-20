package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "定时任务响应")
public class ScheduledTaskResponse {

    @Schema(description = "任务ID")
    private Long id;

    @Schema(description = "任务名称")
    private String taskName;

    @Schema(description = "任务编码")
    private String taskCode;

    @Schema(description = "任务分组")
    private String taskGroup;

    @Schema(description = "Cron表达式")
    private String cronExpression;

    @Schema(description = "Spring Bean名称")
    private String beanName;

    @Schema(description = "方法名称")
    private String methodName;

    @Schema(description = "方法参数（JSON格式）")
    private String methodParams;

    @Schema(description = "任务描述")
    private String description;

    @Schema(description = "状态：0-停止，1-运行中，2-暂停")
    private Integer status;

    @Schema(description = "是否允许并发：0-否，1-是")
    private Integer concurrent;

    @Schema(description = "错失执行策略：SKIP-跳过，EXECUTE-立即执行")
    private String misfirePolicy;

    @Schema(description = "超时时间（秒）")
    private Integer timeout;

    @Schema(description = "失败重试次数")
    private Integer retryTimes;

    @Schema(description = "重试间隔（秒）")
    private Integer retryInterval;

    @Schema(description = "创建人")
    private String createBy;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新人")
    private String updateBy;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

    @Schema(description = "下次执行时间")
    private LocalDateTime nextExecutionTime;
}
