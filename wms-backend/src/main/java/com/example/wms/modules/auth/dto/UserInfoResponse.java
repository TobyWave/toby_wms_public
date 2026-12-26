package com.example.wms.modules.auth.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class UserInfoResponse {
    private String id;  // 改为String类型，避免前端JavaScript精度丢失
    private String username;
    private String nickname;
    private String email;
    private String phone;
    private String avatar;
    private Integer status;
    private List<String> roleCodes;
    private List<String> buttonIds;
}