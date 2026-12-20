package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.common.WmsTables;
import com.example.wms.entity.SysRoleMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 角色菜单关联Mapper接口
 */
@Mapper
public interface RoleMenuMapper extends BaseMapper<SysRoleMenu> {

    /**
     * 根据角色ID查询菜单ID列表
     * @param roleId 角色ID
     * @return 菜单ID列表
     */
    @Select("SELECT menu_id FROM " + WmsTables.ROLE_MENU + " WHERE role_id = #{roleId}")
    List<Long> selectMenuIdsByRoleId(@Param("roleId") Long roleId);

    /**
     * 删除角色的所有菜单关联
     * @param roleId 角色ID
     * @return 删除行数
     */
    @Delete("DELETE FROM " + WmsTables.ROLE_MENU + " WHERE role_id = #{roleId}")
    int deleteByRoleId(@Param("roleId") Long roleId);

    /**
     * 批量插入角色菜单关联
     * @param roleId 角色ID
     * @param menuIds 菜单ID列表
     * @param createBy 创建人
     * @return 插入行数
     */
    default int batchInsert(@Param("roleId") Long roleId, @Param("menuIds") List<Long> menuIds, @Param("createBy") String createBy) {
        if (menuIds == null || menuIds.isEmpty()) {
            return 0;
        }
        for (Long menuId : menuIds) {
            SysRoleMenu roleMenu = new SysRoleMenu();
            roleMenu.setRoleId(roleId);
            roleMenu.setMenuId(menuId);
            roleMenu.setCreateBy(createBy);
            this.insert(roleMenu);
        }
        return menuIds.size();
    }

}
