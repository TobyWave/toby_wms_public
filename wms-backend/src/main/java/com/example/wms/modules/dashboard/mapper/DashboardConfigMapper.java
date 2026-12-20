package com.example.wms.modules.dashboard.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.entity.DashboardConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 首页配置Mapper
 */
@Mapper
public interface DashboardConfigMapper extends BaseMapper<DashboardConfig> {

    /**
     * 取消所有默认配置标记
     */
    void clearDefaultConfig();
}
