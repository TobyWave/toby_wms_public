package com.example.wms.modules.system.dto;

import com.example.wms.enums.NotificationTargetType;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 统一通知创建请求DTO（支持多种目标类型）
 */
@Data
@Schema(description = "统一通知创建请求")
public class NotificationTargetRequest {

    @Schema(description = "目标类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "ROLE")
    @NotNull(message = "目标类型不能为空")
    private NotificationTargetType targetType;

    @Schema(description = "目标ID（当targetType=ROLE时为角色ID）", example = "2")
    private String targetId;

    @Schema(description = "通知类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "system")
    @NotBlank(message = "通知类型不能为空")
    private String type;

    @Schema(description = "通知标题", requiredMode = Schema.RequiredMode.REQUIRED, example = "系统维护通知")
    @NotBlank(message = "通知标题不能为空")
    private String title;

    @Schema(description = "标题参数（JSON字符串）")
    private String titleParams;

    @Schema(description = "通知内容", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "通知内容不能为空")
    private String content;

    @Schema(description = "内容参数（JSON字符串）")
    private String contentParams;

    @Schema(description = "跳转链接", example = "/system/maintenance")
    private String link;

    @Schema(description = "链接文本（i18n key）", example = "notification.viewDetails")
    private String linkText;

    @Schema(description = "链接类型: menu-菜单项ID, custom-自定义URL", example = "custom")
    private String linkType = "custom";

    @Schema(description = "打开方式: current-当前标签页, new-新标签页", example = "current")
    private String linkTarget = "current";

    @Schema(description = "菜单ID（当linkType=menu时使用）")
    private String menuId;

    @Schema(description = "优先级", example = "high")
    private String priority = "normal";

    @Schema(description = "分类", example = "actionable")
    private String category = "informational";

    @Schema(description = "额外数据（JSON字符串）")
    private String data;
}
