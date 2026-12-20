package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "定时任务查询请求")
public class ScheduledTaskQueryRequest {

    @Schema(description = "任务名称（模糊查询）")
    private String taskName;

    @Schema(description = "任务编码（模糊查询）")
    private String taskCode;

    @Schema(description = "任务分组")
    private String taskGroup;

    @Schema(description = "状态：0-停止，1-运行中，2-暂停")
    private Integer status;

    @Schema(description = "页码", example = "1")
    private Integer pageNum = 1;

    @Schema(description = "每页大小", example = "10")
    private Integer pageSize = 10;
}
