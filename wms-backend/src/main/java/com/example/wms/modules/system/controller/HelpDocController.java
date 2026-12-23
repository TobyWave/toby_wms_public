package com.example.wms.modules.system.controller;

import com.example.wms.common.Result;
import com.example.wms.modules.system.dto.HelpDocGetRequest;
import com.example.wms.modules.system.dto.HelpDocResponse;
import com.example.wms.modules.system.dto.HelpDocSaveRequest;
import com.example.wms.modules.system.dto.HelpVersionRequest;
import com.example.wms.modules.system.service.HelpDocService;
import com.example.wms.security.AuthExpressions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 帮助文档读写。读取按菜单权限，保存仅菜单管理员。
 */
@Tag(name = "帮助文档", description = "按菜单读写操作说明")
@RestController
@RequestMapping("/api/sys/help")
@SecurityRequirement(name = "Bearer")
@RequiredArgsConstructor
public class HelpDocController {

    private final HelpDocService helpDocService;

    @Operation(summary = "读取菜单帮助文档")
    @PostMapping("/get")
    public Result<HelpDocResponse> get(@Valid @RequestBody HelpDocGetRequest request) {
        return Result.success(request.getLocale() == null ? helpDocService.get(request.getMenuId())
                : helpDocService.get(request.getMenuId(), request.getLocale()));
    }

    @Operation(summary = "查询已授权菜单的常见问题与异常处理")
    @GetMapping("/faq")
    public Result<List<HelpDocResponse.Entry>> faq(@RequestParam(defaultValue = "zh-CN") String locale) {
        return Result.success(helpDocService.faq(locale));
    }

    @GetMapping("/updates")
    public Result<List<HelpDocResponse.Update>> updates(@RequestParam(defaultValue = "zh-CN") String locale) {
        return Result.success(helpDocService.updates(locale));
    }

    @GetMapping("/catalog")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<List<HelpDocResponse.Catalog>> catalog() {
        return Result.success(helpDocService.catalog());
    }

    @PostMapping("/history")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<List<HelpDocResponse.Revision>> history(@Valid @RequestBody HelpVersionRequest request) {
        return Result.success(helpDocService.history(request));
    }

    @PostMapping("/snapshot")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<HelpDocResponse> snapshot(@Valid @RequestBody HelpVersionRequest request) {
        return Result.success(helpDocService.snapshot(request));
    }

    @PostMapping("/restore")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<Void> restore(@Valid @RequestBody HelpVersionRequest request) {
        helpDocService.restore(request);
        return Result.success();
    }

    @PostMapping("/import")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<Void> importDoc(@Valid @RequestBody HelpDocSaveRequest request) {
        helpDocService.importDoc(request);
        return Result.success();
    }

    @Operation(summary = "保存菜单帮助文档")
    @PostMapping("/save")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<Void> save(@Valid @RequestBody HelpDocSaveRequest request) {
        helpDocService.save(request);
        return Result.success();
    }
}
