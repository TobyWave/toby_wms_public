package com.example.wms.modules.system.dto;

import lombok.Data;

@Data
public class UserQueryRequest {
    private String username;
    private String nickname;
    private String phone;
    private String email;
    private Integer status;
    private Integer pageNum = 1;
    private Integer pageSize = 10;
}
