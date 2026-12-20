package com.example.wms.modules.auth.dto;

import lombok.Data;
import lombok.ToString;

@Data
public class LoginRequest {
    private String username;
    @ToString.Exclude
    private String password;
}
