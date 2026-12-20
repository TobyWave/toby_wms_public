package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.entity.SysLanguage;
import org.apache.ibatis.annotations.Mapper;

/**
 * 语言配置 Mapper 接口
 */
@Mapper
public interface LanguageMapper extends BaseMapper<SysLanguage> {
}
