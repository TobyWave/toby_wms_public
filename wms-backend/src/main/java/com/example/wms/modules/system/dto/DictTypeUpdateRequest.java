package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 数据字典类型更新请求DTO
 */
@Data
public class DictTypeUpdateRequest {

    /**
     * 字典类型ID
     */
    @NotNull(message = "字典类型ID不能为空")
    private Long id;

    /**
     * 字典类型编码
     */
    private String dictCode;

    /**
     * 字典类型名称
     */
    private String dictName;

    /**
     * 描述
     */
    private String description;

    /**
     * 状态: 0=禁用, 1=启用
     */
    private Integer status;

    /**
     * 排序号
     */
    private Integer sortNumber;
}
