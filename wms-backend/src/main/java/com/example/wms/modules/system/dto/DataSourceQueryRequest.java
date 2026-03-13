package com.example.wms.modules.system.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 数据源查询请求DTO
 * 用于列数据源的SQL查询
 */
@Data
public class DataSourceQueryRequest {

    /**
     * SQL查询语句
     * 仅允许SELECT查询，返回格式应为: select value_field as value, label_field as label from table
     */
    @NotBlank(message = "SQL查询语句不能为空")
    @Pattern(regexp = "(?i)^\\s*SELECT\\s+.*", message = "仅允许SELECT查询语句")
    private String sql;

}
