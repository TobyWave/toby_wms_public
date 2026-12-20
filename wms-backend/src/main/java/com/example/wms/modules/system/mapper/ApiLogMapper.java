package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.entity.SysApiLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 接口日志Mapper
 *
 * @author WMS System
 * @since 2026-01-29
 */
@Mapper
public interface ApiLogMapper extends BaseMapper<SysApiLog> {
    // MyBatis Plus 提供了基础的CRUD方法，无需额外编写
}
