package com.example.wms.modules.system.dto;

import com.example.wms.entity.SysNotification;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 通知响应DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class NotificationResponse extends SysNotification {

    /**
     * 未读数量（用于列表查询时返回）
     */
    private Integer unreadCount;
}
