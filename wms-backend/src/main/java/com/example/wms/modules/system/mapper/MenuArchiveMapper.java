package com.example.wms.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wms.common.WmsTables;
import com.example.wms.entity.SysMenuArchive;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 菜单归档Mapper接口
 */
@Mapper
public interface MenuArchiveMapper extends BaseMapper<SysMenuArchive> {

    /**
     * 根据菜单ID查询归档记录（按时间倒序）
     * @param menuId 菜单ID
     * @return 归档记录列表
     */
    @Select("SELECT * FROM " + WmsTables.MENU_ARCHIVE + " WHERE menu_id = #{menuId} ORDER BY archive_time DESC, id DESC")
    List<SysMenuArchive> selectByMenuId(@Param("menuId") Long menuId);
}
