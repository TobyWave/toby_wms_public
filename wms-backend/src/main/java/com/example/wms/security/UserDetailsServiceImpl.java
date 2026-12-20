package com.example.wms.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wms.entity.SysUser;
import com.example.wms.modules.system.mapper.RoleMapper;
import com.example.wms.modules.system.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RoleMapper roleMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUser::getUsername, username);

        SysUser sysUser = userMapper.selectOne(queryWrapper);

        if (sysUser == null) {
            throw new UsernameNotFoundException("用户不存在: " + username);
        }

        if (sysUser.getStatus() == null || sysUser.getStatus() != 1) {
            throw new UsernameNotFoundException("用户已被禁用: " + username);
        }

        List<String> roleCodes = roleMapper.selectRoleCodesByUserId(sysUser.getId());
        return LoginUser.build(sysUser, roleCodes);
    }
}
