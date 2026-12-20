package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 数据字典类型创建请求DTO
 */
@Data
public class DictTypeCreateRequest {

    /**
     * 字典类型编码
     */
    @NotBlank(message = "字典类型编码不能为空")
    private String dictCode;

    /**
     * 字典类型名称
     */
    @NotBlank(message = "字典类型名称不能为空")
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
