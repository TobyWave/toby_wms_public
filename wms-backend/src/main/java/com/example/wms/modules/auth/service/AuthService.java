package com.example.wms.modules.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wms.entity.SysRole;
import com.example.wms.entity.SysRoleButton;
import com.example.wms.entity.SysRoleMenu;
import com.example.wms.entity.SysUser;
import com.example.wms.entity.SysUserRole;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.auth.dto.LoginRequest;
import com.example.wms.modules.auth.dto.LoginResponse;
import com.example.wms.modules.auth.dto.PasswordChangeRequest;
import com.example.wms.modules.auth.dto.ProfileUpdateRequest;
import com.example.wms.modules.auth.dto.UserInfoResponse;
import com.example.wms.modules.system.mapper.RoleMapper;
import com.example.wms.modules.system.mapper.UserRoleMapper;
import com.example.wms.modules.system.mapper.RoleButtonMapper;
import com.example.wms.modules.system.mapper.RoleMenuMapper;
import com.example.wms.modules.system.mapper.UserMapper;
import com.example.wms.security.JwtUtils;
import com.example.wms.security.LoginUser;
import com.example.wms.modules.system.service.SysConfigService;
import org.springframework.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AuthService {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RoleMapper roleMapper;

    @Autowired
    private UserRoleMapper userRoleMapper;

    @Autowired
    private RoleMenuMapper roleMenuMapper;

    @Autowired
    private RoleButtonMapper roleButtonMapper;

    @Autowired
    private com.example.wms.modules.system.mapper.ButtonMapper buttonMapper;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${jwt.expiration}")
    private Long expiration;

    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public LoginResponse login(LoginRequest request) {
        if (!StringUtils.hasText(request.getUsername()) || !StringUtils.hasText(request.getPassword())) {
            throw new BusinessException("请输入用户名和密码");
        }
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        SysUser user = getUserByUsername(authentication.getName());
        SecurityContextHolder.getContext().setAuthentication(authentication);

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());

        String token = jwtUtils.generateToken(user.getUsername(), claims);

        // 获取用户的菜单和按钮权限
        List<Long> menuIds = getUserMenuIds(user.getId());
        List<Long> buttonIds = getUserButtonIds(user);

        return LoginResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(expiration / 1000)
                .userInfo(buildUserInfo(user, buttonIds))
                .menuIds(menuIds)
                .buttonIds(buttonIds)
                .build();
    }

    /**
     * 获取用户的菜单权限ID列表
     */
    private List<Long> getUserMenuIds(Long userId) {
        // 通过用户角色关联表获取角色的菜单权限
        LambdaQueryWrapper<SysUserRole> userRoleWrapper = new LambdaQueryWrapper<>();
        userRoleWrapper.eq(SysUserRole::getUserId, userId);
        List<SysUserRole> userRoles = userRoleMapper.selectList(userRoleWrapper);

        List<Long> menuIds = new ArrayList<>();
        for (SysUserRole userRole : userRoles) {
            LambdaQueryWrapper<SysRoleMenu> roleMenuWrapper = new LambdaQueryWrapper<>();
            roleMenuWrapper.eq(SysRoleMenu::getRoleId, userRole.getRoleId());
            List<SysRoleMenu> roleMenus = roleMenuMapper.selectList(roleMenuWrapper);

            for (SysRoleMenu roleMenu : roleMenus) {
                if (!menuIds.contains(roleMenu.getMenuId())) {
                    menuIds.add(roleMenu.getMenuId());
                }
            }
        }

        return menuIds;
    }

    /**
     * 获取用户的按钮权限ID列表
     */
    private List<Long> getUserButtonIds(SysUser user) {
        // 超级管理员获取所有按钮权限
        if ("admin".equals(user.getUsername())) {
            LambdaQueryWrapper<com.example.wms.entity.SysButton> wrapper = new LambdaQueryWrapper<>();
            wrapper.select(com.example.wms.entity.SysButton::getId);
            List<com.example.wms.entity.SysButton> allButtons = buttonMapper.selectList(wrapper);
            List<Long> buttonIds = new ArrayList<>();
            for (com.example.wms.entity.SysButton button : allButtons) {
                buttonIds.add(button.getId());
            }
            return buttonIds;
        }

        // 普通用户通过角色获取按钮权限
        LambdaQueryWrapper<SysUserRole> userRoleWrapper = new LambdaQueryWrapper<>();
        userRoleWrapper.eq(SysUserRole::getUserId, user.getId())
                .eq(SysUserRole::getStatus, 1);
        List<SysUserRole> userRoles = userRoleMapper.selectList(userRoleWrapper);

        List<Long> buttonIds = new ArrayList<>();
        for (SysUserRole userRole : userRoles) {
            LambdaQueryWrapper<SysRoleButton> roleButtonWrapper = new LambdaQueryWrapper<>();
            roleButtonWrapper.eq(SysRoleButton::getRoleId, userRole.getRoleId());
            List<SysRoleButton> roleButtons = roleButtonMapper.selectList(roleButtonWrapper);

            for (SysRoleButton roleButton : roleButtons) {
                if (!buttonIds.contains(roleButton.getButtonId())) {
                    buttonIds.add(roleButton.getButtonId());
                }
            }
        }

        return buttonIds;
    }

    public void logout() {
        SecurityContextHolder.clearContext();
    }

    public UserInfoResponse getCurrentUserInfo() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        String username = authentication.getName();
        SysUser user = getUserByUsername(username);
        if (user == null) {
            return null;
        }

        return buildUserInfo(user, getUserButtonIds(user));
    }

    @Transactional
    public UserInfoResponse updateProfile(ProfileUpdateRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BusinessException("用户未登录");
        }

        String username = authentication.getName();
        SysUser user = getUserByUsername(username);

        if (request.getNickname() != null) {
            user.setNickname(request.getNickname());
        }
        if (request.getEmail() != null) {
            user.setEmail(request.getEmail());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        if (request.getAvatar() != null) {
            user.setAvatar(request.getAvatar());
        }

        userMapper.updateById(user);
        return buildUserInfo(user, getUserButtonIds(user));
    }

    @Transactional
    public void changePassword(PasswordChangeRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BusinessException("用户未登录");
        }

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BusinessException("两次输入的新密码不一致");
        }

        String username = authentication.getName();
        SysUser user = getUserByUsername(username);

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException("旧密码错误");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(user);
    }

    private SysUser getUserByUsername(String username) {
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUser::getUsername, username);
        return userMapper.selectOne(queryWrapper);
    }

    private UserInfoResponse buildUserInfo(SysUser user, List<Long> buttonIds) {
        List<String> roleCodes = user.getId() == null ? List.of() : roleMapper.selectRoleCodesByUserId(user.getId());
        if (roleCodes == null) {
            roleCodes = List.of();
        }
        List<String> buttonIdStrings = buttonIds == null
                ? List.of()
                : buttonIds.stream().map(String::valueOf).toList();
        return UserInfoResponse.builder()
                .id(user.getId() != null ? String.valueOf(user.getId()) : null)
                .username(user.getUsername())
                .nickname(user.getNickname())
                .email(user.getEmail())
                .phone(user.getPhone())
                .avatar(user.getAvatar())
                .status(user.getStatus())
                .roleCodes(roleCodes)
                .buttonIds(buttonIdStrings)
                .build();
    }
}