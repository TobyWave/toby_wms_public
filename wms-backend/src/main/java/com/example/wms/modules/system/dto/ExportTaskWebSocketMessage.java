package com.example.wms.modules.system.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 导出任务 WebSocket 消息
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExportTaskWebSocketMessage {

    /**
     * 消息类型: task_created, task_completed, task_failed
     */
    private String messageType;

    /**
     * 导出任务数据
     */
    private ExportTaskResponse task;

    /**
     * 未下载任务数量（仅当任务完成时有效）
     */
    private Integer pendingCount;

    /**
     * 额外信息（如错误详情）
     */
    private String message;
}
