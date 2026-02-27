package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "任务ID列表请求（批量操作）")
public class TaskIdsRequest {

    @NotEmpty(message = "任务ID列表不能为空")
    @Schema(description = "任务ID列表")
    private List<Long> taskIdList;
}
