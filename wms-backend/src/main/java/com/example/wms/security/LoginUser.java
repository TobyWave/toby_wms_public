package com.example.wms.security;

import com.example.wms.entity.SysUser;
import lombok.Data;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 登录用户信息
 *
 * @author WMS System
 * @since 2026-01-30
 */
@Data
public class LoginUser implements UserDetails {

    private static final long serialVersionUID = 1L;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 用户密码
     */
    private String password;

    /**
     * 用户状态
     */
    private Integer status;

    /**
     * 权限列表
     */
    private List<GrantedAuthority> authorities;

    /**
     * 从SysUser构建LoginUser
     */
    public static LoginUser build(SysUser sysUser, List<String> roleCodes) {
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(sysUser.getId());
        loginUser.setUsername(sysUser.getUsername());
        loginUser.setPassword(sysUser.getPassword());
        loginUser.setStatus(sysUser.getStatus());

        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
        if (roleCodes != null) {
            for (String code : roleCodes) {
                if (code == null || code.isBlank()) {
                    continue;
                }
                boolean exists = authorities.stream().anyMatch(item -> code.equals(item.getAuthority()));
                if (!exists) {
                    authorities.add(new SimpleGrantedAuthority(code));
                }
            }
        }
        loginUser.setAuthorities(authorities);

        return loginUser;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return status != null && status == 1;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return status != null && status == 1;
    }
}
