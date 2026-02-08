package com.example.wms.modules.system.controller;

import com.example.wms.common.Result;
import com.example.wms.modules.system.dto.LanguageResponse;
import com.example.wms.modules.system.service.LanguageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 语言配置管理接口
 */
@Slf4j
@Tag(name = "语言管理", description = "多语言配置管理接口")
@RestController
@RequestMapping("/api/sys/language")
public class LanguageController {

    @Autowired
    private LanguageService languageService;

    @Operation(summary = "获取所有启用的语言列表")
    @GetMapping("/list")
    public Result<List<LanguageResponse>> getAllEnabledLanguages() {
        try {
            List<LanguageResponse> response = languageService.getAllEnabledLanguages();
            return Result.success(response);
        } catch (Exception e) {
            log.error("Failed to get enabled languages", e);
            return Result.error("获取语言列表失败");
        }
    }

    @Operation(summary = "获取默认语言")
    @GetMapping("/default")
    public Result<LanguageResponse> getDefaultLanguage() {
        try {
            LanguageResponse response = languageService.getDefaultLanguage();
            return Result.success(response);
        } catch (Exception e) {
            log.error("Failed to get default language", e);
            return Result.error("获取默认语言失败");
        }
    }

    @Operation(summary = "验证语言代码是否有效")
    @GetMapping("/validate/{code}")
    public Result<Boolean> validateLanguageCode(
            @Parameter(description = "语言代码", required = true)
            @PathVariable String code) {
        try {
            boolean isValid = languageService.isValidLanguageCode(code);
            return Result.success(isValid);
        } catch (Exception e) {
            log.error("Failed to validate language code: {}", code, e);
            return Result.error("验证语言代码失败");
        }
    }

    @Operation(summary = "根据代码获取语言")
    @GetMapping("/code/{code}")
    public Result<LanguageResponse> getLanguageByCode(
            @Parameter(description = "语言代码", required = true)
            @PathVariable String code) {
        try {
            LanguageResponse response = languageService.getLanguageByCode(code);
            if (response == null) {
                return Result.error("语言不存在");
            }
            return Result.success(response);
        } catch (Exception e) {
            log.error("Failed to get language by code: {}", code, e);
            return Result.error("获取语言信息失败");
        }
    }
}
