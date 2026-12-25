package com.example.wms.modules.system.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wms.annotation.Log;
import com.example.wms.annotation.Log.BusinessType;
import com.example.wms.common.Result;
import com.example.wms.entity.SysUser;
import com.example.wms.entity.SysButton;
import com.example.wms.modules.system.dto.*;
import com.example.wms.modules.system.dto.MenuTreeResponse;
import com.example.wms.modules.system.dto.MenuIdRequest;
import com.example.wms.modules.system.dto.MenuI18nRequest;
import com.example.wms.modules.system.dto.config.MenuConfigDO;
import com.example.wms.modules.system.mapper.UserMapper;
import com.example.wms.modules.system.mapper.ButtonMapper;
import com.example.wms.modules.system.service.MenuService;
import com.example.wms.security.AuthExpressions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 菜单管理Controller - SQL配置菜单
 */
@Tag(name = "菜单管理", description = "SQL配置菜单管理接口")
@RestController
@RequestMapping("/api/sys/menu")
@SecurityRequirement(name = "Bearer")
public class MenuController {

    @Autowired
    private MenuService menuService;

    @Autowired
    private com.example.wms.modules.system.service.LowCodeAccessService buttonAccess;

    @Autowired
    private com.example.wms.modules.system.service.MenuTreeReorderService menuTreeReorderService;

    @PostMapping("/button-event")
    @Log(module = "业务菜单", description = "客户端按钮事件", businessType = BusinessType.QUERY)
    public Result<Void> buttonEvent(@Valid @RequestBody ButtonEventRequest request) {
        var menu = buttonAccess.requireMenu(request.menuId());
        var button = buttonAccess.requireButton(menu, request.buttonCode(), request.parentButtonCode(), request.detailTableIndex());
        var audit = com.example.wms.aspect.OperationAudit.current();
        if (audit != null) audit.target("客户端");
        com.example.wms.aspect.OperationAudit.recordButton(menu.getPageName(), button, "view");
        return Result.success();
    }

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ButtonMapper buttonMapper;

    /**
     * 获取当前登录用户ID
     */
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        String username = authentication.getName();
        if (username == null || username.isEmpty()) {
            return null;
        }

        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysUser::getUsername, username);
        SysUser user = userMapper.selectOne(queryWrapper);

        return user != null ? user.getId() : null;
    }

    /**
     * 获取当前登录用户名
     */
    private String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null ? authentication.getName() : null;
    }

    /**
     * 判断是否是超级管理员
     */
    private boolean isSuperAdmin() {
        String username = getCurrentUsername();
        return "admin".equals(username);
    }

    @Operation(summary = "获取用户菜单树")
    @GetMapping("/user/tree")
    public Result<List<MenuResponse>> getUserMenuTree(
            @Parameter(description = "语言代码（如：zh-CN, en-US）") @RequestParam(required = false, defaultValue = "zh-CN") String locale) {
        // 超级管理员获取所有菜单
        if (isSuperAdmin()) {
            List<MenuResponse> response = menuService.getAllMenuTree(locale);
            return Result.success(response);
        }

        // 普通用户根据角色获取菜单
        Long userId = getCurrentUserId();
        if (userId == null) {
            return Result.success(List.of());
        }
        List<MenuResponse> response = menuService.getUserMenuTree(userId, locale);
        return Result.success(response);
    }

    @Operation(summary = "获取所有菜单树（菜单管理用，不使用多语言）")
    @GetMapping("/tree")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<List<MenuResponse>> getAllMenuTreeForManagement() {
        List<MenuResponse> response = menuService.getAllMenuTreeForManagement();
        return Result.success(response);
    }

    @Operation(summary = "获取所有菜单树（使用多语言）")
    @GetMapping("/tree/i18n")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<List<MenuResponse>> getAllMenuTree(
            @Parameter(description = "语言代码（如：zh-CN, en-US）") @RequestParam(required = false, defaultValue = "zh-CN") String locale) {
        List<MenuResponse> response = menuService.getAllMenuTree(locale);
        return Result.success(response);
    }

    @Operation(summary = "获取所有菜单权限树（包含按钮，用于角色权限配置）")
    @GetMapping("/permission-tree")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<List<MenuTreeResponse>> getAllMenuPermissionTree(
            @Parameter(description = "语言代码（如：zh-CN, en-US）") @RequestParam(required = false, defaultValue = "zh-CN") String locale) {
        List<MenuTreeResponse> response = menuService.getAllMenuPermissionTree(locale);
        return Result.success(response);
    }

    @Operation(summary = "分页查询菜单列表")
    @GetMapping("/page")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<IPage<MenuResponse>> getMenuPage(MenuQueryRequest request) {
        IPage<MenuResponse> response = menuService.getMenuPage(request);
        return Result.success(response);
    }

    @Operation(summary = "根据ID获取菜单详情")
    @PostMapping("/get-by-id")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<MenuResponse> getMenuById(@Valid @RequestBody MenuIdRequest request) {
        MenuResponse response = menuService.getMenuById(request.getMenuId());
        return Result.success(response);
    }

    @Operation(summary = "菜单管理按需获取完整编辑数据")
    @PostMapping("/editor")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<MenuResponse> getManagementEditor(@Valid @RequestBody MenuEditorRequest request) {
        MenuResponse response = menuService.getManagementEditor(request.getMenuId(), request.getRevision());
        if (request.getCachedRevision() != null && request.getCachedRevision().equals(response.getRevision())) {
            return Result.success(MenuResponse.builder().id(response.getId()).revision(response.getRevision()).build());
        }
        return Result.success(response);
    }

    @Operation(summary = "根据ID获取菜单配置")
    @PostMapping("/config")
    public Result<MenuConfigDO> getMenuConfig(@Valid @RequestBody MenuIdRequest request) {
        MenuConfigDO response = menuService.getMenuConfig(request.getMenuId());
        return Result.success(response);
    }

    @Operation(summary = "新增菜单")
    @PostMapping
    @PreAuthorize(AuthExpressions.MENU)
    @Log(module = "菜单管理", businessType = BusinessType.INSERT, description = "新增菜单")
    public Result<MenuResponse> createMenu(@Valid @RequestBody MenuCreateRequest request) {
        MenuResponse response = menuService.createMenu(request);
        return Result.success(response);
    }

    @Operation(summary = "修改菜单")
    @PutMapping
    @PreAuthorize(AuthExpressions.MENU)
    @Log(module = "菜单管理", businessType = BusinessType.UPDATE, description = "修改菜单")
    public Result<MenuResponse> updateMenu(@Valid @RequestBody MenuUpdateRequest request) {
        MenuResponse response = menuService.updateMenu(request);
        return Result.success(response);
    }

    @Operation(summary = "删除菜单")
    @PostMapping("/delete")
    @PreAuthorize(AuthExpressions.MENU)
    @Log(module = "菜单管理", businessType = BusinessType.DELETE, description = "删除菜单")
    public Result<Void> deleteMenu(@Valid @RequestBody MenuIdRequest request) {
        menuService.deleteMenu(request.getMenuId());
        return Result.success();
    }

    @Operation(summary = "按菜单配置保存表单或整单")
    @PostMapping("/document/save")
    @Log(module = "业务菜单", businessType = BusinessType.OTHER, description = "保存单据")
    public Result<String> saveDocument(@RequestBody DocumentSaveRequest request) {
        return Result.success(menuService.saveDocument(request));
    }

    @PostMapping("/detail/batch-update")
    @Log(module = "业务菜单", businessType = BusinessType.OTHER, description = "批量修改明细")
    public Result<Integer> updateDetailBatch(@RequestBody java.util.List<DynamicQueryRequest> rows) {
        return Result.success(menuService.updateDetailBatch(rows));
    }

    @Operation(summary = "动态查询数据")
    @PostMapping("/query")
    @Log(module = "业务菜单", businessType = BusinessType.OTHER, description = "执行按钮")
    public Result<IPage<Map<String, Object>>> queryDynamicData(@RequestBody DynamicQueryRequest request) {
        IPage<Map<String, Object>> response = menuService.queryDynamicData(request);
        return Result.success(response);
    }

    @Operation(summary = "获取树形数据")
    @PostMapping("/tree-data")
    public Result<List<TreeDataResponse>> getTreeData(@Valid @RequestBody TreeDataRequest request) {
        List<TreeDataResponse> response = menuService.getTreeData(request);
        return Result.success(response);
    }

    @Operation(summary = "根据SQL生成列配置")
    @PostMapping("/generate-columns")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<List<Map<String, Object>>> generateColumnsFromSql(
            @Parameter(description = "SQL语句", required = true)
            @RequestBody String sql) {
        List<Map<String, Object>> response = menuService.generateColumnsFromSql(sql);
        return Result.success(response);
    }

    // ========== 多语言配置相关接口 ==========

    @Operation(summary = "保存多语言配置")
    @PostMapping("/i18n")
    @PreAuthorize(AuthExpressions.MENU)
    @Log(module = "菜单管理", businessType = BusinessType.UPDATE, description = "保存多语言配置")
    public Result<String> saveI18nConfig(@Valid @RequestBody MenuI18nRequest request) {
        return Result.success(menuService.saveI18nConfig(request.getMenuId(), request.getI18nConfig(), request.getRevision()));
    }

    @Operation(summary = "获取多语言配置")
    @PostMapping("/get-i18n")
    public Result<Map<String, Object>> getI18nConfig(@Valid @RequestBody MenuIdRequest request) {
        Map<String, Object> response = menuService.getI18nConfig(request.getMenuId());
        return Result.success(response);
    }

    // ========== 按钮权限同步相关接口 ==========

    @Operation(summary = "同步菜单按钮到按钮权限表")
    @PostMapping("/sync-buttons")
    @PreAuthorize(AuthExpressions.MENU)
    @Transactional
    @Log(module = "菜单管理", businessType = BusinessType.OTHER, description = "同步菜单按钮")
    public Result<Void> syncMenuButtons(@Valid @RequestBody MenuIdRequest request) {
        menuService.syncMenuButtons(request.getMenuId());
        return Result.success();
    }

    @Operation(summary = "获取菜单的按钮列表")
    @PostMapping("/buttons")
    public Result<List<SysButton>> getMenuButtons(@Valid @RequestBody MenuIdRequest request) {
        LambdaQueryWrapper<SysButton> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysButton::getMenuId, request.getMenuId())
                .eq(SysButton::getStatus, 1)
                .orderByAsc(SysButton::getSortNumber);
        List<SysButton> buttons = buttonMapper.selectList(wrapper);
        return Result.success(buttons);
    }

    // ========== 菜单复制和归档回滚相关接口 ==========

    @Operation(summary = "复制菜单")
    @PostMapping("/copy")
    @PreAuthorize(AuthExpressions.MENU)
    @Log(module = "菜单管理", businessType = BusinessType.INSERT, description = "复制菜单")
    public Result<MenuResponse> copyMenu(@Valid @RequestBody MenuIdRequest request) {
        MenuResponse response = menuService.copyMenu(request.getMenuId());
        return Result.success(response);
    }

    @Operation(summary = "获取菜单归档列表")
    @PostMapping("/archive/list")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<List<MenuArchiveResponse>> getMenuArchiveList(@Valid @RequestBody MenuArchiveListRequest request) {
        List<MenuArchiveResponse> response = menuService.getMenuArchiveList(request.getMenuId());
        return Result.success(response);
    }

    @Operation(summary = "回滚菜单配置")
    @PostMapping("/rollback")
    @PreAuthorize(AuthExpressions.MENU)
    @Transactional
    @Log(module = "菜单管理", businessType = BusinessType.UPDATE, description = "回滚菜单配置")
    public Result<MenuResponse> rollbackMenuConfig(@Valid @RequestBody MenuRollbackRequest request) {
        MenuResponse response = menuService.rollbackMenuConfig(request);
        return Result.success(response);
    }

    // ========== 导入导出相关接口 ==========

    @Operation(summary = "导出菜单配置")
    @PostMapping("/export")
    @PreAuthorize(AuthExpressions.MENU)
    @Log(module = "菜单管理", businessType = BusinessType.OTHER, description = "导出菜单配置")
    public Result<com.example.wms.modules.system.dto.MenuExportData> exportMenuConfig(
            @Valid @RequestBody com.example.wms.modules.system.dto.MenuExportRequest request) {
        com.example.wms.modules.system.dto.MenuExportData response = menuService.exportMenuConfig(request.getMenuId());
        return Result.success(response);
    }

    @Operation(summary = "导入菜单配置")
    @PostMapping("/import")
    @PreAuthorize(AuthExpressions.MENU)
    @Transactional
    @Log(module = "菜单管理", businessType = BusinessType.OTHER, description = "导入菜单配置")
    public Result<com.example.wms.modules.system.dto.MenuImportResponse> importMenuConfig(
            @Valid @RequestBody com.example.wms.modules.system.dto.MenuImportRequest request) {
        com.example.wms.modules.system.dto.MenuImportResponse response = menuService.importMenuConfig(request);
        return Result.success(response);
    }

    @Operation(summary = "导出页面数据")
    @PostMapping("/export-data")
    @Log(module = "业务菜单", businessType = BusinessType.EXPORT, description = "导出页面数据", isSaveResponseData = false)
    public Result<com.example.wms.modules.system.dto.DataExportResponse> exportPageData(
            @Valid @RequestBody com.example.wms.modules.system.dto.DataExportRequest request) {
        com.example.wms.modules.system.dto.DataExportResponse response = menuService.exportPageData(request);
        return Result.success(response);
    }

    @Operation(summary = "大数据量同步导出（使用SXSSFWorkbook）")
    @PostMapping("/export-large-data")
    @Log(module = "业务菜单", businessType = BusinessType.EXPORT, description = "大数据量同步导出", isSaveResponseData = false)
    public void exportLargeData(
            @Valid @RequestBody com.example.wms.modules.system.dto.LargeDataExportRequest request,
            jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        menuService.exportLargeData(request, response);
    }

    @Operation(summary = "拖拽调整菜单层级与排序")
    @PostMapping("/reorder")
    @PreAuthorize(AuthExpressions.MENU)
    @Log(module = "菜单管理", businessType = BusinessType.UPDATE, description = "拖拽调整菜单层级与排序")
    public Result<Void> reorderMenuTree(@Valid @RequestBody MenuTreeMoveRequest request) {
        menuTreeReorderService.reorder(request);
        return Result.success();
    }

    // ========== 数据源查询相关接口 ==========

    @Operation(summary = "查询列数据源")
    @PostMapping("/data-source/query")
    public Result<List<Map<String, Object>>> queryDataSource(@RequestBody java.util.Map<String, Object> request) {
        List<Map<String, Object>> response = menuService.queryDataSource(request);
        return Result.success(response);
    }

}
