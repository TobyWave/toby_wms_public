package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 通知查询请求DTO
 */
@Data
@Schema(description = "通知查询请求")
public class NotificationQueryRequest {

    @Schema(description = "页码", example = "1")
    @Min(value = 1, message = "页码必须大于0")
    private Integer pageNum = 1;

    @Schema(description = "页大小", example = "20")
    @Min(value = 1, message = "页大小必须大于0")
    private Integer pageSize = 20;

    @Schema(description = "通知类型", example = "system")
    private String type;

    @Schema(description = "只查询未读", example = "false")
    private Boolean unreadOnly = false;

    @Schema(description = "优先级", example = "urgent")
    private String priority;

    @Schema(description = "搜索关键词", example = "库存")
    private String keyword;
}
