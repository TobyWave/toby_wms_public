package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.entity.SysDictItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据字典项Mapper
 */
@Mapper
public interface DictItemMapper extends BaseMapper<SysDictItem> {
}
