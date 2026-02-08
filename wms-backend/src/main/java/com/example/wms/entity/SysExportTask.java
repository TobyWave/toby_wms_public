package com.example.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 导出任务实体
 */
@Data
@TableName("sys_export_task")
public class SysExportTask {

    /**
     * 任务ID
     */
    @TableId(type = IdType.ASSIGN_ID)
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
     * 导出模式: current/selected/all
     */
    private String exportMode;

    /**
     * 是否包含从表
     */
    private Integer includeDetail;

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
     * 导出文件路径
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
    private LocalDateTime createdTime;

    /**
     * 开始时间
     */
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    private LocalDateTime endTime;

    /**
     * 是否已下载: 0-未下载, 1-已下载
     */
    private Integer downloaded;
}
