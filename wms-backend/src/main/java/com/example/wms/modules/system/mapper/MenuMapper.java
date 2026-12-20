package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.common.WmsTables;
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

    @Select("SELECT * FROM " + WmsTables.MENU + " WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    SysMenu lockForPublish(@Param("id") Long id);

    @Select("SELECT EXISTS (SELECT 1 FROM " + WmsTables.MENU + " m " +
            "JOIN " + WmsTables.ROLE_MENU + " rm ON rm.menu_id = m.id " +
            "JOIN " + WmsTables.ROLE + " r ON r.id = rm.role_id " +
            "JOIN " + WmsTables.USER_ROLE + " ur ON ur.role_id = r.id " +
            "WHERE ur.user_id = #{userId} AND m.menu_code = #{code} AND m.type_code = 'MenuType_Menu' " +
            "AND ur.status = 1 AND ur.deleted = 0 AND r.status = 1 AND r.deleted = 0 " +
            "AND rm.status = 1 AND rm.deleted = 0 AND m.status = 1 AND m.deleted = 0)")
    boolean hasMenuGrant(@Param("userId") Long userId, @Param("code") String code);

    // 包含已逻辑删除的菜单，防止历史链接指向其他页面。
    @Select("SELECT id FROM " + WmsTables.MENU + " WHERE menu_code = #{code}")
    Long findCodeOwner(@Param("code") String code);

    /**
     * 根据用户ID查询用户的菜单列表
     * @param userId 用户ID
     * @return 菜单列表
     */
    @Select("SELECT DISTINCT me.* FROM " + WmsTables.MENU + " me " +
            "INNER JOIN " + WmsTables.ROLE_MENU + " rme ON me.id = rme.menu_id " +
            "INNER JOIN " + WmsTables.USER_ROLE + " ur ON rme.role_id = ur.role_id " +
            "WHERE ur.user_id = #{userId} " +
            "AND ur.deleted = 0 AND ur.status = 1 AND rme.deleted = 0 AND rme.status = 1 " +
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
    @Select("SELECT menu_id FROM " + WmsTables.ROLE_MENU + " WHERE role_id = #{roleId}")
    List<Long> selectMenuIdsByRoleId(@Param("roleId") Long roleId);

    /**
     * 查询所有菜单（用于菜单管理）
     * @return 菜单列表
     */
    @Select("SELECT * FROM " + WmsTables.MENU + " WHERE deleted = 0 ORDER BY parent_id, sort_number")
    List<SysMenu> selectAllMenus();

    /**
     * 根据父菜单ID查询子菜单
     * @param parentId 父菜单ID
     * @return 子菜单列表
     */
    @Select("SELECT * FROM " + WmsTables.MENU + " WHERE parent_id = #{parentId} AND deleted = 0 ORDER BY sort_number")
    List<SysMenu> selectMenusByParentId(@Param("parentId") Long parentId);

}
