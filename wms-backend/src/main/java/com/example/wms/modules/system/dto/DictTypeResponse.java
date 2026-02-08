package com.example.wms.modules.system.dto;

import com.example.wms.entity.SysDictType;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 数据字典类型响应DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DictTypeResponse extends SysDictType {

    /**
     * 字典项列表
     */
    private List<DictItemResponse> items;
}
