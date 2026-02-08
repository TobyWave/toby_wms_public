package com.example.wms.modules.system.dto;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

/**
 * 导出任务查询请求
 */
@Data
public class ExportTaskQueryRequest {

    /**
     * 页码
     */
    private Integer pageNum = 1;

    /**
     * 每页大小
     */
    private Integer pageSize = 20;

    /**
     * 任务状态
     */
    private String status;

    /**
     * 任务名称（模糊查询）
     */
    private String taskName;
}
