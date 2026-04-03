package com.example.wms.modules.system.dto.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

/**
 * 存储过程参数配置
 * 用于配置存储过程的输入输出参数
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProcedureParamConfigDO {

    /**
     * 参数名
     * 存储过程定义的参数名称，如 p_user_id, p_status
     */
    private String name;

    /**
     * 参数类型: IN, OUT, INOUT
     * IN - 输入参数
     * OUT - 输出参数
     * INOUT - 输入输出参数
     */
    private String type;

    /**
     * 数据类型: VARCHAR, INT, BIGINT, DATETIME, DECIMAL, DATE, TIME 等
     * 对应MySQL的数据类型
     */
    private String dataType;

    /**
     * 参数值（支持占位符 #{fieldName}）
     * 仅IN/INOUT参数使用，用于指定参数值的来源
     * 例如: #{id}, #{name}, #{status}
     */
    private String value;

    /**
     * 输出参数的返回字段名（仅OUT/INOUT使用）
     * 如果为空则使用参数名作为返回字段名
     * 用于将OUT参数的值映射到返回结果的字段名
     */
    private String outField;

    /**
     * 数据类型长度（可选）
     * 如 VARCHAR(255) 中的 255
     */
    private Integer length;

    /**
     * 小数位数（可选）
     * DECIMAL类型使用，如 DECIMAL(10,2) 中的 2
     */
    private Integer scale;
}
