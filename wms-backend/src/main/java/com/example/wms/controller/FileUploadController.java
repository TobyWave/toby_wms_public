package com.example.wms.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wms.annotation.Log;
import com.example.wms.annotation.Log.BusinessType;
import com.example.wms.common.Result;
import com.example.wms.dto.FileUploadResponse;
import com.example.wms.entity.SysUser;
import com.example.wms.modules.system.mapper.UserMapper;
import com.example.wms.service.FileUploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件上传控制器
 */
@Tag(name = "文件上传", description = "文件上传相关接口")
@RestController
@RequestMapping("/api/file")
@SecurityRequirement(name = "Bearer")
public class FileUploadController {

    @Autowired
    private FileUploadService fileUploadService;

    @Autowired
    private UserMapper userMapper;

    @Operation(summary = "上传用户头像")
    @PostMapping("/avatar")
    @Log(module = "文件管理", businessType = BusinessType.OTHER, description = "上传用户头像")
    public Result<FileUploadResponse> uploadAvatar(@RequestParam("file") MultipartFile file) {
        // 获取当前登录用户
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Result.error(401, "用户未登录");
        }

        // 获取当前用户ID
        String username = authentication.getName();
        SysUser user = getUserByUsername(username);
        Long userId = user.getId();

        // 上传文件并获取URL
        String avatarUrl = fileUploadService.uploadAvatar(file, userId);

        FileUploadResponse response = new FileUploadResponse(
                avatarUrl,
                file.getOriginalFilename(),
                file.getSize()
        );

        return Result.success("上传成功", response);
    }

    /**
     * 根据用户名获取用户
     */
    private SysUser getUserByUsername(String username) {
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUser::getUsername, username);
        return userMapper.selectOne(queryWrapper);
    }
}
