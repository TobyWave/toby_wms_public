package com.example.wms.modules.auth.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class LoginResponse {
    private String token;
    private String tokenType;
    private Long expiresIn;
    private UserInfoResponse userInfo;
    private List<Long> menuIds; // 用户有权限的菜单ID列表
    private List<Long> buttonIds; // 用户有权限的按钮ID列表
}
