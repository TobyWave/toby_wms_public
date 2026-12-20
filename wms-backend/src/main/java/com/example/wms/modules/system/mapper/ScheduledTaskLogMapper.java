package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.entity.SysScheduledTaskLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 定时任务执行日志Mapper
 */
@Mapper
public interface ScheduledTaskLogMapper extends BaseMapper<SysScheduledTaskLog> {
}
