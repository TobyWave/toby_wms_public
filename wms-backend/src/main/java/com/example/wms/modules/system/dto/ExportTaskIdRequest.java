package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 导出任务ID请求
 */
@Data
public class ExportTaskIdRequest {

    /**
     * 任务ID
     */
    @NotNull(message = "任务ID不能为空")
    private Long taskId;
}
