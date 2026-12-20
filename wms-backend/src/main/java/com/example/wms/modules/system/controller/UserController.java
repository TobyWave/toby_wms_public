package com.example.wms.modules.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wms.annotation.Log;
import com.example.wms.annotation.Log.BusinessType;
import com.example.wms.common.Result;
import com.example.wms.entity.SysUserRole;
import com.example.wms.modules.system.dto.PageResponse;
import com.example.wms.modules.system.dto.UserCreateRequest;
import com.example.wms.modules.system.dto.UserQueryRequest;
import com.example.wms.modules.system.dto.UserResponse;
import com.example.wms.modules.system.dto.UserUpdateRequest;
import com.example.wms.modules.system.dto.AssignRolesRequest;
import com.example.wms.modules.system.dto.UserIdRequest;
import com.example.wms.modules.system.dto.ResetPasswordRequest;
import com.example.wms.modules.system.mapper.UserRoleMapper;
import com.example.wms.modules.system.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.example.wms.security.AuthExpressions;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@Tag(name = "用户管理", description = "用户管理接口")
@RestController
@RequestMapping("/api/sys/user")
@SecurityRequirement(name = "Bearer")
@PreAuthorize(AuthExpressions.USER)
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRoleMapper userRoleMapper;

    @Operation(summary = "分页查询用户列表")
    @GetMapping("/list")
    public Result<PageResponse<UserResponse>> getUserList(UserQueryRequest request) {
        PageResponse<UserResponse> response = userService.getUserList(request);
        return Result.success(response);
    }

    @Operation(summary = "根据ID获取用户详情")
    @PostMapping("/get-by-id")
    public Result<UserResponse> getUserById(@Valid @RequestBody UserIdRequest request) {
        UserResponse response = userService.getUserById(request.getUserId());
        return Result.success(response);
    }

    @Operation(summary = "新增用户")
    @PostMapping
    @Log(module = "用户管理", businessType = BusinessType.INSERT, description = "新增用户")
    public Result<UserResponse> createUser(@Valid @RequestBody UserCreateRequest request) {
        UserResponse response = userService.createUser(request);
        return Result.success(response);
    }

    @Operation(summary = "修改用户")
    @PutMapping
    @Log(module = "用户管理", businessType = BusinessType.UPDATE, description = "修改用户")
    public Result<UserResponse> updateUser(@Valid @RequestBody UserUpdateRequest request) {
        UserResponse response = userService.updateUser(request);
        return Result.success(response);
    }

    @Operation(summary = "删除用户")
    @PostMapping("/delete")
    @Log(module = "用户管理", businessType = BusinessType.DELETE, description = "删除用户")
    public Result<Void> deleteUser(@Valid @RequestBody UserIdRequest request) {
        userService.deleteUser(request.getUserId());
        return Result.success();
    }

    @Operation(summary = "重置用户密码")
    @PostMapping("/reset-password")
    @Log(module = "用户管理", businessType = BusinessType.UPDATE, description = "重置用户密码")
    public Result<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(request.getUserId(), request.getNewPassword());
        return Result.success();
    }

    @Operation(summary = "分配角色给用户")
    @PostMapping("/assign-roles")
    @Transactional
    @Log(module = "用户管理", businessType = BusinessType.GRANT, description = "分配角色给用户")
    public Result<Void> assignRoles(@Valid @RequestBody AssignRolesRequest request) {
        Long userId = request.getUserId();
        List<Long> roleIds = request.getRoleIds();

        // 查询用户原有的角色关联
        LambdaQueryWrapper<SysUserRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUserRole::getUserId, userId);
        List<SysUserRole> existingRoles = userRoleMapper.selectList(queryWrapper);

        // 提取已存在的角色ID列表
        List<Long> existingRoleIds = new ArrayList<>();
        for (SysUserRole userRole : existingRoles) {
            existingRoleIds.add(userRole.getRoleId());
        }

        // 找出需要删除的角色ID（原有但不在新的角色列表中）
        List<Long> rolesToDelete = new ArrayList<>(existingRoleIds);
        if (roleIds != null && !roleIds.isEmpty()) {
            rolesToDelete.removeAll(roleIds);
        }

        // 找出需要添加的角色ID（新的但不在原有的角色列表中）
        List<Long> rolesToAdd = new ArrayList<>();
        if (roleIds != null && !roleIds.isEmpty()) {
            rolesToAdd.addAll(roleIds);
            rolesToAdd.removeAll(existingRoleIds);
        }

        // 删除需要移除的角色关联（物理删除）
        if (!rolesToDelete.isEmpty()) {
            for (Long roleId : rolesToDelete) {
                // 使用原生SQL进行物理删除，绕过@TableLogic注解的软删除机制
                userRoleMapper.physicalDeleteByUserAndRole(userId, roleId);
            }
        }

        // 插入新的角色关联
        if (!rolesToAdd.isEmpty()) {
            List<SysUserRole> userRoles = new ArrayList<>();
            for (Long roleId : rolesToAdd) {
                SysUserRole userRole = new SysUserRole();
                userRole.setUserId(userId);
                userRole.setRoleId(roleId);
                userRoles.add(userRole);
            }
            userRoles.forEach(userRoleMapper::insert);
        }
        return Result.success();
    }

    @Operation(summary = "获取用户的角色ID列表")
    @PostMapping("/role-ids")
    public Result<List<Long>> getUserRoleIds(@Valid @RequestBody UserIdRequest request) {
        LambdaQueryWrapper<SysUserRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUserRole::getUserId, request.getUserId());
        List<SysUserRole> userRoles = userRoleMapper.selectList(queryWrapper);
        List<Long> roleIds = new ArrayList<>();
        for (SysUserRole userRole : userRoles) {
            roleIds.add(userRole.getRoleId());
        }
        return Result.success(roleIds);
    }
}
