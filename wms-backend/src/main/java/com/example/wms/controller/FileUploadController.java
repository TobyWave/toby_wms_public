package com.example.wms.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wms.annotation.Log;
import com.example.wms.annotation.Log.BusinessType;
import com.example.wms.common.Result;
import com.example.wms.dto.FileUploadResponse;
import com.example.wms.entity.SysUser;
import com.example.wms.modules.system.mapper.UserMapper;
import com.example.wms.security.AuthExpressions;
import com.example.wms.exception.BusinessException;
import com.example.wms.service.FileUploadService;
import com.example.wms.service.FileUploadService.DownloadFile;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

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

    @Autowired
    private com.example.wms.modules.system.service.LowCodeAccessService access;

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

    @Operation(summary = "上传系统Logo")
    @PostMapping("/system-logo")
    @PreAuthorize(AuthExpressions.CONFIG)
    @Log(module = "文件管理", businessType = BusinessType.OTHER, description = "上传系统Logo")
    public Result<FileUploadResponse> uploadSystemLogo(@RequestParam("file") MultipartFile file) {
        // 上传文件并获取URL
        String logoUrl = fileUploadService.uploadSystemLogo(file);

        FileUploadResponse response = new FileUploadResponse(
                logoUrl,
                file.getOriginalFilename(),
                file.getSize()
        );

        return Result.success("上传成功", response);
    }

    /**
     * 根据用户名获取用户
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Result<Void>> handleUploadStatus(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(Result.error(ex.getStatusCode().value(), ex.getReason()));
    }

    private String canonicalCategory(String category) {
        try {
            return fileUploadService.requireCategory(category);
        } catch (BusinessException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if ("ROLE_ADMIN".equals(authority.getAuthority()) || "ROLE_SUPERADMIN".equals(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }

    private SysUser getUserByUsername(String username) {
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUser::getUsername, username);
        return userMapper.selectOne(queryWrapper);
    }

    @Operation(summary = "通用文件上传")
    @PostMapping("/upload/file")
    @Log(module = "文件管理", businessType = BusinessType.OTHER, description = "通用文件上传")
    public Result<FileUploadResponse> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "category", defaultValue = "general") String category) {
        String normalized = canonicalCategory(category);
        if ("favicon".equals(normalized)) {
            if (!isAdmin() && !access.hasMenuGrant("config")) {
                throw new AccessDeniedException("没有权限");
            }
            String fileUrl = fileUploadService.uploadFavicon(file);
            return Result.success("上传成功", new FileUploadResponse(
                    fileUrl, file.getOriginalFilename(), file.getSize()));
        }
        String fileUrl = fileUploadService.uploadFile(file, normalized);

        FileUploadResponse response = new FileUploadResponse(
                fileUrl,
                file.getOriginalFilename(),
                file.getSize()
        );

        return Result.success("上传成功", response);
    }

    @Operation(summary = "通用图片上传")
    @PostMapping("/upload/image")
    @Log(module = "文件管理", businessType = BusinessType.OTHER, description = "通用图片上传")
    public Result<FileUploadResponse> uploadImage(@RequestParam("file") MultipartFile file) {
        // 上传图片并获取URL
        String imageUrl = fileUploadService.uploadImage(file);

        FileUploadResponse response = new FileUploadResponse(
                imageUrl,
                file.getOriginalFilename(),
                file.getSize()
        );

        return Result.success("上传成功", response);
    }

    @Operation(summary = "下载已上传文件")
    @GetMapping("/content")
    public ResponseEntity<Resource> content(@RequestParam("path") String path) {
        try {
            DownloadFile file = fileUploadService.resolveDownload(path);
            String filename = file.path().getFileName().toString().replace("\"", "");
            String disposition = (file.inline() ? "inline" : "attachment") + "; filename=\"" + filename + "\"";
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                    .header("X-Content-Type-Options", "nosniff")
                    .contentType(MediaType.parseMediaType(file.contentType()))
                    .body(new FileSystemResource(file.path()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().build();
        }
    }
}
