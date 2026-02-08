package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.entity.SysScheduledTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * 定时任务配置Mapper
 */
@Mapper
public interface ScheduledTaskMapper extends BaseMapper<SysScheduledTask> {
}
