package com.example.wms.modules.system.dto;

import com.example.wms.entity.SysDictItem;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 数据字典项响应DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DictItemResponse extends SysDictItem {
}
