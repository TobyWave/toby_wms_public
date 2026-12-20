package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建通知请求DTO（内部使用，用于系统创建通知）
 */
@Data
@Schema(description = "创建通知请求")
public class NotificationCreateRequest {

    @Schema(description = "用户ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @Schema(description = "通知类型", requiredMode = Schema.RequiredMode.REQUIRED, example = "system")
    @NotBlank(message = "通知类型不能为空")
    private String type;

    @Schema(description = "通知标题", requiredMode = Schema.RequiredMode.REQUIRED, example = "系统通知")
    @NotBlank(message = "通知标题不能为空")
    private String title;

    @Schema(description = "标题参数（JSON字符串）", example = "{\"department\": \"示例部门\"}")
    private String titleParams;

    @Schema(description = "通知内容", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "通知内容不能为空")
    private String content;

    @Schema(description = "内容参数（JSON字符串）", example = "{\"capacity\": 90}")
    private String contentParams;

    @Schema(description = "跳转链接", example = "/dashboard")
    private String link;

    @Schema(description = "链接文本（i18n key）", example = "notification.viewDetails")
    private String linkText;

    @Schema(description = "链接类型: menu-菜单项ID, custom-自定义URL", example = "custom")
    private String linkType = "custom";

    @Schema(description = "打开方式: current-当前标签页, new-新标签页", example = "current")
    private String linkTarget = "current";

    @Schema(description = "菜单ID（当linkType=menu时使用）")
    private Long menuId;

    @Schema(description = "优先级", example = "normal")
    private String priority = "normal";

    @Schema(description = "分类", example = "informational")
    private String category = "informational";

    @Schema(description = "额外数据（JSON字符串）")
    private String data;
}
