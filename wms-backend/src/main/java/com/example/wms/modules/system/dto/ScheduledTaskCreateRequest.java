package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "定时任务创建请求")
public class ScheduledTaskCreateRequest {

    @NotBlank(message = "任务名称不能为空")
    @Schema(description = "任务名称", example = "清理过期数据")
    private String taskName;

    @NotBlank(message = "任务编码不能为空")
    @Schema(description = "任务编码", example = "CLEANUP_EXPIRED_DATA")
    private String taskCode;

    @Schema(description = "任务分组", example = "DEFAULT")
    private String taskGroup = "DEFAULT";

    @NotBlank(message = "Cron表达式不能为空")
    @Schema(description = "Cron表达式", example = "0 0 2 * * ?")
    private String cronExpression;

    @NotBlank(message = "Bean名称不能为空")
    @Schema(description = "Spring Bean名称", example = "exportTaskCleanupTask")
    private String beanName;

    @NotBlank(message = "方法名称不能为空")
    @Schema(description = "方法名称", example = "cleanupExpiredExportTasks")
    private String methodName;

    @Schema(description = "方法参数（JSON格式）", example = "[\"param1\", 123]")
    private String methodParams;

    @Schema(description = "任务描述", example = "每天凌晨2点清理过期数据")
    private String description;

    @Schema(description = "是否允许并发：0-否，1-是", example = "0")
    private Integer concurrent = 0;

    @Schema(description = "错失执行策略：SKIP-跳过，EXECUTE-立即执行", example = "EXECUTE")
    private String misfirePolicy = "EXECUTE";

    @Schema(description = "超时时间（秒），0表示不限制", example = "0")
    private Integer timeout = 0;

    @Schema(description = "失败重试次数", example = "3")
    private Integer retryTimes = 0;

    @Schema(description = "重试间隔（秒）", example = "60")
    private Integer retryInterval = 0;
}
