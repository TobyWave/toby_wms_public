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
@Schema(description = "定时任务执行日志响应")
public class ScheduledTaskLogResponse {

    @Schema(description = "日志ID")
    private Long id;

    @Schema(description = "任务ID")
    private Long taskId;

    @Schema(description = "任务名称")
    private String taskName;

    @Schema(description = "任务编码")
    private String taskCode;

    @Schema(description = "执行时间")
    private LocalDateTime executeTime;

    @Schema(description = "开始时间")
    private LocalDateTime startTime;

    @Schema(description = "结束时间")
    private LocalDateTime endTime;

    @Schema(description = "执行耗时（毫秒）")
    private Long duration;

    @Schema(description = "执行状态：SUCCESS-成功，FAILED-失败，RUNNING-执行中")
    private String status;

    @Schema(description = "执行结果信息")
    private String resultMessage;

    @Schema(description = "异常堆栈信息")
    private String exceptionInfo;
}
