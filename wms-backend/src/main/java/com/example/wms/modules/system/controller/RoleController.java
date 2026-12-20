package com.example.wms.modules.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wms.annotation.Log;
import com.example.wms.annotation.Log.BusinessType;
import com.example.wms.common.Result;
import com.example.wms.common.WmsTables;
import com.example.wms.entity.SysRoleMenu;
import com.example.wms.entity.SysRoleButton;
import com.example.wms.modules.system.dto.AssignMenuRequest;
import com.example.wms.modules.system.dto.MenuTreeResponse;
import com.example.wms.modules.system.dto.PageResponse;
import com.example.wms.modules.system.dto.RoleCreateRequest;
import com.example.wms.modules.system.dto.RoleQueryRequest;
import com.example.wms.modules.system.dto.RoleResponse;
import com.example.wms.modules.system.dto.RoleUpdateRequest;
import com.example.wms.modules.system.dto.RoleIdRequest;
import com.example.wms.modules.system.dto.RoleMenuTreeRequest;
import com.example.wms.modules.system.mapper.RoleMenuMapper;
import com.example.wms.modules.system.mapper.RoleButtonMapper;
import com.example.wms.modules.system.service.RoleService;
import com.example.wms.modules.system.service.MenuService;
import com.example.wms.security.AuthExpressions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Tag(name = "角色管理", description = "角色管理接口")
@RestController
@RequestMapping("/api/sys/role")
@SecurityRequirement(name = "Bearer")
@PreAuthorize(AuthExpressions.ROLE)
public class RoleController {

    @Autowired
    private RoleService roleService;

    @Autowired
    private RoleMenuMapper roleMenuMapper;

    @Autowired
    private RoleButtonMapper roleButtonMapper;

    @Autowired
    private MenuService menuService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Operation(summary = "分页查询角色列表")
    @GetMapping("/list")
    @PreAuthorize(AuthExpressions.ROLE + " or " + AuthExpressions.USER)
    public Result<PageResponse<RoleResponse>> getRoleList(RoleQueryRequest request) {
        PageResponse<RoleResponse> response = roleService.getRoleList(request);
        return Result.success(response);
    }

    @Operation(summary = "根据ID获取角色详情")
    @PostMapping("/get-by-id")
    public Result<RoleResponse> getRoleById(@Valid @RequestBody RoleIdRequest request) {
        RoleResponse response = roleService.getRoleById(request.getRoleId());
        return Result.success(response);
    }

    @Operation(summary = "新增角色")
    @PostMapping
    @Log(module = "角色管理", businessType = BusinessType.INSERT, description = "新增角色")
    public Result<RoleResponse> createRole(@Valid @RequestBody RoleCreateRequest request) {
        RoleResponse response = roleService.createRole(request);
        return Result.success(response);
    }

    @Operation(summary = "修改角色")
    @PutMapping
    @Log(module = "角色管理", businessType = BusinessType.UPDATE, description = "修改角色")
    public Result<RoleResponse> updateRole(@Valid @RequestBody RoleUpdateRequest request) {
        RoleResponse response = roleService.updateRole(request);
        return Result.success(response);
    }

    @Operation(summary = "删除角色")
    @PostMapping("/delete")
    @Log(module = "角色管理", businessType = BusinessType.DELETE, description = "删除角色")
    public Result<Void> deleteRole(@Valid @RequestBody RoleIdRequest request) {
        roleService.deleteRole(request.getRoleId());
        return Result.success();
    }

    @Operation(summary = "分配菜单和按钮权限给角色")
    @PostMapping("/assign-menus")
    @Transactional
    @Log(module = "角色管理", businessType = BusinessType.GRANT, description = "分配菜单和按钮权限")
    public Result<Void> assignMenus(@Valid @RequestBody AssignMenuRequest request) {
        // 删除原有的菜单权限
        jdbcTemplate.update("DELETE FROM " + WmsTables.ROLE_MENU + " WHERE role_id = ?", request.getRoleId());

        // 批量插入新的菜单权限
        if (request.getMenuIds() != null && !request.getMenuIds().isEmpty()) {
            List<Long> uniqueMenuIds = request.getMenuIds().stream().distinct().toList();
            for (Long menuId : uniqueMenuIds) {
                SysRoleMenu roleMenu = new SysRoleMenu();
                roleMenu.setRoleId(request.getRoleId());
                roleMenu.setMenuId(menuId);
                roleMenuMapper.insert(roleMenu);
            }
        }

        // 删除原有的按钮权限
        jdbcTemplate.update("DELETE FROM " + WmsTables.ROLE_BUTTON + " WHERE role_id = ?", request.getRoleId());

        // 批量插入新的按钮权限
        if (request.getButtonIds() != null && !request.getButtonIds().isEmpty()) {
            List<Long> uniqueButtonIds = request.getButtonIds().stream().distinct().toList();
            for (Long buttonId : uniqueButtonIds) {
                SysRoleButton roleButton = new SysRoleButton();
                roleButton.setRoleId(request.getRoleId());
                roleButton.setButtonId(buttonId);
                roleButtonMapper.insert(roleButton);
            }
        }

        return Result.success();
    }

    @Operation(summary = "获取角色的菜单ID列表")
    @PostMapping("/menu-ids")
    public Result<List<Long>> getRoleMenuIds(@Valid @RequestBody RoleIdRequest request) {
        LambdaQueryWrapper<SysRoleMenu> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysRoleMenu::getRoleId, request.getRoleId());
        List<SysRoleMenu> roleMenus = roleMenuMapper.selectList(queryWrapper);
        List<Long> menuIds = new ArrayList<>();
        for (SysRoleMenu roleMenu : roleMenus) {
            menuIds.add(roleMenu.getMenuId());
        }
        return Result.success(menuIds);
    }

    @Operation(summary = "获取角色的菜单和按钮权限树")
    @PostMapping("/menu-tree")
    public Result<List<MenuTreeResponse>> getRoleMenuTree(@Valid @RequestBody RoleMenuTreeRequest request) {
        // 获取角色的菜单ID列表
        LambdaQueryWrapper<SysRoleMenu> menuWrapper = new LambdaQueryWrapper<>();
        menuWrapper.eq(SysRoleMenu::getRoleId, request.getRoleId());
        List<SysRoleMenu> roleMenus = roleMenuMapper.selectList(menuWrapper);

        Set<Long> menuIdSet = new HashSet<>();
        for (SysRoleMenu roleMenu : roleMenus) {
            menuIdSet.add(roleMenu.getMenuId());
        }

        // 获取角色的按钮ID列表
        LambdaQueryWrapper<SysRoleButton> buttonWrapper = new LambdaQueryWrapper<>();
        buttonWrapper.eq(SysRoleButton::getRoleId, request.getRoleId());
        List<SysRoleButton> roleButtons = roleButtonMapper.selectList(buttonWrapper);

        Set<Long> allSelectedIds = new HashSet<>(menuIdSet);
        for (SysRoleButton roleButton : roleButtons) {
            allSelectedIds.add(roleButton.getButtonId());
        }

        // 获取所有菜单树，并标记已选中的菜单和按钮
        List<MenuTreeResponse> tree = menuService.getAllMenuPermissionTree(new ArrayList<>(allSelectedIds), request.getLocale());
        return Result.success(tree);
    }
}
