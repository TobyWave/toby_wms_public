package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wms.entity.SysRole;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.PageResponse;
import com.example.wms.modules.system.dto.RoleCreateRequest;
import com.example.wms.modules.system.dto.RoleQueryRequest;
import com.example.wms.modules.system.dto.RoleResponse;
import com.example.wms.modules.system.dto.RoleUpdateRequest;
import com.example.wms.modules.system.mapper.RoleMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RoleService {

    @Autowired
    private RoleMapper roleMapper;

    public PageResponse<RoleResponse> getRoleList(RoleQueryRequest request) {
        LambdaQueryWrapper<SysRole> queryWrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(request.getName())) {
            queryWrapper.like(SysRole::getName, request.getName());
        }
        if (StringUtils.hasText(request.getCode())) {
            queryWrapper.like(SysRole::getCode, request.getCode());
        }
        if (request.getStatus() != null) {
            queryWrapper.eq(SysRole::getStatus, request.getStatus());
        }

        queryWrapper.orderByDesc(SysRole::getCreateTime);

        Page<SysRole> page = new Page<>(request.getPageNum(), request.getPageSize());
        roleMapper.selectPage(page, queryWrapper);

        List<RoleResponse> records = page.getRecords().stream()
                .map(this::buildRoleResponse)
                .collect(Collectors.toList());

        return PageResponse.of(
                (int) page.getCurrent(),
                (int) page.getSize(),
                page.getTotal(),
                records
        );
    }

    public RoleResponse getRoleById(Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }
        return buildRoleResponse(role);
    }

    @Transactional
    public RoleResponse createRole(RoleCreateRequest request) {
        LambdaQueryWrapper<SysRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysRole::getCode, request.getCode());
        if (roleMapper.selectCount(queryWrapper) > 0) {
            throw new BusinessException("角色编码已存在");
        }

        SysRole role = new SysRole();
        BeanUtils.copyProperties(request, role);

        roleMapper.insert(role);
        return buildRoleResponse(role);
    }

    @Transactional
    public RoleResponse updateRole(RoleUpdateRequest request) {
        SysRole existingRole = roleMapper.selectById(request.getId());
        if (existingRole == null) {
            throw new BusinessException("角色不存在");
        }

        if (StringUtils.hasText(request.getCode()) && !request.getCode().equals(existingRole.getCode())) {
            LambdaQueryWrapper<SysRole> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(SysRole::getCode, request.getCode());
            queryWrapper.ne(SysRole::getId, request.getId());
            if (roleMapper.selectCount(queryWrapper) > 0) {
                throw new BusinessException("角色编码已存在");
            }
        }

        SysRole role = new SysRole();
        BeanUtils.copyProperties(request, role);

        roleMapper.updateById(role);
        return buildRoleResponse(role);
    }

    @Transactional
    public void deleteRole(Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException("角色不存在");
        }
        roleMapper.deleteById(id);
    }

    private RoleResponse buildRoleResponse(SysRole role) {
        return RoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .code(role.getCode())
                .description(role.getDescription())
                .status(role.getStatus())
                .createTime(role.getCreateTime())
                .updateTime(role.getUpdateTime())
                .build();
    }
}
