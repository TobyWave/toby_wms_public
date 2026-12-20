package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.common.WmsTables;
import com.example.wms.entity.SysUserRole;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserRoleMapper extends BaseMapper<SysUserRole> {

    /**
     * 物理删除用户角色关联（绕过@TableLogic软删除）
     * @param userId 用户ID
     * @param roleId 角色ID
     */
    @Delete("DELETE FROM " + WmsTables.USER_ROLE + " WHERE user_id = #{userId} AND role_id = #{roleId}")
    void physicalDeleteByUserAndRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    /**
     * 查询角色下的所有有效用户ID
     * @param roleId 角色ID
     * @return 用户ID列表
     */
    @Select("SELECT DISTINCT ur.user_id " +
            "FROM " + WmsTables.USER_ROLE + " ur " +
            "INNER JOIN " + WmsTables.USER + " u ON ur.user_id = u.id " +
            "WHERE ur.role_id = #{roleId} " +
            "  AND ur.deleted = 0 " +
            "  AND ur.status = 1 " +
            "  AND u.deleted = 0 " +
            "  AND u.status = 1")
    List<Long> selectActiveUserIdsByRoleId(@Param("roleId") Long roleId);

}
