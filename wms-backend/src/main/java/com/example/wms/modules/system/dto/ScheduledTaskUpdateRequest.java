package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "定时任务更新请求")
public class ScheduledTaskUpdateRequest {

    @NotNull(message = "任务ID不能为空")
    @Schema(description = "任务ID")
    private Long id;

    @Schema(description = "任务名称", example = "清理过期数据")
    private String taskName;

    @Schema(description = "任务分组", example = "CLEANUP")
    private String taskGroup;

    @Schema(description = "Cron表达式", example = "0 0 2 * * ?")
    private String cronExpression;

    @Schema(description = "Spring Bean名称", example = "exportTaskCleanupTask")
    private String beanName;

    @Schema(description = "方法名称", example = "cleanupExpiredExportTasks")
    private String methodName;

    @Schema(description = "方法参数（JSON格式）", example = "[\"param1\", 123]")
    private String methodParams;

    @Schema(description = "任务描述", example = "每天凌晨2点清理过期数据")
    private String description;

    @Schema(description = "是否允许并发：0-否，1-是", example = "0")
    private Integer concurrent;

    @Schema(description = "错失执行策略：SKIP-跳过，EXECUTE-立即执行", example = "EXECUTE")
    private String misfirePolicy;

    @Schema(description = "超时时间（秒），0表示不限制", example = "0")
    private Integer timeout;

    @Schema(description = "失败重试次数", example = "3")
    private Integer retryTimes;

    @Schema(description = "重试间隔（秒）", example = "60")
    private Integer retryInterval;
}
