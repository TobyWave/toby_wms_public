package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.entity.SysDictType;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据字典类型Mapper
 */
@Mapper
public interface DictTypeMapper extends BaseMapper<SysDictType> {
}
