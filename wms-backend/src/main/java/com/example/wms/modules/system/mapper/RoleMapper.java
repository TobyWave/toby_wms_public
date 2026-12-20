package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.common.WmsTables;
import com.example.wms.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface RoleMapper extends BaseMapper<SysRole> {

    @Select("SELECT r.code FROM " + WmsTables.USER_ROLE + " ur " +
            "INNER JOIN " + WmsTables.ROLE + " r ON ur.role_id = r.id " +
            "WHERE ur.user_id = #{userId} " +
            "AND ur.deleted = 0 AND ur.status = 1 " +
            "AND r.deleted = 0 AND r.status = 1")
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);
}
