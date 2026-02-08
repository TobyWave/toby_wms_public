package com.example.wms.modules.system.dto;

import lombok.Data;

/**
 * 导出任务响应
 */
@Data
public class ExportTaskResponse {

    /**
     * 任务ID
     */
    private Long id;

    /**
     * 任务名称
     */
    private String taskName;

    /**
     * 菜单ID
     */
    private Long menuId;

    /**
     * 菜单名称
     */
    private String menuName;

    /**
     * 导出模式: current/selected/all
     */
    private String exportMode;

    /**
     * 总记录数
     */
    private Integer totalCount;

    /**
     * 已导出记录数
     */
    private Integer exportedCount;

    /**
     * 任务状态: pending/processing/completed/failed
     */
    private String status;

    /**
     * 状态描述
     */
    private String statusDesc;

    /**
     * 文件路径
     */
    private String filePath;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 创建时间
     */
    private String createdTime;

    /**
     * 开始时间
     */
    private String startTime;

    /**
     * 结束时间
     */
    private String endTime;

    /**
     * 进度百分比
     */
    private Integer progress;

    /**
     * 下载URL
     */
    private String downloadUrl;
}
