package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 数据字典项创建请求DTO
 */
@Data
public class DictItemCreateRequest {

    /**
     * 字典类型ID
     */
    @NotNull(message = "字典类型ID不能为空")
    private Long dictTypeId;

    /**
     * 字典项编码
     */
    @NotBlank(message = "字典项编码不能为空")
    private String itemCode;

    /**
     * 字典项名称
     */
    @NotBlank(message = "字典项名称不能为空")
    private String itemName;

    /**
     * 字典项值
     */
    @NotBlank(message = "字典项值不能为空")
    private String itemValue;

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
