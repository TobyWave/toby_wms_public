package com.example.wms.modules.dashboard.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.entity.DataSource;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据源配置Mapper（通用）
 */
@Mapper
public interface DataSourceMapper extends BaseMapper<DataSource> {
}
