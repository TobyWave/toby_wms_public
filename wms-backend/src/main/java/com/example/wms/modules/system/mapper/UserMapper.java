package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.common.WmsTables;
import com.example.wms.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<SysUser> {


    /**
     * 查询所有活跃用户ID
     * @return 用户ID列表
     */
    @Select("SELECT id FROM " + WmsTables.USER + " WHERE deleted = 0 AND status = 1")
    List<Long> selectAllActiveUserIds();

}
