package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 通知批量操作结果
 */
@Data
@Schema(description = "通知批量操作结果")
public class NotificationBatchResult {

    @Schema(description = "目标类型")
    private String targetType;

    @Schema(description = "目标ID")
    private Long targetId;

    @Schema(description = "批量ID")
    private Long batchId;

    @Schema(description = "总用户数")
    private Integer totalCount = 0;

    @Schema(description = "成功数量")
    private Integer successCount = 0;

    @Schema(description = "失败数量")
    private Integer failedCount = 0;

    @Schema(description = "失败的用户ID列表")
    private List<Long> failedUserIds = new ArrayList<>();

    @Schema(description = "错误信息")
    private String errorMessage;

    public static NotificationBatchResult success(String targetType, Long targetId, Long batchId, int count) {
        NotificationBatchResult result = new NotificationBatchResult();
        result.setTargetType(targetType);
        result.setTargetId(targetId);
        result.setBatchId(batchId);
        result.setTotalCount(count);
        result.setSuccessCount(count);
        result.setFailedCount(0);
        return result;
    }

    public static NotificationBatchResult failure(String targetType, Long targetId, String errorMessage) {
        NotificationBatchResult result = new NotificationBatchResult();
        result.setTargetType(targetType);
        result.setTargetId(targetId);
        result.setErrorMessage(errorMessage);
        return result;
    }

    public void addFailedUser(Long userId) {
        failedUserIds.add(userId);
        failedCount++;
    }
}
