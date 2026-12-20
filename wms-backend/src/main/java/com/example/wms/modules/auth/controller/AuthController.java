package com.example.wms.modules.auth.controller;

import com.example.wms.annotation.Log;
import com.example.wms.annotation.Log.BusinessType;
import com.example.wms.common.Result;
import com.example.wms.modules.auth.dto.LoginRequest;
import com.example.wms.modules.auth.dto.LoginResponse;
import com.example.wms.modules.auth.dto.PasswordChangeRequest;
import com.example.wms.modules.auth.dto.ProfileUpdateRequest;
import com.example.wms.modules.auth.dto.UserInfoResponse;
import com.example.wms.modules.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "认证管理", description = "登录、注册、个人信息等接口")
@RestController
@RequestMapping("/api/auth")
@SecurityRequirement(name = "Bearer")
public class AuthController {

    @Autowired
    private AuthService authService;

    @Operation(summary = "用户登录")
    @PostMapping("/login")
    @Log(module = "认证管理", businessType = BusinessType.OTHER, description = "用户登录",
            isSaveRequestData = false, isSaveResponseData = false)
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        LoginResponse loginResponse = authService.login(loginRequest);
        return Result.success("登录成功", loginResponse);
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    @Log(module = "认证管理", businessType = BusinessType.OTHER, description = "用户退出登录")
    public Result<Void> logout() {
        authService.logout();
        return Result.success("退出登录成功", null);
    }

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/userinfo")
    public Result<UserInfoResponse> getUserInfo() {
        UserInfoResponse userInfo = authService.getCurrentUserInfo();
        if (userInfo == null) {
            return Result.error(401, "未登录或登录已过期");
        }
        return Result.success(userInfo);
    }

    @Operation(summary = "更新个人信息")
    @PutMapping("/profile")
    public Result<UserInfoResponse> updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        UserInfoResponse userInfo = authService.updateProfile(request);
        return Result.success("更新成功", userInfo);
    }

    @Operation(summary = "修改密码")
    @PostMapping("/password")
    @Log(module = "认证管理", businessType = BusinessType.UPDATE, description = "修改密码")
    public Result<Void> changePassword(@Valid @RequestBody PasswordChangeRequest request) {
        authService.changePassword(request);
        return Result.success();
    }
}
