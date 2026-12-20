package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wms.entity.SysUser;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.PageResponse;
import com.example.wms.modules.system.dto.UserCreateRequest;
import com.example.wms.modules.system.dto.UserQueryRequest;
import com.example.wms.modules.system.dto.UserResponse;
import com.example.wms.modules.system.dto.UserUpdateRequest;
import com.example.wms.modules.system.mapper.UserMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public PageResponse<UserResponse> getUserList(UserQueryRequest request) {
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(request.getUsername())) {
            queryWrapper.like(SysUser::getUsername, request.getUsername());
        }
        if (StringUtils.hasText(request.getNickname())) {
            queryWrapper.like(SysUser::getNickname, request.getNickname());
        }
        if (StringUtils.hasText(request.getPhone())) {
            queryWrapper.like(SysUser::getPhone, request.getPhone());
        }
        if (StringUtils.hasText(request.getEmail())) {
            queryWrapper.like(SysUser::getEmail, request.getEmail());
        }
        if (request.getStatus() != null) {
            queryWrapper.eq(SysUser::getStatus, request.getStatus());
        }

        queryWrapper.orderByDesc(SysUser::getCreateTime);

        Page<SysUser> page = new Page<>(request.getPageNum(), request.getPageSize());
        userMapper.selectPage(page, queryWrapper);

        List<UserResponse> records = page.getRecords().stream()
                .map(this::buildUserResponse)
                .collect(Collectors.toList());

        return PageResponse.of(
                (int) page.getCurrent(),
                (int) page.getSize(),
                page.getTotal(),
                records
        );
    }

    public UserResponse getUserById(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        return buildUserResponse(user);
    }

    @Transactional
    public UserResponse createUser(UserCreateRequest request) {
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUser::getUsername, request.getUsername());
        if (userMapper.selectCount(queryWrapper) > 0) {
            throw new BusinessException("用户名已存在");
        }

        SysUser user = new SysUser();
        BeanUtils.copyProperties(request, user);
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        userMapper.insert(user);
        return buildUserResponse(user);
    }

    @Transactional
    public UserResponse updateUser(UserUpdateRequest request) {
        SysUser existingUser = userMapper.selectById(request.getId());
        if (existingUser == null) {
            throw new BusinessException("用户不存在");
        }

        if (StringUtils.hasText(request.getUsername()) && !request.getUsername().equals(existingUser.getUsername())) {
            LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(SysUser::getUsername, request.getUsername());
            queryWrapper.ne(SysUser::getId, request.getId());
            if (userMapper.selectCount(queryWrapper) > 0) {
                throw new BusinessException("用户名已存在");
            }
        }

        SysUser user = new SysUser();
        BeanUtils.copyProperties(request, user);

        userMapper.updateById(user);
        return buildUserResponse(user);
    }

    @Transactional
    public void deleteUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        userMapper.deleteById(id);
    }

    @Transactional
    public void resetPassword(Long id, String newPassword) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        String encodedPassword = passwordEncoder.encode(newPassword);
        user.setPassword(encodedPassword);
        userMapper.updateById(user);
    }

    private UserResponse buildUserResponse(SysUser user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .email(user.getEmail())
                .phone(user.getPhone())
                .avatar(user.getAvatar())
                .status(user.getStatus())
                .createTime(user.getCreateTime())
                .updateTime(user.getUpdateTime())
                .build();
    }
}
