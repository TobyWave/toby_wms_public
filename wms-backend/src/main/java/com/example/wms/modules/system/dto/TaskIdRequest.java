package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "任务ID请求")
public class TaskIdRequest {

    @NotNull(message = "任务ID不能为空")
    @Schema(description = "任务ID")
    private Long taskId;
}
