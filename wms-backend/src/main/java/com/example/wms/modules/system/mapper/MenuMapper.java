package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 菜单Mapper接口
 */
@Mapper
public interface MenuMapper extends BaseMapper<SysMenu> {

    /**
     * 根据用户ID查询用户的菜单列表
     * @param userId 用户ID
     * @return 菜单列表
     */
    @Select("SELECT DISTINCT me.* FROM sys_menu me " +
            "INNER JOIN sys_role_menu rme ON me.id = rme.menu_id " +
            "INNER JOIN sys_user_role ur ON rme.role_id = ur.role_id " +
            "WHERE ur.user_id = #{userId} " +
            "AND me.deleted = 0 " +
            "AND me.status = 1 " +
            "AND me.type_code = 'MenuType_Menu' " +
            "ORDER BY me.parent_id, me.sort_number")
    List<SysMenu> selectMenusByUserId(@Param("userId") Long userId);

    /**
     * 根据角色ID查询菜单ID列表
     * @param roleId 角色ID
     * @return 菜单ID列表
     */
    @Select("SELECT menu_id FROM sys_role_menu WHERE role_id = #{roleId}")
    List<Long> selectMenuIdsByRoleId(@Param("roleId") Long roleId);

    /**
     * 查询所有菜单（用于菜单管理）
     * @return 菜单列表
     */
    @Select("SELECT * FROM sys_menu WHERE deleted = 0 ORDER BY parent_id, sort_number")
    List<SysMenu> selectAllMenus();

    /**
     * 根据父菜单ID查询子菜单
     * @param parentId 父菜单ID
     * @return 子菜单列表
     */
    @Select("SELECT * FROM sys_menu WHERE parent_id = #{parentId} AND deleted = 0 ORDER BY sort_number")
    List<SysMenu> selectMenusByParentId(@Param("parentId") Long parentId);

}
