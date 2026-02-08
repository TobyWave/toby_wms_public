package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.entity.SysUserRole;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserRoleMapper extends BaseMapper<SysUserRole> {

    /**
     * 物理删除用户角色关联（绕过@TableLogic软删除）
     * @param userId 用户ID
     * @param roleId 角色ID
     */
    @Delete("DELETE FROM sys_user_role WHERE user_id = #{userId} AND role_id = #{roleId}")
    void physicalDeleteByUserAndRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

}
