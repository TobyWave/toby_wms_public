package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 通知ID请求DTO
 */
@Data
@Schema(description = "通知ID请求")
public class NotificationIdRequest {

    @Schema(description = "通知ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "通知ID不能为空")
    private Long notificationId;
}
