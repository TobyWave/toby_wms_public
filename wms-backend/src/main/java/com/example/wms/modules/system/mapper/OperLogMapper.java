package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.entity.SysOperLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作日志Mapper
 *
 * @author WMS System
 * @since 2026-01-29
 */
@Mapper
public interface OperLogMapper extends BaseMapper<SysOperLog> {
    // MyBatis Plus 提供了基础的CRUD方法，无需额外编写
}
