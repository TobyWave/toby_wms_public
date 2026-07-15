package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.example.wms.entity.SysMenu;
import com.example.wms.entity.SysButton;
import com.example.wms.entity.SysMenuArchive;
import com.example.wms.exception.BusinessException;
import com.example.wms.common.PasswordUtil;
import com.example.wms.modules.system.dto.*;
import com.example.wms.modules.system.dto.config.MenuConfigDO;
import com.example.wms.modules.system.dto.config.ColumnConfigDO;
import com.example.wms.modules.system.dto.config.ButtonConfigDO;
import com.example.wms.modules.system.dto.config.DetailTableConfigDO;
import com.example.wms.modules.system.dto.config.TreeTableConfigDO;
import com.example.wms.modules.system.mapper.MenuMapper;
import com.example.wms.modules.system.mapper.ButtonMapper;
import com.example.wms.modules.system.mapper.MenuArchiveMapper;
import com.example.wms.utils.SqlParserUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.time.LocalDateTime;

/**
 * 菜单Service - SQL配置菜单
 */
@Slf4j
@Service
public class MenuService {

    @Autowired
    private MenuMapper menuMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ButtonMapper buttonMapper;

    @Autowired
    private MenuArchiveMapper menuArchiveMapper;

    @Autowired
    private ProcedureExecutor procedureExecutor;

    /**
     * 动态查询字段名白名单正则：只允许字母/数字/下划线，杜绝字段名注入。
     * 字段名来自前端 params 的 key，不能参数化（SQL 结构的一部分），必须校验。
     */
    private static final java.util.regex.Pattern FIELD_NAME_PATTERN =
        java.util.regex.Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]*$");

    private void validateFieldName(String fieldName) {
        if (fieldName == null || !FIELD_NAME_PATTERN.matcher(fieldName).matches()) {
            throw new BusinessException("非法查询字段名: " + fieldName);
        }
    }

    /**
     * 获取当前登录用户名
     * @return 用户名，如果未登录返回null
     */
    private String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null ? authentication.getName() : null;
    }

    /**
     * 获取用户的菜单树
     * @param userId 用户ID
     * @param locale 语言代码
     * @return 菜单树
     */
    public List<MenuResponse> getUserMenuTree(Long userId, String locale) {
        List<SysMenu> menus = menuMapper.selectMenusByUserId(userId);
        return buildMenuTree(menus, 0L, locale);
    }

    /**
     * 获取所有菜单树（用于菜单管理）
     * @param locale 语言代码
     * @return 菜单树
     */
    public List<MenuResponse> getAllMenuTree(String locale) {
        List<SysMenu> menus = menuMapper.selectAllMenus();
        return buildMenuTree(menus, 0L, locale);
    }

    /**
     * 获取所有菜单树（用于菜单管理，不使用多语言）
     * @return 菜单树
     */
    public List<MenuResponse> getAllMenuTreeForManagement() {
        List<SysMenu> menus = menuMapper.selectAllMenus();
        return buildMenuTreeWithoutI18n(menus, 0L);
    }

    /**
     * 获取所有菜单权限树（包含按钮，用于角色权限配置）
     * @param selectedMenuIds 已选中的菜单ID集合
     * @param locale 语言代码
     * @return 菜单权限树
     */
    public List<MenuTreeResponse> getAllMenuPermissionTree(List<Long> selectedMenuIds, String locale) {
        List<SysMenu> menus = menuMapper.selectAllMenus();
        return buildMenuPermissionTree(menus, 0L, selectedMenuIds, locale);
    }

    /**
     * 获取所有菜单权限树（无选中状态）
     * @param locale 语言代码
     * @return 菜单权限树
     */
    public List<MenuTreeResponse> getAllMenuPermissionTree(String locale) {
        return getAllMenuPermissionTree(null, locale);
    }

    /**
     * 分页查询菜单列表
     * @param request 查询请求
     * @return 分页结果
     */
    public IPage<MenuResponse> getMenuPage(MenuQueryRequest request) {
        Page<SysMenu> page = new Page<>(1, 20);
        LambdaQueryWrapper<SysMenu> queryWrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(request.getPageName())) {
            queryWrapper.like(SysMenu::getPageName, request.getPageName());
        }
        if (StringUtils.hasText(request.getTypeCode())) {
            queryWrapper.eq(SysMenu::getTypeCode, request.getTypeCode());
        }
        if (request.getParentId() != null) {
            queryWrapper.eq(SysMenu::getParentId, request.getParentId());
        }
        if (request.getStatus() != null) {
            queryWrapper.eq(SysMenu::getStatus, request.getStatus());
        }

        queryWrapper.orderByAsc(SysMenu::getSortNumber);

        IPage<SysMenu> menuPage = menuMapper.selectPage(page, queryWrapper);

        // 转换为Response
        Page<MenuResponse> responsePage = new Page<>(menuPage.getCurrent(), menuPage.getSize(), menuPage.getTotal());
        List<MenuResponse> responses = menuPage.getRecords().stream()
                .map(this::buildMenuResponse)
                .collect(Collectors.toList());
        responsePage.setRecords(responses);

        return responsePage;
    }

    /**
     * 根据ID获取菜单详情
     * @param id 菜单ID
     * @return 菜单详情
     */
    public MenuResponse getMenuById(Long id) {
        SysMenu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException("菜单不存在");
        }
        return buildMenuResponse(menu);
    }

    /**
     * 根据ID获取菜单配置（缓存 2 小时）
     * @param id 菜单ID
     * @return 菜单配置
     */
    @Cacheable(value = "menuConfig", key = "#id")
    public MenuConfigDO getMenuConfig(Long id) {
        log.info("从数据库加载菜单配置: menuId={}", id);
        SysMenu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException("菜单不存在");
        }

        MenuConfigDO config = new MenuConfigDO();

        // 解析configJson中的列配置
        if (StringUtils.hasText(menu.getConfigJson())) {
            try {
                config = objectMapper.readValue(menu.getConfigJson(), MenuConfigDO.class);
            } catch (JsonProcessingException e) {
                throw new BusinessException("菜单配置解析失败: " + e.getMessage());
            }
        }

        // 查询该菜单下的所有按钮类型的子菜单
        LambdaQueryWrapper<SysMenu> buttonWrapper = new LambdaQueryWrapper<>();
        buttonWrapper.eq(SysMenu::getParentId, id)
                .eq(SysMenu::getStatus, 1)
                .in(SysMenu::getTypeCode, Arrays.asList(
                    "ButtonType_AddButton",
                    "ButtonType_EditButton",
                    "ButtonType_ViewButton",
                    "ButtonType_DeleteButton",
                    "ButtonType_SoftDeleteButton",
                    "ButtonType_ExportButton",
                    "ButtonType_OperationButton",
                    "ButtonType_CustomDialog"
                ))
                .orderByAsc(SysMenu::getSortNumber);

        List<SysMenu> buttonMenus = menuMapper.selectList(buttonWrapper);

        // 查询该菜单的按钮权限表（用于获取按钮ID和权限判断）
        LambdaQueryWrapper<SysButton> sysButtonWrapper = new LambdaQueryWrapper<>();
        sysButtonWrapper.eq(SysButton::getMenuId, id)
                .eq(SysButton::getStatus, 1)
                .orderByAsc(SysButton::getSortNumber);
        List<SysButton> sysButtons = buttonMapper.selectList(sysButtonWrapper);

        // 创建按钮ID到按钮配置的映射（用于后续匹配）
        Map<String, Long> buttonIdMap = new HashMap<>();
        for (SysButton sysButton : sysButtons) {
            buttonIdMap.put(sysButton.getButtonCode(), sysButton.getId());
        }

        // 优先使用configJson中的buttonList，如果为空才从数据库子菜单中读取
        if (config.getButtonList() == null || config.getButtonList().isEmpty()) {
            if (!buttonMenus.isEmpty()) {
                List<com.example.wms.modules.system.dto.config.ButtonConfigDO> buttonConfigs = new ArrayList<>();

                for (SysMenu buttonMenu : buttonMenus) {
                    com.example.wms.modules.system.dto.config.ButtonConfigDO buttonConfig =
                        new com.example.wms.modules.system.dto.config.ButtonConfigDO();
                    buttonConfig.setId(buttonMenu.getId());
                    buttonConfig.setButtonCode(buttonMenu.getTypeCode());
                    buttonConfig.setButtonName(buttonMenu.getPageName());
                    buttonConfig.setIcon(buttonMenu.getIcon());
                    buttonConfig.setTypeCode(buttonMenu.getTypeCode());

                    // 如果没有设置menuPositionCode，根据按钮类型设置默认值
                    String menuPositionCode = buttonMenu.getMenuPositionCode();
                    if (menuPositionCode == null || menuPositionCode.trim().isEmpty()) {
                        // 新增、导出按钮默认显示在按钮栏
                        if ("ButtonType_AddButton".equals(buttonMenu.getTypeCode()) ||
                            "ButtonType_ExportButton".equals(buttonMenu.getTypeCode())) {
                            menuPositionCode = "MenuPosition_ButtonBar";
                        }
                        // 编辑、查看、删除按钮默认显示在行操作
                        else {
                            menuPositionCode = "MenuPosition_Row";
                        }
                    }
                    buttonConfig.setMenuPositionCode(menuPositionCode);

                    buttonConfig.setSortNumber(buttonMenu.getSortNumber() != null ? buttonMenu.getSortNumber() : 999);
                    buttonConfigs.add(buttonConfig);
                }

                config.setButtonList(buttonConfigs);
            }
        } else {
            // 配置了 buttonList，需要为每个按钮添加 id 字段
            if (config.getButtonList() != null && !config.getButtonList().isEmpty()) {
                for (com.example.wms.modules.system.dto.config.ButtonConfigDO buttonConfig : config.getButtonList()) {
                    // 从 sysButton 表中查找对应的按钮ID
                    String buttonCode = buttonConfig.getButtonCode() != null ? buttonConfig.getButtonCode() : buttonConfig.getTypeCode();
                    if (buttonIdMap.containsKey(buttonCode)) {
                        buttonConfig.setId(buttonIdMap.get(buttonCode));
                    }
                }
            }

            // 同样为从表按钮添加 id 字段
            if (config.getDetailTables() != null && !config.getDetailTables().isEmpty()) {
                for (com.example.wms.modules.system.dto.config.DetailTableConfigDO detailTable : config.getDetailTables()) {
                    if (detailTable.getButtonList() != null && !detailTable.getButtonList().isEmpty()) {
                        for (com.example.wms.modules.system.dto.config.ButtonConfigDO buttonConfig : detailTable.getButtonList()) {
                            // 从 sysButton 表中查找对应的按钮ID
                            String buttonCode = buttonConfig.getButtonCode() != null ? buttonConfig.getButtonCode() : buttonConfig.getTypeCode();
                            if (buttonIdMap.containsKey(buttonCode)) {
                                buttonConfig.setId(buttonIdMap.get(buttonCode));
                            }
                        }
                    }
                }
            }
        }

        // 设置 i18nJson 配置（在 configJson 解析之后，确保不会被覆盖）
        config.setI18nJson(menu.getI18nJson());

        return config;
    }

    /**
     * 获取字段默认中文名称
     */
    private String getDefaultFieldName(String field) {
        Map<String, String> systemFieldNames = new java.util.HashMap<>();
        systemFieldNames.put("id", "ID");
        systemFieldNames.put("username", "用户名");
        systemFieldNames.put("password", "密码");
        systemFieldNames.put("nickname", "昵称");
        systemFieldNames.put("email", "邮箱");
        systemFieldNames.put("phone", "手机号");
        systemFieldNames.put("avatar", "头像");
        systemFieldNames.put("status", "状态");
        systemFieldNames.put("name", "名称");
        systemFieldNames.put("code", "编码");
        systemFieldNames.put("description", "描述");
        systemFieldNames.put("remark", "备注");
        systemFieldNames.put("createTime", "创建时间");
        systemFieldNames.put("updateTime", "更新时间");
        systemFieldNames.put("createBy", "创建人");
        systemFieldNames.put("updateBy", "更新人");
        systemFieldNames.put("deleted", "删除标识");
        systemFieldNames.put("isEnabled", "是否启用");
        systemFieldNames.put("sortNumber", "排序号");
        systemFieldNames.put("parentId", "父菜单");
        systemFieldNames.put("icon", "图标");
        systemFieldNames.put("url", "地址");
        systemFieldNames.put("sqlText", "SQL语句");
        systemFieldNames.put("configJson", "配置");
        systemFieldNames.put("tableName", "表名");

        return systemFieldNames.getOrDefault(field, field);
    }

    /**
     * 创建菜单
     * @param request 创建请求
     * @return 菜单响应
     */
    @Transactional
    public MenuResponse createMenu(MenuCreateRequest request) {
        // 验证父菜单是否存在
        if (request.getParentId() != null && request.getParentId() > 0) {
            SysMenu parentMenu = menuMapper.selectById(request.getParentId());
            if (parentMenu == null) {
                throw new BusinessException("父菜单不存在");
            }
        }

        // 验证并解析configJson
        if (StringUtils.hasText(request.getConfigJson())) {
            try {
                objectMapper.readValue(request.getConfigJson(), MenuConfigDO.class);
            } catch (JsonProcessingException e) {
                throw new BusinessException("菜单配置JSON格式错误: " + e.getMessage());
            }
        }

        SysMenu menu = new SysMenu();
        BeanUtils.copyProperties(request, menu);

        // 设置默认值
        if (menu.getSortNumber() == null) {
            menu.setSortNumber(0);
        }
        if (menu.getStatus() == null) {
            menu.setStatus(1);
        }

        menuMapper.insert(menu);

        // 自动同步按钮权限
        try {
            syncMenuButtons(menu.getId());
        } catch (Exception e) {
            log.warn("同步菜单按钮失败: menuId={}, error={}", menu.getId(), e.getMessage(), e);
            // 不抛出异常，避免影响菜单创建的主流程
        }

        return buildMenuResponse(menu);
    }

    /**
     * 更新菜单
     * @param request 更新请求
     * @return 菜单响应
     */
    @Transactional
    @CacheEvict(value = {"menuConfig", "i18nConfig"}, key = "#request.id")
    public MenuResponse updateMenu(MenuUpdateRequest request) {
        SysMenu existingMenu = menuMapper.selectById(request.getId());
        if (existingMenu == null) {
            throw new BusinessException("菜单不存在");
        }

        // 归档当前配置
        archiveMenuConfig(existingMenu, request.getChangeDescription() != null ? request.getChangeDescription() : "更新前自动归档");

        // 验证父菜单是否存在且不能设置为自己或自己的子菜单
        if (request.getParentId() != null && request.getParentId() > 0) {
            if (request.getParentId().equals(request.getId())) {
                throw new BusinessException("不能将菜单设置为自己的父菜单");
            }

            SysMenu parentMenu = menuMapper.selectById(request.getParentId());
            if (parentMenu == null) {
                throw new BusinessException("父菜单不存在");
            }

            // 检查是否是子菜单
            if (isChildMenu(request.getId(), request.getParentId())) {
                throw new BusinessException("不能将菜单设置为自己的子菜单");
            }
        }

        // 验证并解析configJson
        if (StringUtils.hasText(request.getConfigJson())) {
            try {
                objectMapper.readValue(request.getConfigJson(), MenuConfigDO.class);
            } catch (JsonProcessingException e) {
                throw new BusinessException("菜单配置JSON格式错误: " + e.getMessage());
            }
        }

        SysMenu menu = new SysMenu();
        BeanUtils.copyProperties(request, menu);

        menuMapper.updateById(menu);

        // 自动同步按钮权限
        try {
            syncMenuButtons(request.getId());
        } catch (Exception e) {
            log.warn("同步菜单按钮失败: menuId={}, error={}", request.getId(), e.getMessage(), e);
            // 不抛出异常，避免影响菜单更新的主流程
        }

        return buildMenuResponse(menu);
    }

    /**
     * 复制菜单
     * @param menuId 要复制的菜单ID
     * @return 复制后的菜单
     */
    @Transactional
    @CacheEvict(value = {"menuConfig", "i18nConfig"}, allEntries = true)
    public MenuResponse copyMenu(Long menuId) {
        SysMenu originalMenu = menuMapper.selectById(menuId);
        if (originalMenu == null) {
            throw new BusinessException("菜单不存在");
        }

        SysMenu newMenu = new SysMenu();
        BeanUtils.copyProperties(originalMenu, newMenu);
        newMenu.setId(IdWorker.getId());
        newMenu.setPageName(originalMenu.getPageName() + "(副本)");
        newMenu.setStatus(0); // 默认禁用
        newMenu.setCreateTime(LocalDateTime.now());
        newMenu.setUpdateTime(null);
        newMenu.setCreateBy(getCurrentUsername());
        newMenu.setUpdateBy(null);

        menuMapper.insert(newMenu);

        log.info("菜单复制成功: 原菜单ID={}, 新菜单ID={}", menuId, newMenu.getId());

        return buildMenuResponse(newMenu);
    }

    /**
     * 归档菜单配置
     * @param menu 菜单对象
     * @param changeDescription 变更说明
     */
    private void archiveMenuConfig(SysMenu menu, String changeDescription) {
        try {
            SysMenuArchive archive = new SysMenuArchive();
            BeanUtils.copyProperties(menu, archive);
            archive.setId(IdWorker.getId());
            archive.setMenuId(menu.getId());
            archive.setChangeDescription(changeDescription);
            archive.setArchiveTime(LocalDateTime.now());
            archive.setArchiveBy(getCurrentUsername());

            menuArchiveMapper.insert(archive);

            log.info("菜单配置归档成功: menuId={}, archiveId={}", menu.getId(), archive.getId());
        } catch (Exception e) {
            log.error("菜单配置归档失败: menuId={}, error={}", menu.getId(), e.getMessage(), e);
            // 归档失败不影响主流程
        }
    }

    /**
     * 获取菜单归档列表
     * @param menuId 菜单ID
     * @return 归档列表
     */
    public List<MenuArchiveResponse> getMenuArchiveList(Long menuId) {
        List<SysMenuArchive> archives = menuArchiveMapper.selectByMenuId(menuId);

        return archives.stream().map(archive -> MenuArchiveResponse.builder()
                .id(archive.getId())
                .menuId(archive.getMenuId())
                .pageName(archive.getPageName())
                .configJson(archive.getConfigJson())
                .sqlText(archive.getSqlText())
                .i18nJson(archive.getI18nJson())
                .tableName(archive.getTableName())
                .pageType(archive.getPageType())
                .changeDescription(archive.getChangeDescription())
                .archiveTime(archive.getArchiveTime())
                .archiveBy(archive.getArchiveBy())
                .updateTime(archive.getUpdateTime())
                .build())
                .collect(Collectors.toList());
    }

    /**
     * 回滚菜单配置
     * @param request 回滚请求
     * @return 回滚后的菜单
     */
    @Transactional
    @CacheEvict(value = {"menuConfig", "i18nConfig"}, allEntries = true)
    public MenuResponse rollbackMenuConfig(MenuRollbackRequest request) {
        SysMenuArchive archive = menuArchiveMapper.selectById(request.getArchiveId());
        if (archive == null) {
            throw new BusinessException("归档记录不存在");
        }

        // 构建回滚原因说明
        String rollbackReason = StringUtils.hasText(request.getChangeDescription())
                ? request.getChangeDescription()
                : "手动回滚";
        String backupDescription = String.format("回滚前自动备份（原因：%s）", rollbackReason);

        // 先归档当前配置（作为回滚前的备份），并保存回滚原因
        SysMenu currentMenu = menuMapper.selectById(archive.getMenuId());
        if (currentMenu != null) {
            archiveMenuConfig(currentMenu, backupDescription);
        }

        // 回滚配置
        SysMenu updateMenu = new SysMenu();
        updateMenu.setId(archive.getMenuId());
        updateMenu.setPageName(archive.getPageName());
        updateMenu.setIcon(archive.getIcon());
        updateMenu.setSqlText(archive.getSqlText());
        updateMenu.setConfigJson(archive.getConfigJson());
        updateMenu.setI18nJson(archive.getI18nJson());
        updateMenu.setTableName(archive.getTableName());
        updateMenu.setPageType(archive.getPageType());

        menuMapper.updateById(updateMenu);

        // 同步按钮权限
        try {
            syncMenuButtons(archive.getMenuId());
        } catch (Exception e) {
            log.warn("同步菜单按钮失败: menuId={}, error={}", archive.getMenuId(), e.getMessage(), e);
        }

        log.info("菜单配置回滚成功: menuId={}, archiveId={}, reason={}",
            archive.getMenuId(), archive.getId(), rollbackReason);

        return buildMenuResponse(updateMenu);
    }

    /**
     * 删除菜单
     * @param id 菜单ID
     */
    @Transactional
    @CacheEvict(value = {"menuConfig", "i18nConfig"}, key = "#id")
    public void deleteMenu(Long id) {
        SysMenu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException("菜单不存在");
        }

        // 检查是否有子菜单
        LambdaQueryWrapper<SysMenu> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysMenu::getParentId, id);
        Long childCount = menuMapper.selectCount(queryWrapper);
        if (childCount > 0) {
            throw new BusinessException("该菜单下还有子菜单，不能删除");
        }

        menuMapper.deleteById(id);
    }

    /**
     * 验证SQL安全性（防止SQL注入）
     * @param sql 要验证的SQL
     * @return true=安全, false=不安全
     */
    private boolean isSafeSql(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            return false;
        }

        String upperSql = sql.toUpperCase().trim();

        // 必须以SELECT开头
        if (!upperSql.startsWith("SELECT")) {
            return false;
        }

        // 危险关键词黑名单
        String[] dangerousKeywords = {
            "DROP", "DELETE", "TRUNCATE", "INSERT", "UPDATE",
            "ALTER", "CREATE", "EXEC", "EXECUTE", "SCRIPT",
            "JAVASCRIPT", "DECLARE", "CURSOR",
            "--", ";--", "/*", "*/",
            "XP_", "SP_", "GRANT", "REVOKE",
            "SHUTDOWN", "KILL"
        };

        for (String keyword : dangerousKeywords) {
            if (upperSql.contains(keyword)) {
                return false;
            }
        }

        // 检查是否包含多语句（分号）
        if (sql.contains(";") && !sql.trim().endsWith(";")) {
            return false;
        }

        // 检查是否包含注释符
        if (sql.contains("--") || sql.contains("/*")) {
            return false;
        }

        return true;
    }

    /**
     * 动态查询数据
     * @param request 查询请求
     * @return 查询结果
     */
    public IPage<Map<String, Object>> queryDynamicData(DynamicQueryRequest request) {
        SysMenu menu = null;

        // 如果传入了自定义SQL，只需要menuId用于权限验证，不一定需要对应菜单存在
        // 使用父页面的menuId来执行查询
        boolean hasCustomSql = StringUtils.hasText(request.getSql());

        if (!hasCustomSql) {
            // 没有自定义SQL时，必须验证菜单存在
            menu = menuMapper.selectById(request.getMenuId());
            if (menu == null) {
                throw new BusinessException("菜单不存在");
            }
        } else {
            // 有自定义SQL时，尝试获取菜单（用于排序配置等），不存在也不报错
            menu = menuMapper.selectById(request.getMenuId());
        }

        // 检查是否是增删改操作
        Map<String, Object> params = request.getParams();
        String action = params != null ? (String) params.get("_action") : null;
        String customSql = params != null ? (String) params.get("_sql") : null;
        String buttonConfigType = params != null ? (String) params.get("_buttonConfigType") : null;

        // 如果是存储过程调用
        if ("procedure".equals(buttonConfigType)) {
            String procedureName = params != null ? (String) params.get("_procedureName") : null;
            String procedureParams = params != null ? (String) params.get("_procedureParams") : null;
            String simpleParams = params != null ? (String) params.get("_simpleParams") : null;
            String returnType = params != null ? (String) params.get("_procedureReturnType") : null;

            return procedureExecutor.executeProcedure(
                procedureName,
                parseProcedureParams(procedureParams),
                simpleParams,
                params,
                returnType != null ? returnType : "resultSet",
                menu != null ? menu.getId() : null
            );
        }

        // 如果是自定义SQL操作（增删改）
        if (StringUtils.hasText(action) && StringUtils.hasText(customSql)) {
            return executeCustomSql(menu != null ? menu.getId() : null, customSql, params, action);
        }

        // 构建SQL：优先级：从表查询 > 自定义SQL > 菜单配置SQL
        String sql;

        // 1. 从表查询（最安全，从后端配置获取）
        // 两种模式：
        // a) 主从表模式：需要 masterKeyValue 来构建外键条件
        // b) 树表关联模式：使用 params 中的条件（如 linkField）
        if (request.getDetailTableIndex() != null) {
            // 从菜单配置中获取从表配置
            if (!StringUtils.hasText(menu.getConfigJson())) {
                throw new BusinessException("菜单配置为空，无法获取从表配置");
            }

            try {
                MenuConfigDO config = objectMapper.readValue(menu.getConfigJson(), MenuConfigDO.class);
                if (config.getDetailTables() == null || config.getDetailTables().isEmpty()) {
                    throw new BusinessException("菜单未配置从表");
                }

                int detailIndex = request.getDetailTableIndex();
                if (detailIndex < 0 || detailIndex >= config.getDetailTables().size()) {
                    throw new BusinessException("从表索引超出范围");
                }

                var detailTable = config.getDetailTables().get(detailIndex);
                if (!StringUtils.hasText(detailTable.getSqlText())) {
                    throw new BusinessException("从表SQL配置为空");
                }

                // 构建从表查询SQL
                sql = detailTable.getSqlText();

                // 使用 dataMapping 或 masterKeyValue 构建关联条件
                // 优先使用 dataMapping（多字段关联），降级使用单字段关联（向后兼容）
                if (hasDataMapping(detailTable)) {
                    // 新方式：使用 dataMapping 多字段关联
                    Map<String, Object> relationParams = new HashMap<>();
                    for (DetailTableConfigDO.DataMappingDO mapping : detailTable.getDataMapping()) {
                        Object value = getMappingValue(request, mapping);
                        if (value != null) {
                            relationParams.put(mapping.getTargetField(), value);
                        }
                    }
                    sql = appendWhereConditions(sql, relationParams);
                } else if (request.getMasterKeyValue() != null) {
                    // 旧方式兼容：使用 masterKeyValue 单字段关联
                    String linkField = detailTable.getLinkField();
                    String foreignKey = detailTable.getForeignKey();

                    if (!StringUtils.hasText(linkField) && !StringUtils.hasText(foreignKey)) {
                        throw new BusinessException("从表关联字段配置为空（请配置 dataMapping 或 linkField/foreignKey）");
                    }

                    String keyField = StringUtils.hasText(linkField) ? linkField : foreignKey;
                    Map<String, Object> relationParams = new HashMap<>();
                    relationParams.put(keyField, request.getMasterKeyValue());
                    sql = appendWhereConditions(sql, relationParams);
                }

                // 使用 buildDynamicSql 处理其他 params 条件（如搜索条件）
                sql = buildDynamicSql(sql, request.getParams());

            } catch (JsonProcessingException e) {
                throw new BusinessException("菜单配置解析失败");
            }
        }
        // 2. 自定义SQL（需要安全验证）
        else if (StringUtils.hasText(request.getSql())) {
            sql = request.getSql();
            if (!isSafeSql(sql)) {
                throw new BusinessException("SQL包含不安全的操作，已拒绝执行");
            }
        }
        // 3. 菜单配置SQL
        else {
            if (!StringUtils.hasText(menu.getSqlText())) {
                throw new BusinessException("菜单SQL配置为空");
            }
            sql = buildDynamicSql(menu.getSqlText(), request.getParams());
        }

        // 分页查询
        int pageNum = request.getPageNum() != null ? request.getPageNum() : 1;
        int pageSize = request.getPageSize() != null ? request.getPageSize() : 20;
        int offset = (pageNum - 1) * pageSize;

        // 构建排序（带白名单验证）
        String orderByClause = "";
        if (StringUtils.hasText(request.getSortField())) {
            // 如果提供了自定义SQL（按钮弹窗页面等场景），跳过白名单验证
            // 因为自定义SQL的列配置可能不在菜单的configJson中
            boolean skipWhiteListCheck = hasCustomSql;

            if (!skipWhiteListCheck) {
                try {
                    MenuConfigDO config = objectMapper.readValue(menu.getConfigJson(), MenuConfigDO.class);
                    List<ColumnConfigDO> columns = null;

                    // 根据查询类型获取对应的列配置
                    if (request.getDetailTableIndex() != null) {
                        // 从表查询
                        if (config.getDetailTables() != null && request.getDetailTableIndex() < config.getDetailTables().size()) {
                            columns = config.getDetailTables().get(request.getDetailTableIndex()).getColumnList();
                        }
                    } else {
                        // 主表查询
                        columns = config.getColumnList();
                    }

                    // 白名单验证：只允许配置的列作为排序字段
                    if (columns != null) {
                        boolean isValidSortField = columns.stream()
                                .anyMatch(col -> col.getField() != null && col.getField().equals(request.getSortField()));

                        if (!isValidSortField) {
                            // 字段不在白名单中，忽略排序参数（安全考虑）
                            log.warn("排序字段 {} 不在白名单中，已忽略", request.getSortField());
                            request.setSortField(null);
                            request.setSortOrder(null);
                        }
                    }
                } catch (JsonProcessingException e) {
                    log.warn("菜单配置解析失败，忽略排序参数: {}", e.getMessage());
                    request.setSortField(null);
                    request.setSortOrder(null);
                }
            }

            // 如果验证通过或跳过验证，构建排序子句
            if (StringUtils.hasText(request.getSortField())) {
                String sortOrder = StringUtils.hasText(request.getSortOrder()) ? request.getSortOrder() : "ASC";
                // 验证排序规则只能是 ASC 或 DESC
                if ("ASC".equalsIgnoreCase(sortOrder) || "DESC".equalsIgnoreCase(sortOrder)) {
                    // 防止SQL注入：只允许字母、数字、下划线
                    String safeSortField = request.getSortField().replaceAll("[^a-zA-Z0-9_]", "");
                    if (!safeSortField.equals(request.getSortField())) {
                        log.warn("排序字段包含非法字符，已清理: {} -> {}", request.getSortField(), safeSortField);
                    }
                    orderByClause = " ORDER BY " + safeSortField + " " + sortOrder;
                }
            }
        }

        // 查询总数
        String countSql = "SELECT COUNT(*) FROM (" + sql + ") AS tmp";
        Long total = jdbcTemplate.queryForObject(countSql, Long.class);
        if (total == null) {
            total = 0L;
        }

        // 查询数据（添加排序）
        String dataSql = sql + orderByClause + " LIMIT " + pageSize + " OFFSET " + offset;
        List<Map<String, Object>> records = jdbcTemplate.queryForList(dataSql);

        // 应用多语言翻译到列数据
        if (StringUtils.hasText(request.getI18nConfig()) && StringUtils.hasText(request.getLocale())) {
            records = applyI18nToRecords(records, request.getI18nConfig(), request.getLocale());
        }

        // 构建分页结果
        Page<Map<String, Object>> page = new Page<>(pageNum, pageSize, total);
        page.setRecords(records);
        return page;
    }

    /**
     * 执行自定义SQL（增删改）
     * @param menuId 菜单ID
     * @param sql SQL语句
     * @param params 参数
     * @param action 操作类型
     * @return 执行结果
     */
    @Transactional(rollbackFor = Exception.class)
    private IPage<Map<String, Object>> executeCustomSql(Long menuId, String sql, Map<String, Object> params, String action) {
        // 检测是否为多条SQL(通过分号数量判断)
        int semicolonCount = sql.length() - sql.replace(";", "").length();

        if (semicolonCount > 1) {
            // 多条SQL,使用批量执行逻辑
            return executeMultipleSql(menuId, sql, params, action);
        } else {
            // 单条SQL,使用原有逻辑
            return executeSingleSql(menuId, sql, params, action);
        }
    }

    /**
     * 执行多条SQL语句
     * 所有SQL在单个事务中执行,任何失败则全部回滚
     *
     * @param menuId 菜单ID
     * @param sql SQL文本(包含多条用分号分隔的SQL)
     * @param params 参数
     * @param action 操作类型
     * @return 执行结果
     */
    private IPage<Map<String, Object>> executeMultipleSql(Long menuId, String sql, Map<String, Object> params, String action) {
        log.info("检测到多条SQL语句,开始批量执行");

        // 解析多条SQL
        List<String> sqlStatements;
        try {
            sqlStatements = SqlParserUtil.parseMultipleSql(sql);
        } catch (BusinessException e) {
            log.error("解析多条SQL失败: {}", e.getMessage());
            throw e;
        }

        // 验证SQL语句
        try {
            SqlParserUtil.validateSqlStatements(sqlStatements);
        } catch (BusinessException e) {
            log.error("验证SQL语句失败: {}", e.getMessage());
            throw e;
        }

        log.info("解析到{}条SQL语句,开始执行", sqlStatements.size());

        // 记录执行结果
        List<SqlExecutionResult> executionResults = new ArrayList<>();

        try {
            // 依次执行每条SQL
            for (int i = 0; i < sqlStatements.size(); i++) {
                String singleSql = sqlStatements.get(i);
                long startTime = System.currentTimeMillis();

                try {
                    log.info("执行第{}/{}条SQL: {}", i + 1, sqlStatements.size(), singleSql);

                    // 执行单条SQL
                    IPage<Map<String, Object>> result = executeSingleSql(menuId, singleSql, params, action);

                    long executionTime = System.currentTimeMillis() - startTime;

                    // 记录成功结果
                    SqlExecutionResult execResult = SqlExecutionResult.success(
                            i + 1,
                            singleSql,
                            executionTime,
                            null // 影响行数需要从JDBC中获取,这里简化处理
                    );
                    executionResults.add(execResult);

                    log.info("第{}/{}条SQL执行成功,耗时{}ms", i + 1, sqlStatements.size(), executionTime);

                } catch (Exception e) {
                    long executionTime = System.currentTimeMillis() - startTime;

                    // 记录失败结果
                    SqlExecutionResult execResult = SqlExecutionResult.failure(
                            i + 1,
                            singleSql,
                            e.getMessage(),
                            executionTime
                    );
                    executionResults.add(execResult);

                    // 抛出异常,触发事务回滚
                    String errorMsg = String.format(
                            "执行第%d/%d条SQL失败: %s。事务已回滚。",
                            i + 1,
                            sqlStatements.size(),
                            e.getMessage()
                    );
                    log.error(errorMsg);
                    log.error("失败的SQL: {}", singleSql);

                    // 输出已执行的SQL结果
                    if (!executionResults.isEmpty()) {
                        log.error("已执行的SQL:");
                        for (SqlExecutionResult result : executionResults) {
                            log.error("  - {}", result.getDescription());
                        }
                    }

                    throw new BusinessException(errorMsg, e);
                }
            }

            // 所有SQL执行成功
            log.info("所有{}条SQL执行成功", sqlStatements.size());

            // 返回成功结果
            Page<Map<String, Object>> page = new Page<>(1, 1, 0);
            page.setRecords(new java.util.ArrayList<>());
            return page;

        } catch (BusinessException e) {
            // 重新抛出业务异常
            throw e;
        } catch (Exception e) {
            // 其他异常也抛出,触发回滚
            throw new BusinessException("执行多条SQL时发生异常: " + e.getMessage(), e);
        }
    }

    /**
     * 执行单条SQL语句
     *
     * @param menuId 菜单ID
     * @param sql SQL语句
     * @param params 参数
     * @param action 操作类型
     * @return 执行结果
     */
    private IPage<Map<String, Object>> executeSingleSql(Long menuId, String sql, Map<String, Object> params, String action) {
        // 移除特殊参数
        Map<String, Object> cleanParams = new java.util.HashMap<>(params);
        cleanParams.remove("_action");
        cleanParams.remove("_sql");
        cleanParams.remove("_pageColumnConfig");

        // 获取菜单配置,识别密码字段和主键字段名
        List<String> passwordFields = new java.util.ArrayList<>();
        String idFieldName = null; // 从列配置中获取主键字段名
        try {
            // 优先使用请求中传递的弹窗页面列配置
            String pageColumnConfigJson = (String) params.get("_pageColumnConfig");

            List<ColumnConfigDO> columns = null;

            if (StringUtils.hasText(pageColumnConfigJson)) {
                // 从传递的配置中解析列配置
                log.debug("使用传递的弹窗页面列配置");
                columns = objectMapper.readValue(pageColumnConfigJson,
                    new TypeReference<List<ColumnConfigDO>>() {});
            } else {
                // 降级：从菜单配置中获取（原有逻辑）
                SysMenu menu = menuMapper.selectById(menuId);
                if (menu != null && StringUtils.hasText(menu.getConfigJson())) {
                    MenuConfigDO config = objectMapper.readValue(menu.getConfigJson(), MenuConfigDO.class);
                    columns = config.getColumnList();
                }
            }

            // 从列配置中提取密码字段和主键字段
            if (columns != null) {
                for (ColumnConfigDO column : columns) {
                    // 识别密码字段
                    if ("ControlType_Password".equals(column.getControlTypeCode())) {
                        passwordFields.add(column.getField());
                    }

                    // 查找主键字段
                    if (idFieldName == null && column.getIsPrimaryKey() != null && column.getIsPrimaryKey()) {
                        idFieldName = column.getField();
                        log.debug("从列配置中找到主键字段: {}", idFieldName);
                    }
                }
            }

            // 如果没有找到主键字段，使用默认值
            if (idFieldName == null) {
                idFieldName = "id";
                log.debug("未找到主键配置，使用默认值: {}", idFieldName);
            }
        } catch (JsonProcessingException e) {
            // 如果解析失败,使用默认值
            idFieldName = "id";
            log.warn("解析列配置失败，使用默认ID字段名: id", e);
        }

        // 获取当前用户信息（用于默认值）
        String currentUser = getCurrentUsername();
        String currentTime = java.time.LocalDateTime.now().toString();

        // 替换SQL中的参数占位符 #{fieldName}
        String processedSql = sql;
        if (cleanParams != null && !cleanParams.isEmpty()) {
            for (Map.Entry<String, Object> entry : cleanParams.entrySet()) {
                String placeholder = "#{" + entry.getKey() + "}";
                Object valueObj = entry.getValue();

                // 特殊处理：如果是新增操作，且字段匹配配置的ID字段名，则自动生成雪花ID
                if ("add".equals(action) && idFieldName.equalsIgnoreCase(entry.getKey())) {
                    // 检查参数值是否为空或为0
                    if (valueObj == null ||
                        (valueObj instanceof Number && ((Number) valueObj).longValue() == 0L) ||
                        (valueObj instanceof String && ((String) valueObj).isEmpty())) {
                        // 生成雪花ID
                        long snowflakeId = IdWorker.getId();
                        processedSql = processedSql.replace(placeholder, String.valueOf(snowflakeId));
                        log.debug("自动生成雪花ID: {} -> {} (配置的ID字段名: {})", entry.getKey(), snowflakeId, idFieldName);
                        continue;
                    }
                }

                if (valueObj == null) {
                    // null值处理 - 根据操作类型和字段名设置默认值
                    String defaultValue = getDefaultValue(action, entry.getKey(), currentUser, currentTime);
                    processedSql = processedSql.replace(placeholder, defaultValue);
                } else if (valueObj instanceof Boolean) {
                    // 布尔值转换为数字: true -> 1, false -> 0
                    String value = (Boolean) valueObj ? "1" : "0";
                    processedSql = processedSql.replace(placeholder, value);
                } else if (valueObj instanceof String) {
                    // 字符串类型（加引号）
                    String value = (String) valueObj;

                    // 检查是否是密码字段
                    boolean isPasswordField = passwordFields.contains(entry.getKey());

                    // 密码字段特殊处理
                    if (isPasswordField && "edit".equals(action) && value.isEmpty()) {
                        // 编辑模式下,如果密码为空,则保持原值不变
                        // 使用一个特殊的标记,后面会替换为 字段名 = 字段名
                        processedSql = processedSql.replace(placeholder, "__KEEP_ORIGINAL__");
                        continue;
                    }

                    if (value.isEmpty()) {
                        // 空字符串处理 - 根据操作类型和字段名设置默认值
                        String defaultValue = getDefaultValue(action, entry.getKey(), currentUser, currentTime);
                        if (!defaultValue.equals("''")) {
                            // 如果默认值不是空字符串，使用默认值
                            processedSql = processedSql.replace(placeholder, defaultValue);
                        } else {
                            // 否则使用空字符串
                            processedSql = processedSql.replace(placeholder, "''");
                        }
                    } else {
                        // 检查是否是日期时间格式并处理
                        if (value.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}.*")) {
                            // ISO 8601格式的日期时间，需要转换为MySQL格式
                            // 提取时间部分判断
                            String timePart = value.substring(11, 19); // HH:MM:SS
                            if ("00:00:00".equals(timePart)) {
                                // 如果时间为00:00:00，视为DATE类型，只保留日期部分
                                value = value.substring(0, 10); // 只保留 YYYY-MM-DD
                                log.debug("检测到纯日期格式（时间00:00:00），转换为DATE: {}", value);
                            } else {
                                // 有具体时间，转换为MySQL DATETIME 格式
                                // 去掉毫秒和时区，只保留 YYYY-MM-DD HH:MM:SS
                                if (value.length() > 19) {
                                    value = value.substring(0, 19).replace("T", " ");
                                } else {
                                    value = value.replace("T", " ");
                                }
                                log.debug("检测到日期时间格式，转换为DATETIME: {}", value);
                            }
                        } else if (value.matches("\\d{4}-\\d{2}-\\d{2}")) {
                            // 纯日期格式 YYYY-MM-DD，直接使用
                            log.debug("检测到纯日期格式: {}", value);
                        }

                        // 密码字段加密
                        if (isPasswordField) {
                            value = PasswordUtil.encode(value);
                        }

                        processedSql = processedSql.replace(placeholder, "'" + value + "'");
                    }
                } else if (valueObj instanceof List) {
                    // 数组/列表类型 - 支持 IN 子句批量操作
                    @SuppressWarnings("unchecked")
                    List<Object> valueList = (List<Object>) valueObj;

                    if (valueList.isEmpty()) {
                        // 空列表：替换为无效条件（不会匹配任何记录）
                        processedSql = processedSql.replace(placeholder, "NULL");
                        log.debug("批量操作参数 {} 的列表为空，替换为 NULL", entry.getKey());
                    } else {
                        // 构建逗号分隔的值列表
                        StringBuilder inValues = new StringBuilder();
                        for (int i = 0; i < valueList.size(); i++) {
                            Object item = valueList.get(i);
                            if (i > 0) {
                                inValues.append(",");
                            }

                            if (item instanceof String) {
                                // 字符串需要加引号
                                inValues.append("'").append(item.toString().replace("'", "''")).append("'");
                            } else {
                                // 数字类型直接转换
                                inValues.append(item != null ? item.toString() : "NULL");
                            }
                        }
                        processedSql = processedSql.replace(placeholder, inValues.toString());
                        log.debug("批量操作参数 {} 展开: {} -> {}", entry.getKey(), placeholder, inValues);
                    }
                } else {
                    // 其他类型直接转换为字符串（不加引号，用于数字类型）
                    processedSql = processedSql.replace(placeholder, valueObj.toString());
                }
            }
        }

        // 处理保持原值的密码字段
        // 将 password = '__KEEP_ORIGINAL__' 替换为 password = password
        processedSql = processedSql.replaceAll("(\\w+)\\s*=\\s*'__KEEP_ORIGINAL__'", "$1 = $1");

        // 记录最终执行的SQL（用于调试）
        log.info("执行SQL操作 - action: {}, SQL: {}", action, processedSql);

        try {
            if ("delete".equals(action)) {
                // 删除操作
                jdbcTemplate.execute(processedSql);
                // 返回空结果
                Page<Map<String, Object>> page = new Page<>(1, 1, 0);
                page.setRecords(new java.util.ArrayList<>());
                return page;
            } else if ("add".equals(action) || "edit".equals(action)) {
                // 新增或修改操作 - 使用 update() 方法获取受影响的行数
                int affectedRows = jdbcTemplate.update(processedSql);
                log.info("{} 操作影响了 {} 行", action, affectedRows);
                // 返回包含受影响行数的结果
                Page<Map<String, Object>> page = new Page<>(1, 1, affectedRows > 0 ? 1 : 0);
                page.setRecords(new java.util.ArrayList<>());
                // 将受影响行数放在 total 字段中，便于前端判断
                page.setTotal(affectedRows);
                return page;
            }
            else if ("custom".equals(action)) {
                // 自定义操作 - 执行 SQL 并返回查询结果
                // 如果 SQL 是 SELECT 查询，返回结果
                if (processedSql.trim().toUpperCase().startsWith("SELECT")) {
                    List<Map<String, Object>> results = jdbcTemplate.queryForList(processedSql);
                    Page<Map<String, Object>> page = new Page<>(1, results.size(), results.size());
                    page.setRecords(results);
                    return page;
                } else {
                    // 非查询SQL，执行后返回空结果
                    jdbcTemplate.execute(processedSql);
                    Page<Map<String, Object>> page = new Page<>(1, 1, 0);
                    page.setRecords(new java.util.ArrayList<>());
                    return page;
                }
            }
            else if ("export".equals(action)) {
                // 导出操作 - 执行 SQL 并返回查询结果
                if (processedSql.trim().toUpperCase().startsWith("SELECT")) {
                    List<Map<String, Object>> results = jdbcTemplate.queryForList(processedSql);
                    Page<Map<String, Object>> page = new Page<>(1, results.size(), results.size());
                    page.setRecords(results);
                    return page;
                } else {
                    throw new BusinessException("导出操作只支持SELECT查询");
                }
            }
            else {
                throw new BusinessException("不支持的操作类型: " + action);
            }
        } catch (Exception e) {
            throw new BusinessException("执行SQL失败: " + e.getMessage());
        }
    }

    /**
     * 应用多语言翻译到查询结果记录
     * @param records 查询结果记录
     * @param i18nConfigJson 多语言配置JSON
     * @param locale 语言代码
     * @return 应用翻译后的记录
     */
    private List<Map<String, Object>> applyI18nToRecords(
            List<Map<String, Object>> records,
            String i18nConfigJson,
            String locale) {
        if (records == null || records.isEmpty()) {
            return records;
        }

        try {
            // 解析 i18n 配置
            Map<String, Object> i18nConfig = objectMapper.readValue(i18nConfigJson, new TypeReference<Map<String, Object>>() {});

            // 获取弹窗按钮的翻译配置
            Map<String, Object> buttons = (Map<String, Object>) i18nConfig.get("buttons");
            if (buttons == null || buttons.isEmpty()) {
                return records;
            }

            // 遍历每个按钮的翻译配置
            for (Map.Entry<String, Object> buttonEntry : buttons.entrySet()) {
                Map<String, Object> buttonConfig = (Map<String, Object>) buttonEntry.getValue();
                Map<String, Object> dialogConfig = (Map<String, Object>) buttonConfig.get("dialogConfig");
                if (dialogConfig == null) {
                    continue;
                }

                // 应用列字段翻译
                Map<String, Object> columns = (Map<String, Object>) dialogConfig.get("columns");
                if (columns != null && !columns.isEmpty()) {
                    for (Map<String, Object> record : records) {
                        for (Map.Entry<String, Object> columnEntry : columns.entrySet()) {
                            String fieldName = columnEntry.getKey();
                            Map<String, Object> columnI18n = (Map<String, Object>) columnEntry.getValue();
                            Map<String, Object> labelConfig = (Map<String, Object>) columnI18n.get("label");

                            if (labelConfig != null && labelConfig.containsKey(locale)) {
                                String translatedLabel = (String) labelConfig.get(locale);
                                // 如果记录中有这个字段，替换其值
                                if (record.containsKey(fieldName)) {
                                    Object originalValue = record.get(fieldName);
                                    record.put(fieldName + "_i18n", translatedLabel);
                                    // 保留原始值在另一个字段中（如果需要）
                                    // record.put(fieldName + "_original", originalValue);
                                }
                            }
                        }
                    }
                }

                // 应用按钮翻译
                Map<String, Object> dialogButtons = (Map<String, Object>) dialogConfig.get("buttons");
                if (dialogButtons != null && !dialogButtons.isEmpty()) {
                    // 按钮翻译通常用于前端显示，这里可以记录到某个特殊字段
                    // 或者直接忽略，因为按钮翻译主要在前端处理
                }
            }

        } catch (JsonProcessingException e) {
            log.warn("解析 i18n 配置失败: {}", e.getMessage());
        }

        return records;
    }

    /**
     * 获取字段默认值
     * @param action 操作类型（add/edit）
     * @param fieldName 字段名
     * @param currentUser 当前用户
     * @param currentTime 当前时间
     * @return 默认值的SQL表示
     */
    private String getDefaultValue(String action, String fieldName, String currentUser, String currentTime) {
        // 时间格式化（去掉T，转换为MySQL格式）
        String formattedTime = currentTime.replace("T", " ");

        // 新增操作的默认值
        if ("add".equals(action)) {
            switch (fieldName) {
                case "status":
                    return "1"; // 默认启用
                case "deleted":
                    return "0"; // 默认未删除
                case "create_by":
                    return "'" + (currentUser != null ? currentUser : "system") + "'";
                case "create_time":
                    return "'" + formattedTime + "'";
                case "update_by":
                    return "NULL"; // 新增时update_by为NULL
                case "update_time":
                    return "NULL"; // 新增时update_time为NULL
                default:
                    return "''"; // 其他字符串字段默认为空字符串
            }
        }

        // 编辑操作的默认值
        if ("edit".equals(action)) {
            switch (fieldName) {
                case "update_by":
                    return "'" + (currentUser != null ? currentUser : "system") + "'";
                case "update_time":
                    return "'" + formattedTime + "'";
                default:
                    return "NULL"; // 编辑时其他字段为NULL表示不更新
            }
        }

        // 默认返回NULL
        return "NULL";
    }

    /**
     * 根据SQL自动生成列配置
     * @param sql SQL语句
     * @return 列配置列表
     */
    public List<Map<String, Object>> generateColumnsFromSql(String sql) {
        try {
            // 常见系统字段的中文名称映射
            Map<String, String> systemFieldNames = new java.util.HashMap<>();
            systemFieldNames.put("id", "ID");
            systemFieldNames.put("status", "状态");
            systemFieldNames.put("deleted", "软删除");
            systemFieldNames.put("create_by", "创建人");
            systemFieldNames.put("create_time", "创建时间");
            systemFieldNames.put("update_by", "更新人");
            systemFieldNames.put("update_time", "更新时间");
            systemFieldNames.put("remark", "备注");
            systemFieldNames.put("oper_name", "操作人");
            systemFieldNames.put("oper_time", "操作时间");
            systemFieldNames.put("oper_param", "请求参数");
            systemFieldNames.put("json_result", "返回结果");
            systemFieldNames.put("oper_ip", "操作IP");
            systemFieldNames.put("cost_time", "耗时");

            // 使用 ResultSetMetaData 获取列信息，不需要实际数据
            List<Map<String, Object>> columns = new java.util.ArrayList<>();

            jdbcTemplate.execute((Connection conn) -> {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    // 设置最大获取行数为1，避免查询大量数据
                    ps.setMaxRows(1);
                    try (java.sql.ResultSet rs = ps.executeQuery()) {
                        java.sql.ResultSetMetaData metaData = rs.getMetaData();
                        int columnCount = metaData.getColumnCount();

                        for (int i = 1; i <= columnCount; i++) {
                            String fieldName = metaData.getColumnLabel(i);
                            if (fieldName == null || fieldName.isEmpty()) {
                                fieldName = metaData.getColumnName(i);
                            }

                            String fieldLower = fieldName.toLowerCase();

                            Map<String, Object> columnMap = new java.util.HashMap<>();
                            columnMap.put("field", fieldName);
                            String columnName = systemFieldNames.get(fieldName);
                            columnMap.put("columnName", columnName != null ? columnName : "");
                            columnMap.put("width", "");
                            // id字段在表单中默认隐藏
                            columnMap.put("isHidden", "id".equals(fieldLower));
                            columnMap.put("isReadonly", true);
                            columnMap.put("isSearchable", false);
                            columnMap.put("isFuzzySearchable", false);
                            columnMap.put("isAdvancedSearch", false);

                            // 根据字段名自动设置控件类型
                            String controlTypeCode = "ControlType_String";
                            if ("status".equals(fieldLower) || "deleted".equals(fieldLower)) {
                                controlTypeCode = "ControlType_Boolean";
                            } else if ("create_time".equals(fieldLower) || "update_time".equals(fieldLower)
                                    || "oper_time".equals(fieldLower)) {
                                controlTypeCode = "ControlType_DateTime";
                            }
                            columnMap.put("controlTypeCode", controlTypeCode);

                            columns.add(columnMap);
                        }
                    }
                }
                return null;
            });

            return columns;

        } catch (Exception e) {
            throw new BusinessException("SQL执行失败: " + e.getMessage());
        }
    }

    /**
     * 构建动态SQL
     * @param sqlTemplate SQL模板
     * @param params 参数
     * @return 完整SQL
     */
    private String buildDynamicSql(String sqlTemplate, Map<String, Object> params) {
        String sql = sqlTemplate;

        // 替换 ${params} 占位符
        if (params != null && !params.isEmpty()) {
            StringBuilder whereClause = new StringBuilder();
            int index = 0;
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                Object value = entry.getValue();

                // 跳过 null 值、空字符串、空数组
                if (value == null) {
                    continue;
                }

                // 检查是否是空数组或空集合
                if (value instanceof java.util.Collection && ((java.util.Collection<?>) value).isEmpty()) {
                    continue;
                }

                // 检查是否是空数组
                if (value.getClass().isArray() && java.lang.reflect.Array.getLength(value) == 0) {
                    continue;
                }

                // 转换为字符串并检查是否为空
                String strValue = String.valueOf(value);
                if (strValue.isEmpty() || "[]".equals(strValue)) {
                    continue;
                }

                // 跳过特殊参数（以下划线开头的内部参数）
                String fieldName = entry.getKey();
                if (fieldName.startsWith("_")) {
                    continue;
                }

                if (index > 0) {
                    whereClause.append(" AND ");
                }

                // 检查是否是模糊查询（以 Fuzzy: 开头）
                if (strValue.startsWith("Fuzzy:")) {
                    String actualValue = strValue.substring(6); // 移除 "Fuzzy:" 前缀
                    whereClause.append(fieldName).append(" LIKE '%").append(actualValue).append("%'");
                } else if (strValue.startsWith("IN:")) {
                    // IN 查询（以 IN: 开头）
                    String actualValue = strValue.substring(3); // 移除 "IN:" 前缀
                    // 将逗号分隔的值转换为 IN ('value1', 'value2') 格式
                    String[] values = actualValue.split(",");
                    StringBuilder inValues = new StringBuilder();
                    for (int i = 0; i < values.length; i++) {
                        if (i > 0) {
                            inValues.append(",");
                        }
                        inValues.append("'").append(values[i].trim()).append("'");
                    }
                    whereClause.append(fieldName).append(" IN (").append(inValues).append(")");
                } else if (fieldName.endsWith("_start")) {
                    // 检查是否是范围查询（字段名以 _start 结尾）
                    String baseFieldName = fieldName.substring(0, fieldName.length() - 6); // 移除 "_start"
                    Object endValue = params.get(baseFieldName + "_end");

                    if (endValue != null && !"".equals(endValue)) {
                        // 同时有起始和结束值，构建范围查询
                        whereClause.append(baseFieldName).append(" >= '").append(strValue).append("'");
                        whereClause.append(" AND ").append(baseFieldName).append(" <= '").append(endValue).append("'");
                        // 跳过后续的 _end 字段处理
                        params.remove(baseFieldName + "_end");
                    } else {
                        // 只有起始值，使用 >=
                        whereClause.append(baseFieldName).append(" >= '").append(strValue).append("'");
                    }
                } else if (fieldName.endsWith("_end")) {
                    // 检查是否是范围查询（字段名以 _end 结尾）
                    String baseFieldName = fieldName.substring(0, fieldName.length() - 4); // 移除 "_end"
                    Object startValue = params.get(baseFieldName + "_start");

                    // 如果已经有 _start 处理过了，跳过
                    if (startValue == null || "".equals(startValue)) {
                        // 只有结束值，使用 <=
                        whereClause.append(baseFieldName).append(" <= '").append(strValue).append("'");
                    }
                    // 如果有 _start，已经被 _start 分支处理过了，这里跳过
                } else {
                    // 精确查询
                    whereClause.append(fieldName).append(" = '").append(strValue).append("'");
                }

                index++;
            }

            // 如果SQL中有 ${params} 占位符，替换它
            if (sql.contains("${params}")) {
                if (whereClause.length() > 0) {
                    sql = sql.replace("${params}", "AND " + whereClause);
                } else {
                    sql = sql.replace("${params}", "");
                }
            } else {
                // 如果SQL中没有 ${params} 占位符，尝试在 WHERE 或 ORDER BY 之前插入
                if (whereClause.length() > 0) {
                    // 查找 WHERE 或 ORDER BY 的位置
                    int whereIndex = sql.toUpperCase().indexOf(" WHERE ");
                    int orderIndex = sql.toUpperCase().indexOf(" ORDER BY ");
                    int insertIndex = -1;

                    if (whereIndex != -1) {
                        // 已有 WHERE 子句，需要在 WHERE 条件之后添加 AND 条件
                        // 找到 ORDER BY 的位置，如果有的话
                        int whereEndIndex = sql.length();
                        if (orderIndex != -1 && orderIndex > whereIndex) {
                            whereEndIndex = orderIndex;
                        }
                        insertIndex = whereEndIndex;
                    } else if (orderIndex != -1) {
                        // 没有 WHERE，但有 ORDER BY，在 ORDER BY 之前插入
                        insertIndex = orderIndex;
                    } else {
                        // 既没有 WHERE 也没有 ORDER BY，在末尾添加
                        insertIndex = sql.length();
                    }

                    if (insertIndex != -1) {
                        if (whereIndex != -1) {
                            // 已有 WHERE，添加 AND
                            sql = sql.substring(0, insertIndex) + " AND " + whereClause.toString() + sql.substring(insertIndex);
                        } else {
                            // 没有 WHERE，添加 WHERE
                            sql = sql.substring(0, insertIndex) + " WHERE " + whereClause.toString() + sql.substring(insertIndex);
                        }
                    }
                }
            }
        } else {
            sql = sql.replace("${params}", "");
        }

        return sql;
    }

    /**
     * 构建参数化动态 SQL（消除 SQL 注入）。
     * 返回 SqlWithParams：SQL 用 :wpN 占位符，值在 params Map 中。
     * 字段名经白名单校验，值全部参数化，杜绝拼接注入。
     *
     * 语义与 buildDynamicSql 等价，仅执行方式不同（参数化 vs 拼接）。
     * 逐分支对照：模糊查询 / IN 查询 / 范围查询 _start / 范围查询 _end / 精确查询。
     */
    private SqlWithParams buildDynamicSqlParametrized(String sqlTemplate, Map<String, Object> params) {
        String sql = sqlTemplate;
        Map<String, Object> paramMap = new LinkedHashMap<>();

        if (params == null || params.isEmpty()) {
            if (sql.contains("${params}")) {
                sql = sql.replace("${params}", "");
            }
            return new SqlWithParams(sql, paramMap);
        }

        // 复制 params：原 buildDynamicSql 在 _start 分支会调用 params.remove(_end)，
        // 直接遍历会触发 ConcurrentModificationException，所以原方法其实依赖了
        // LinkedHashMap 迭代序与 remove 时机。这里用 workingParams 副本避免修改入参，
        // 并用 consumedKeys 显式标记已被 _start 消费过的 _end 键。
        Map<String, Object> workingParams = new LinkedHashMap<>(params);

        StringBuilder whereClause = new StringBuilder();
        java.util.Set<String> consumedKeys = new java.util.HashSet<>();
        int paramSeq = 0;
        int index = 0;

        for (Map.Entry<String, Object> entry : workingParams.entrySet()) {
            Object value = entry.getValue();
            String fieldName = entry.getKey();

            if (consumedKeys.contains(fieldName)) {
                continue;
            }

            // 跳过 null 值
            if (value == null) {
                continue;
            }

            // 跳过空集合
            if (value instanceof java.util.Collection && ((java.util.Collection<?>) value).isEmpty()) {
                continue;
            }

            // 跳过空数组
            if (value.getClass().isArray() && java.lang.reflect.Array.getLength(value) == 0) {
                continue;
            }

            // 转字符串并跳过空串 / "[]"
            String strValue = String.valueOf(value);
            if (strValue.isEmpty() || "[]".equals(strValue)) {
                continue;
            }

            // 跳过下划线开头的内部参数
            if (fieldName.startsWith("_")) {
                continue;
            }

            if (index > 0) {
                whereClause.append(" AND ");
            }

            // ---- 模糊查询（Fuzzy: 前缀）----
            if (strValue.startsWith("Fuzzy:")) {
                String actualValue = strValue.substring(6);
                validateFieldName(fieldName);
                String pName = "wp" + (paramSeq++);
                whereClause.append(fieldName).append(" LIKE :").append(pName);
                paramMap.put(pName, "%" + actualValue + "%");
            }
            // ---- IN 查询（IN: 前缀）----
            else if (strValue.startsWith("IN:")) {
                String actualValue = strValue.substring(3);
                String[] values = actualValue.split(",");
                validateFieldName(fieldName);
                StringBuilder inPlaceholders = new StringBuilder();
                for (int i = 0; i < values.length; i++) {
                    if (i > 0) {
                        inPlaceholders.append(",");
                    }
                    String pName = "wp" + (paramSeq++);
                    inPlaceholders.append(":").append(pName);
                    paramMap.put(pName, values[i].trim());
                }
                whereClause.append(fieldName).append(" IN (").append(inPlaceholders).append(")");
            }
            // ---- 范围查询起始（_start 后缀）----
            else if (fieldName.endsWith("_start")) {
                String baseFieldName = fieldName.substring(0, fieldName.length() - 6);
                validateFieldName(baseFieldName);
                Object endValue = workingParams.get(baseFieldName + "_end");

                if (endValue != null && !"".equals(String.valueOf(endValue))) {
                    // 同时有起始和结束值，构建范围查询
                    String startP = "wp" + (paramSeq++);
                    String endP = "wp" + (paramSeq++);
                    paramMap.put(startP, strValue);
                    paramMap.put(endP, String.valueOf(endValue));
                    whereClause.append(baseFieldName).append(" >= :").append(startP)
                               .append(" AND ").append(baseFieldName).append(" <= :").append(endP);
                    // 标记 _end 已被消费（等价于原方法的 params.remove(_end)）
                    consumedKeys.add(baseFieldName + "_end");
                } else {
                    // 只有起始值，使用 >=
                    String startP = "wp" + (paramSeq++);
                    paramMap.put(startP, strValue);
                    whereClause.append(baseFieldName).append(" >= :").append(startP);
                }
            }
            // ---- 范围查询结束（_end 后缀）----
            else if (fieldName.endsWith("_end")) {
                String baseFieldName = fieldName.substring(0, fieldName.length() - 4);
                validateFieldName(baseFieldName);
                Object startValue = workingParams.get(baseFieldName + "_start");

                // 若有 _start，已被 _start 分支处理（通过 consumedKeys 跳过），这里只处理独立 _end
                if (startValue == null || "".equals(String.valueOf(startValue))) {
                    String pName = "wp" + (paramSeq++);
                    paramMap.put(pName, strValue);
                    whereClause.append(baseFieldName).append(" <= :").append(pName);
                }
                // 若有 _start，跳过（已被 _start 分支消费）
            }
            // ---- 精确查询 ----
            else {
                validateFieldName(fieldName);
                String pName = "wp" + (paramSeq++);
                whereClause.append(fieldName).append(" = :").append(pName);
                paramMap.put(pName, strValue);
            }

            index++;
        }

        // ---- 处理 ${params} 占位符 / WHERE / ORDER BY 插入（与 buildDynamicSql 一致）----
        // 注意：原方法此处无 GROUP BY 分支，仅 WHERE / ORDER BY / 末尾追加 三种情况。
        if (sql.contains("${params}")) {
            if (whereClause.length() > 0) {
                sql = sql.replace("${params}", "AND " + whereClause);
            } else {
                sql = sql.replace("${params}", "");
            }
        } else {
            // 无 ${params} 占位符，尝试在 WHERE 或 ORDER BY 处插入
            if (whereClause.length() > 0) {
                int whereIndex = sql.toUpperCase().indexOf(" WHERE ");
                int orderIndex = sql.toUpperCase().indexOf(" ORDER BY ");
                int insertIndex = -1;

                if (whereIndex != -1) {
                    // 已有 WHERE：插入点为 WHERE 子句结尾（若有 ORDER BY 且在 WHERE 之后，则为 ORDER BY 位置）
                    int whereEndIndex = sql.length();
                    if (orderIndex != -1 && orderIndex > whereIndex) {
                        whereEndIndex = orderIndex;
                    }
                    insertIndex = whereEndIndex;
                } else if (orderIndex != -1) {
                    // 无 WHERE 但有 ORDER BY，在 ORDER BY 之前插入
                    insertIndex = orderIndex;
                } else {
                    // 既无 WHERE 也无 ORDER BY，追加到末尾
                    insertIndex = sql.length();
                }

                if (insertIndex != -1) {
                    if (whereIndex != -1) {
                        // 已有 WHERE，添加 AND
                        sql = sql.substring(0, insertIndex) + " AND " + whereClause.toString() + sql.substring(insertIndex);
                    } else {
                        // 无 WHERE，添加 WHERE
                        sql = sql.substring(0, insertIndex) + " WHERE " + whereClause.toString() + sql.substring(insertIndex);
                    }
                }
            }
        }

        return new SqlWithParams(sql, paramMap);
    }

    /**
     * 构建菜单树
     * @param menus 菜单列表
     * @param parentId 父菜单ID
     * @param locale 语言代码
     * @return 菜单树
     */
    private List<MenuResponse> buildMenuTree(List<SysMenu> menus, Long parentId, String locale) {
        return buildMenuTree(menus, parentId, locale, true);
    }

    /**
     * 构建菜单树
     * @param menus 菜单列表
     * @param parentId 父菜单ID
     * @param locale 语言代码
     * @param useI18n 是否使用多语言
     * @return 菜单树
     */
    private List<MenuResponse> buildMenuTree(List<SysMenu> menus, Long parentId, String locale, boolean useI18n) {
        return menus.stream()
                .filter(menu -> {
                    Long menuParentId = menu.getParentId();
                    // 处理 parentId 为 0 的情况（根菜单）
                    if (parentId == 0L) {
                        return menuParentId == null || menuParentId == 0L;
                    }
                    // 处理子菜单的情况
                    return parentId.equals(menuParentId);
                })
                .map(menu -> {
                    MenuResponse response = buildMenuResponse(menu, locale, useI18n);
                    List<MenuResponse> children = buildMenuTree(menus, menu.getId(), locale, useI18n);
                    if (!children.isEmpty()) {
                        response.setChildren(children);
                    }
                    return response;
                })
                .sorted((a, b) -> {
                    if (a.getSortNumber() == null) return 1;
                    if (b.getSortNumber() == null) return -1;
                    return a.getSortNumber().compareTo(b.getSortNumber());
                })
                .collect(Collectors.toList());
    }

    /**
     * 构建菜单树（不使用多语言，用于菜单管理）
     * @param menus 菜单列表
     * @param parentId 父菜单ID
     * @return 菜单树
     */
    private List<MenuResponse> buildMenuTreeWithoutI18n(List<SysMenu> menus, Long parentId) {
        return menus.stream()
                .filter(menu -> {
                    Long menuParentId = menu.getParentId();
                    // 处理 parentId 为 0 的情况（根菜单）
                    if (parentId == 0L) {
                        return menuParentId == null || menuParentId == 0L;
                    }
                    // 处理子菜单的情况
                    return parentId.equals(menuParentId);
                })
                .map(menu -> {
                    MenuResponse response = buildMenuResponseWithoutI18n(menu);
                    List<MenuResponse> children = buildMenuTreeWithoutI18n(menus, menu.getId());
                    if (!children.isEmpty()) {
                        response.setChildren(children);
                    }
                    return response;
                })
                .sorted((a, b) -> {
                    if (a.getSortNumber() == null) return 1;
                    if (b.getSortNumber() == null) return -1;
                    return a.getSortNumber().compareTo(b.getSortNumber());
                })
                .collect(Collectors.toList());
    }

    /**
     * 构建菜单权限树（带选中状态，用于角色权限配置）
     * @param menus 所有菜单列表
     * @param parentId 父菜单ID
     * @param selectedMenuIds 已选中的菜单ID集合
     * @param locale 语言代码
     * @return 菜单权限树
     */
    private List<MenuTreeResponse> buildMenuPermissionTree(List<SysMenu> menus, Long parentId, List<Long> selectedMenuIds, String locale) {
        // 转换为Set提高查找效率
        java.util.Set<Long> selectedIdSet = selectedMenuIds != null
                ? new java.util.HashSet<>(selectedMenuIds)
                : new java.util.HashSet<>();

        return menus.stream()
                .filter(menu -> {
                    Long menuParentId = menu.getParentId();
                    // 处理 parentId 为 0 的情况（根菜单）
                    if (parentId == 0L) {
                        return menuParentId == null || menuParentId == 0L;
                    }
                    // 处理子菜单的情况
                    return parentId.equals(menuParentId);
                })
                .map(menu -> {
                    // 从 i18nJson 中提取本地化的菜单名称
                    String localizedName = menu.getPageName();
                    if (StringUtils.hasText(menu.getI18nJson())) {
                        try {
                            com.fasterxml.jackson.databind.JsonNode i18nRoot = objectMapper.readTree(menu.getI18nJson());
                            if (i18nRoot.has("menuName")) {
                                com.fasterxml.jackson.databind.JsonNode menuNameNode = i18nRoot.get("menuName");
                                if (menuNameNode.has(locale)) {
                                    localizedName = menuNameNode.get(locale).asText();
                                } else if (menuNameNode.has("zh-CN")) {
                                    localizedName = menuNameNode.get("zh-CN").asText();
                                }
                            }
                        } catch (Exception e) {
                            log.warn("Failed to parse i18nJson for menu: {}", menu.getId(), e);
                        }
                    }

                    // 获取菜单类型 (根据 pageType 和 typeCode 推断)
                    Integer type = 2; // 默认为菜单
                    if (menu.getPageType() != null) {
                        if ("directory".equals(menu.getPageType())) {
                            type = 1; // 目录
                        } else if (menu.getTypeCode() != null && menu.getTypeCode().contains("Button")) {
                            type = 3; // 按钮
                        }
                    } else if (menu.getTypeCode() != null) {
                        // 兼容旧数据：从 typeCode 推断
                        if (menu.getTypeCode().contains("Menu") && !menu.getTypeCode().contains("Button")) {
                            type = 1; // 目录
                        } else if (menu.getTypeCode().contains("Button")) {
                            type = 3; // 按钮
                        }
                    }

                    MenuTreeResponse response = MenuTreeResponse.builder()
                            .id(menu.getId())
                            .name(localizedName)
                            .type(type)
                            .typeCode(menu.getTypeCode())
                            .url(menu.getUrl())
                            .icon(menu.getIcon())
                            .parentId(menu.getParentId())
                            .sortNumber(menu.getSortNumber())
                            .selected(selectedIdSet.contains(menu.getId()))
                            .build();

                    // 递归构建子菜单
                    List<MenuTreeResponse> children = buildMenuPermissionTree(menus, menu.getId(), selectedMenuIds, locale);

                    // 从 sys_button 表中读取该菜单的按钮权限
                    LambdaQueryWrapper<SysButton> buttonWrapper = new LambdaQueryWrapper<>();
                    buttonWrapper.eq(SysButton::getMenuId, menu.getId())
                            .eq(SysButton::getStatus, 1)
                            .orderByAsc(SysButton::getSortNumber);
                    List<SysButton> buttons = buttonMapper.selectList(buttonWrapper);

                    // 添加主表按钮
                    buttons.stream()
                            .filter(btn -> "main".equals(btn.getButtonType()))
                            .forEach(btn -> {
                                MenuTreeResponse buttonResponse = MenuTreeResponse.builder()
                                        .id(btn.getId())
                                        .name(getButtonLocalizedNameFromDb(btn, menu.getI18nJson(), locale))
                                        .type(3) // 按钮类型
                                        .typeCode(btn.getButtonCode())
                                        .icon(btn.getIcon())
                                        .parentId(menu.getId())
                                        .sortNumber(btn.getSortNumber())
                                        .selected(selectedIdSet.contains(btn.getId()))
                                        .build();
                                children.add(buttonResponse);
                            });

                    // 添加从表按钮（直接作为菜单的子节点）
                    buttons.stream()
                            .filter(btn -> "detail".equals(btn.getButtonType()))
                            .forEach(btn -> {
                                MenuTreeResponse buttonResponse = MenuTreeResponse.builder()
                                        .id(btn.getId())
                                        .name(getButtonLocalizedNameFromDb(btn, menu.getI18nJson(), locale))
                                        .type(3) // 按钮类型
                                        .typeCode(btn.getButtonCode())
                                        .icon(btn.getIcon())
                                        .parentId(menu.getId())
                                        .sortNumber(btn.getSortNumber())
                                        .selected(selectedIdSet.contains(btn.getId()))
                                        .build();
                                children.add(buttonResponse);
                            });

                    if (!children.isEmpty()) {
                        response.setChildren(children);
                    }
                    return response;
                })
                .sorted((a, b) -> {
                    if (a.getSortNumber() == null) return 1;
                    if (b.getSortNumber() == null) return -1;
                    return a.getSortNumber().compareTo(b.getSortNumber());
                })
                .collect(Collectors.toList());
    }

    /**
     * 从数据库中的按钮记录获取本地化名称
     * @param button 按钮实体
     * @param i18nJson 菜单的i18n配置
     * @param locale 语言代码
     * @return 本地化名称
     */
    private String getButtonLocalizedNameFromDb(SysButton button, String i18nJson, String locale) {
        // 优先从 i18nJson 中获取按钮名称
        if (StringUtils.hasText(i18nJson)) {
            try {
                com.fasterxml.jackson.databind.JsonNode i18nRoot = objectMapper.readTree(i18nJson);
                if (i18nRoot.has("buttons")) {
                    com.fasterxml.jackson.databind.JsonNode buttonsNode = i18nRoot.get("buttons");
                    if (buttonsNode.has(button.getButtonCode())) {
                        com.fasterxml.jackson.databind.JsonNode buttonI18n = buttonsNode.get(button.getButtonCode());
                        if (buttonI18n.has("label")) {
                            com.fasterxml.jackson.databind.JsonNode labelNode = buttonI18n.get("label");
                            if (labelNode.has(locale)) {
                                return labelNode.get(locale).asText();
                            } else if (labelNode.has("zh-CN")) {
                                return labelNode.get("zh-CN").asText();
                            }
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to parse button i18n: {}", button.getButtonCode(), e);
            }
        }

        // 尝试使用 buttonName（如果已设置）
        if (StringUtils.hasText(button.getButtonName())) {
            return button.getButtonName();
        }

        // Fallback：根据 buttonCode 映射友好名称
        return getButtonFriendlyName(button.getButtonCode());
    }

    /**
     * 根据按钮编码获取友好名称
     * @param buttonCode 按钮编码
     * @return 友好名称
     */
    private String getButtonFriendlyName(String buttonCode) {
        if (buttonCode == null) {
            return "未知按钮";
        }

        // 按钮编码到友好名称的映射
        if (buttonCode.contains("AddButton")) return "新增";
        if (buttonCode.contains("EditButton")) return "编辑";
        if (buttonCode.contains("DeleteButton") || buttonCode.contains("SoftDeleteButton")) return "删除";
        if (buttonCode.contains("ExportButton")) return "导出";
        if (buttonCode.contains("ImportButton")) return "导入";
        if (buttonCode.contains("ViewButton")) return "查看";
        if (buttonCode.contains("BatchEditButton")) return "批量操作";
        if (buttonCode.contains("OperationButton")) return "自定义操作";
        if (buttonCode.contains("CustomDialog")) return "配置";
        if (buttonCode.contains("AssignMenus")) return "配置权限";
        if (buttonCode.contains("AssignRoles")) return "分配角色";

        // 从表按钮编码格式：btn_0_add, btn_1_edit, btn_0_xxx_dialog 等
        if (buttonCode.startsWith("btn_")) {
            String[] parts = buttonCode.split("_");
            if (parts.length >= 3) {
                String action = parts[2];
                return switch (action) {
                    case "add" -> "新增";
                    case "edit" -> "编辑";
                    case "delete" -> "删除";
                    case "soft_delete" -> "软删除";
                    case "export" -> "导出";
                    case "import" -> "导入";
                    case "view" -> "查看";
                    case "batch_edit" -> "批量操作";
                    case "custom" -> "自定义操作";
                    default -> {
                        // 检查是否是 dialog 结尾的按钮（如 btn_0_sys_role_dialog）
                        if (parts.length >= 4 && "dialog".equals(parts[parts.length - 1])) {
                            yield "配置";
                        }
                        yield action;
                    }
                };
            }
        }

        // Fallback：返回原编码
        return buttonCode;
    }

    /**
     * 构建菜单响应
     * @param menu 菜单实体
     * @param locale 语言代码
     * @return 菜单响应
     */
    private MenuResponse buildMenuResponse(SysMenu menu, String locale) {
        return buildMenuResponse(menu, locale, true);
    }

    /**
     * 构建菜单响应
     * @param menu 菜单实体
     * @param locale 语言代码
     * @param useI18n 是否使用多语言
     * @return 菜单响应
     */
    private MenuResponse buildMenuResponse(SysMenu menu, String locale, boolean useI18n) {
        String localizedName = menu.getPageName(); // 默认使用 pageName

        // 只有在需要使用多语言时才进行转换
        if (useI18n && StringUtils.hasText(menu.getI18nJson())) {
            try {
                com.fasterxml.jackson.databind.JsonNode i18nRoot = objectMapper.readTree(menu.getI18nJson());
                if (i18nRoot.has("menuName")) {
                    com.fasterxml.jackson.databind.JsonNode menuNameNode = i18nRoot.get("menuName");
                    if (menuNameNode.has(locale)) {
                        localizedName = menuNameNode.get(locale).asText();
                    } else if (menuNameNode.has("zh-CN")) {
                        // 如果指定的语言不存在，使用中文作为fallback
                        localizedName = menuNameNode.get("zh-CN").asText();
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to parse i18nJson for menu: {}", menu.getId(), e);
            }
        }

        return MenuResponse.builder()
                .id(menu.getId())
                .pageName(localizedName) // 使用本地化后的名称
                .icon(menu.getIcon())
                .typeCode(menu.getTypeCode())
                .menuPositionCode(menu.getMenuPositionCode())
                .sortNumber(menu.getSortNumber())
                .parentId(menu.getParentId())
                .url(menu.getUrl())
                .linkType(menu.getLinkType())
                .sqlText(menu.getSqlText())
                .configJson(menu.getConfigJson())
                .tableName(menu.getTableName())
                .pageType(menu.getPageType())
                .status(menu.getStatus())
                .createBy(menu.getCreateBy())
                .remark(menu.getRemark())
                .i18nJson(menu.getI18nJson())
                .build();
    }

    /**
     * 构建菜单响应（不使用多语言，用于菜单管理）
     * @param menu 菜单实体
     * @return 菜单响应
     */
    private MenuResponse buildMenuResponseWithoutI18n(SysMenu menu) {
        return MenuResponse.builder()
                .id(menu.getId())
                .pageName(menu.getPageName()) // 直接使用 pageName，不进行多语言转换
                .icon(menu.getIcon())
                .typeCode(menu.getTypeCode())
                .menuPositionCode(menu.getMenuPositionCode())
                .sortNumber(menu.getSortNumber())
                .parentId(menu.getParentId())
                .url(menu.getUrl())
                .linkType(menu.getLinkType())
                .sqlText(menu.getSqlText())
                .configJson(menu.getConfigJson())
                .tableName(menu.getTableName())
                .pageType(menu.getPageType())
                .status(menu.getStatus())
                .createBy(menu.getCreateBy())
                .remark(menu.getRemark())
                .i18nJson(menu.getI18nJson())
                .build();
    }

    /**
     * 构建菜单响应（默认使用中文）
     * @param menu 菜单实体
     * @return 菜单响应
     */
    private MenuResponse buildMenuResponse(SysMenu menu) {
        return buildMenuResponse(menu, "zh-CN");
    }

    /**
     * 检查是否是子菜单
     */
    private boolean isChildMenu(Long parentId, Long childId) {
        List<SysMenu> menus = menuMapper.selectAllMenus();
        return isChildMenuRecursive(menus, parentId, childId);
    }

    private boolean isChildMenuRecursive(List<SysMenu> menus, Long parentId, Long targetId) {
        for (SysMenu menu : menus) {
            if (menu.getParentId() != null && menu.getParentId().equals(parentId)) {
                if (menu.getId().equals(targetId)) {
                    return true;
                }
                if (isChildMenuRecursive(menus, menu.getId(), targetId)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 保存多语言配置
     *
     * @param menuId 菜单ID
     * @param i18nConfig 多语言配置
     */
    @Transactional
    @CacheEvict(value = "i18nConfig", key = "#menuId")
    public void saveI18nConfig(Long menuId, java.util.Map<String, Object> i18nConfig) {
        SysMenu menu = menuMapper.selectById(menuId);
        if (menu == null) {
            throw new BusinessException("菜单不存在: " + menuId);
        }

        try {
            String i18nJson = objectMapper.writeValueAsString(i18nConfig);
            menu.setI18nJson(i18nJson);
            menuMapper.updateById(menu);
            log.info("保存菜单多语言配置成功: menuId={}", menuId);
        } catch (Exception e) {
            throw new BusinessException("保存多语言配置失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取菜单的多语言配置（缓存 2 小时）
     *
     * @param menuId 菜单ID
     * @return 多语言配置
     */
    @Cacheable(value = "i18nConfig", key = "#menuId")
    public java.util.Map<String, Object> getI18nConfig(Long menuId) {
        log.info("从数据库加载菜单多语言配置: menuId={}", menuId);
        SysMenu menu = menuMapper.selectById(menuId);
        if (menu == null) {
            throw new BusinessException("菜单不存在: " + menuId);
        }

        if (!StringUtils.hasText(menu.getI18nJson())) {
            return new java.util.HashMap<>();
        }

        try {
            return objectMapper.readValue(menu.getI18nJson(), new com.fasterxml.jackson.core.type.TypeReference<java.util.Map<String, Object>>() {});
        } catch (Exception e) {
            throw new BusinessException("解析多语言配置失败: " + e.getMessage(), e);
        }
    }

    /**
     * 同步菜单按钮到按钮权限表
     * @param menuId 菜单ID
     */
    @Transactional
    public void syncMenuButtons(Long menuId) {
        SysMenu menu = menuMapper.selectById(menuId);
        if (menu == null) {
            throw new BusinessException("菜单不存在: " + menuId);
        }

        // 物理删除该菜单下的所有按钮
        // JdbcTemplate 执行原生 SQL，不会被 MyBatis Plus 的逻辑删除拦截器处理
        jdbcTemplate.update("DELETE FROM sys_button WHERE menu_id = ?", menuId);

        // 如果菜单没有配置，直接返回
        if (!StringUtils.hasText(menu.getConfigJson())) {
            return;
        }

        try {
            MenuConfigDO config = objectMapper.readValue(menu.getConfigJson(), MenuConfigDO.class);

            // 同步主表按钮
            if (config.getButtonList() != null && !config.getButtonList().isEmpty()) {
                for (ButtonConfigDO buttonConfig : config.getButtonList()) {
                    SysButton button = new SysButton();
                    button.setId(IdWorker.getId());
                    button.setMenuId(menuId);
                    button.setButtonCode(buttonConfig.getButtonCode() != null ? buttonConfig.getButtonCode() : buttonConfig.getTypeCode());
                    button.setButtonName(buttonConfig.getButtonName());
                    button.setButtonType("main");
                    button.setIcon(buttonConfig.getIcon());
                    button.setSortNumber(buttonConfig.getSortNumber() != null ? buttonConfig.getSortNumber() : 999);
                    button.setStatus(1);
                    buttonMapper.insert(button);
                }
            }

            // 同步从表按钮
            if (config.getDetailTables() != null && !config.getDetailTables().isEmpty()) {
                for (int tableIndex = 0; tableIndex < config.getDetailTables().size(); tableIndex++) {
                    DetailTableConfigDO detailTable = config.getDetailTables().get(tableIndex);
                    if (detailTable.getButtonList() != null && !detailTable.getButtonList().isEmpty()) {
                        for (ButtonConfigDO buttonConfig : detailTable.getButtonList()) {
                            SysButton button = new SysButton();
                            button.setId(IdWorker.getId());
                            button.setMenuId(menuId);
                            button.setButtonType("detail");
                            button.setButtonCode(buttonConfig.getButtonCode() != null ? buttonConfig.getButtonCode() : buttonConfig.getTypeCode());
                            button.setButtonName(buttonConfig.getButtonName());
                            button.setIcon(buttonConfig.getIcon());
                            button.setSortNumber(buttonConfig.getSortNumber() != null ? buttonConfig.getSortNumber() : 999);
                            button.setStatus(1);
                            buttonMapper.insert(button);
                        }
                    }
                }
            }

            log.info("同步菜单按钮成功: menuId={}, 主表按钮={}, 从表按钮={}",
                menuId,
                config.getButtonList() != null ? config.getButtonList().size() : 0,
                config.getDetailTables() != null ? config.getDetailTables().stream().mapToInt(dt -> dt.getButtonList() != null ? dt.getButtonList().size() : 0).sum() : 0
            );
        } catch (JsonProcessingException e) {
            throw new BusinessException("解析菜单配置失败: " + e.getMessage(), e);
        }
    }

    // ==================== 导入导出相关方法 ====================

    /**
     * 导出菜单配置
     * @param menuId 菜单ID
     * @return 导出数据
     */
    public com.example.wms.modules.system.dto.MenuExportData exportMenuConfig(Long menuId) {
        SysMenu menu = menuMapper.selectById(menuId);
        if (menu == null) {
            throw new BusinessException("菜单不存在");
        }

        com.example.wms.modules.system.dto.MenuExportData exportData =
            new com.example.wms.modules.system.dto.MenuExportData();
        exportData.setExportTime(java.time.LocalDateTime.now().toString());
        exportData.setExportedBy(getCurrentUsername());

        com.example.wms.modules.system.dto.MenuExportData.MenuConfigExport menuConfig =
            new com.example.wms.modules.system.dto.MenuExportData.MenuConfigExport();
        menuConfig.setPageName(menu.getPageName());
        menuConfig.setIcon(menu.getIcon());
        menuConfig.setTypeCode(menu.getTypeCode());
        menuConfig.setMenuPositionCode(menu.getMenuPositionCode());
        menuConfig.setSortNumber(menu.getSortNumber());
        menuConfig.setUrl(menu.getUrl());
        menuConfig.setLinkType(menu.getLinkType());
        menuConfig.setSqlText(menu.getSqlText());
        menuConfig.setTableName(menu.getTableName());
        menuConfig.setPageType(menu.getPageType());
        menuConfig.setConfigJson(menu.getConfigJson());
        menuConfig.setI18nJson(menu.getI18nJson());

        exportData.setMenu(menuConfig);

        log.info("菜单配置导出成功: menuId={}, pageName={}", menuId, menu.getPageName());

        return exportData;
    }

    /**
     * 导出页面数据（支持主从表）
     * @param request 导出请求
     * @return 导出数据
     */
    public com.example.wms.modules.system.dto.DataExportResponse exportPageData(
            com.example.wms.modules.system.dto.DataExportRequest request) {
        SysMenu menu = menuMapper.selectById(request.getMenuId());
        if (menu == null) {
            throw new BusinessException("菜单不存在");
        }

        com.example.wms.modules.system.dto.DataExportResponse response =
            new com.example.wms.modules.system.dto.DataExportResponse();
        response.setExportTime(java.time.LocalDateTime.now().toString());

        try {
            // 解析菜单配置
            MenuConfigDO config = null;
            if (StringUtils.hasText(menu.getConfigJson())) {
                config = objectMapper.readValue(menu.getConfigJson(), MenuConfigDO.class);
            }

            // 获取主键字段名
            String primaryKeyField = "id";
            if (config != null && config.getColumnList() != null) {
                for (ColumnConfigDO column : config.getColumnList()) {
                    if (column.getIsPrimaryKey() != null && column.getIsPrimaryKey()) {
                        primaryKeyField = column.getField();
                        break;
                    }
                }
            }

            // 构建主表查询SQL
            String masterSql = request.getExportSql();
            if (!StringUtils.hasText(masterSql)) {
                masterSql = menu.getSqlText();
            }

            // 根据导出模式处理SQL
            String finalMasterSql = masterSql;
            if ("selected".equals(request.getExportMode()) && request.getSelectedIds() != null && !request.getSelectedIds().isEmpty()) {
                // 选中行模式 - 添加主键过滤条件
                String idsStr = request.getSelectedIds().stream()
                    .map(String::valueOf)
                    .collect(java.util.stream.Collectors.joining(","));
                String upperSql = masterSql.toUpperCase();
                String whereClause = upperSql.contains(" WHERE ")
                    ? " AND " + primaryKeyField + " IN (" + idsStr + ")"
                    : " WHERE " + primaryKeyField + " IN (" + idsStr + ")";
                finalMasterSql = masterSql + whereClause;
            }

            // 处理动态参数
            if (request.getParams() != null && !request.getParams().isEmpty()) {
                finalMasterSql = buildDynamicSql(finalMasterSql, request.getParams());
            }

            // 添加排序
            if (StringUtils.hasText(request.getSortField())) {
                // 验证排序字段是否在配置中
                boolean isValidSortField = false;
                if (config != null && config.getColumnList() != null) {
                    for (ColumnConfigDO column : config.getColumnList()) {
                        if (request.getSortField().equals(column.getField())) {
                            isValidSortField = true;
                            break;
                        }
                    }
                }
                if (isValidSortField) {
                    String sortOrder = StringUtils.hasText(request.getSortOrder()) ? request.getSortOrder() : "ASC";
                    finalMasterSql += " ORDER BY " + request.getSortField() + " " + sortOrder;
                }
            } else {
                // 默认按主键降序排序
                finalMasterSql += " ORDER BY " + primaryKeyField + " DESC";
            }

            // 查询主表数据
            List<Map<String, Object>> masterData = jdbcTemplate.queryForList(finalMasterSql);
            response.setMasterData(masterData);
            response.setMasterTableName(menu.getPageName());

            // 设置主表列配置
            if (config != null && config.getColumnList() != null) {
                // 解析i18n配置以获取列标签
                com.fasterxml.jackson.databind.JsonNode i18nRoot = null;
                if (StringUtils.hasText(menu.getI18nJson())) {
                    try {
                        i18nRoot = objectMapper.readTree(menu.getI18nJson());
                    } catch (Exception e) {
                        log.warn("Failed to parse i18nJson for menu: {}", menu.getId(), e);
                    }
                }

                List<Map<String, Object>> masterColumns = new java.util.ArrayList<>();
                for (ColumnConfigDO column : config.getColumnList()) {
                    Map<String, Object> colMap = new java.util.HashMap<>();
                    colMap.put("field", column.getField());

                    // 尝试从i18n配置中获取列标签
                    String columnLabel = column.getField(); // 默认使用字段名
                    if (i18nRoot != null && i18nRoot.has("columns")) {
                        com.fasterxml.jackson.databind.JsonNode columnsNode = i18nRoot.get("columns");
                        if (columnsNode != null && columnsNode.has(column.getField())) {
                            com.fasterxml.jackson.databind.JsonNode columnNode = columnsNode.get(column.getField());
                            if (columnNode != null && columnNode.has("label")) {
                                com.fasterxml.jackson.databind.JsonNode labelNode = columnNode.get("label");
                                // 优先使用中文标签，其次英文
                                if (labelNode.has("zh-CN")) {
                                    columnLabel = labelNode.get("zh-CN").asText();
                                } else if (labelNode.has("en-US")) {
                                    columnLabel = labelNode.get("en-US").asText();
                                }
                            }
                        }
                    }
                    colMap.put("label", columnLabel);
                    colMap.put("controlTypeCode", column.getControlTypeCode());
                    colMap.put("width", column.getWidth());
                    masterColumns.add(colMap);
                }
                response.setMasterColumns(masterColumns);
            }

            // 处理从表数据
            if (request.getIncludeDetailTables() != null && request.getIncludeDetailTables()
                && config != null && config.getDetailTables() != null && !config.getDetailTables().isEmpty()) {

                List<com.example.wms.modules.system.dto.DataExportResponse.DetailTableData> detailTablesData =
                    new java.util.ArrayList<>();

                for (DetailTableConfigDO detailTable : config.getDetailTables()) {
                    com.example.wms.modules.system.dto.DataExportResponse.DetailTableData detailData =
                        new com.example.wms.modules.system.dto.DataExportResponse.DetailTableData();
                    detailData.setTableName(detailTable.getTableName());
                    detailData.setDisplayName(detailTable.getTableLabel() != null ? detailTable.getTableLabel() : detailTable.getTableName());

                    // 按主表记录分组查询从表数据
                    Map<String, List<Map<String, Object>>> groupedData = new java.util.LinkedHashMap<>();
                    String foreignKey = detailTable.getForeignKey();

                    for (Map<String, Object> masterRow : masterData) {
                        Object masterKeyValue = masterRow.get(primaryKeyField);
                        if (masterKeyValue == null) continue;

                        String key = String.valueOf(masterKeyValue);

                        // 构建从表查询SQL
                        String detailSql = detailTable.getSqlText();
                        String upperSql = detailSql.toUpperCase();
                        String whereClause = upperSql.contains(" WHERE ")
                            ? " AND " + foreignKey + " = " + masterKeyValue
                            : " WHERE " + foreignKey + " = " + masterKeyValue;
                        detailSql = detailSql + whereClause;

                        // 查询从表数据
                        List<Map<String, Object>> detailRows = jdbcTemplate.queryForList(detailSql);
                        if (!detailRows.isEmpty()) {
                            groupedData.put(key, detailRows);
                        }
                    }

                    detailData.setData(groupedData);

                    // 设置从表列配置（带i18n支持）
                    if (detailTable.getColumnList() != null) {
                        // 获取当前从表的i18n配置
                        com.fasterxml.jackson.databind.JsonNode detailTableI18n = null;
                        int detailTableIndex = config.getDetailTables().indexOf(detailTable);
                        if (StringUtils.hasText(menu.getI18nJson())) {
                            try {
                                com.fasterxml.jackson.databind.JsonNode i18nRoot = objectMapper.readTree(menu.getI18nJson());
                                if (i18nRoot != null && i18nRoot.has("detailTables")) {
                                    com.fasterxml.jackson.databind.JsonNode detailTablesNode = i18nRoot.get("detailTables");
                                    // detailTables 是一个对象，键是字符串形式的索引（"0", "1", ...）
                                    if (detailTablesNode != null && detailTablesNode.isObject()) {
                                        String indexKey = String.valueOf(detailTableIndex);
                                        if (detailTablesNode.has(indexKey)) {
                                            detailTableI18n = detailTablesNode.get(indexKey);
                                            log.debug("找到从表i18n配置: index={}, tableName={}", detailTableIndex, detailTable.getTableName());
                                        } else {
                                            java.util.List<String> keys = new java.util.ArrayList<>();
                                            detailTablesNode.fieldNames().forEachRemaining(keys::add);
                                            log.debug("从表i18n配置不存在: index={}, availableKeys={}", detailTableIndex, keys);
                                        }
                                    }
                                }
                            } catch (Exception e) {
                                log.warn("Failed to parse i18nJson for detail table: {}", detailTableIndex, e);
                            }
                        }

                        List<Map<String, Object>> detailColumns = new java.util.ArrayList<>();
                        for (ColumnConfigDO column : detailTable.getColumnList()) {
                            Map<String, Object> colMap = new java.util.HashMap<>();
                            colMap.put("field", column.getField());

                            // 尝试从i18n配置中获取列标签
                            String columnLabel = column.getField(); // 默认使用字段名
                            if (detailTableI18n != null && detailTableI18n.has("columns")) {
                                com.fasterxml.jackson.databind.JsonNode columnsNode = detailTableI18n.get("columns");
                                if (columnsNode != null && columnsNode.has(column.getField())) {
                                    com.fasterxml.jackson.databind.JsonNode columnNode = columnsNode.get(column.getField());
                                    if (columnNode != null && columnNode.has("label")) {
                                        com.fasterxml.jackson.databind.JsonNode labelNode = columnNode.get("label");
                                        // 优先使用中文标签，其次英文
                                        if (labelNode.has("zh-CN")) {
                                            columnLabel = labelNode.get("zh-CN").asText();
                                        } else if (labelNode.has("en-US")) {
                                            columnLabel = labelNode.get("en-US").asText();
                                        }
                                    }
                                }
                            }
                            colMap.put("label", columnLabel);
                            colMap.put("controlTypeCode", column.getControlTypeCode());
                            colMap.put("width", column.getWidth());
                            detailColumns.add(colMap);
                        }
                        detailData.setColumns(detailColumns);
                    }

                    detailTablesData.add(detailData);
                }

                response.setDetailTables(detailTablesData);
            }

            log.info("页面数据导出成功: menuId={}, pageName={}, masterCount={}, detailCount={}",
                request.getMenuId(), menu.getPageName(), masterData.size(),
                response.getDetailTables() != null ? response.getDetailTables().size() : 0);

        } catch (Exception e) {
            log.error("页面数据导出失败: menuId={}, error={}", request.getMenuId(), e.getMessage(), e);
            throw new BusinessException("页面数据导出失败: " + e.getMessage());
        }

        return response;
    }

    /**
     * 导入菜单配置
     * @param request 导入请求
     * @return 导入响应
     */
    @Transactional
    @CacheEvict(value = {"menuConfig", "i18nConfig"}, allEntries = true)
    public com.example.wms.modules.system.dto.MenuImportResponse importMenuConfig(
            com.example.wms.modules.system.dto.MenuImportRequest request) {
        com.example.wms.modules.system.dto.MenuExportData exportData = request.getConfig();
        com.example.wms.modules.system.dto.MenuExportData.MenuConfigExport menuConfig = exportData.getMenu();

        // 验证配置
        validateImportConfig(menuConfig);

        if ("create".equals(request.getMode())) {
            return createMenuFromImport(request, menuConfig);
        } else if ("overwrite".equals(request.getMode())) {
            return overwriteMenuFromImport(request, menuConfig);
        }

        throw new BusinessException("不支持的导入模式: " + request.getMode());
    }

    /**
     * 从导入配置创建新菜单
     */
    private com.example.wms.modules.system.dto.MenuImportResponse createMenuFromImport(
            com.example.wms.modules.system.dto.MenuImportRequest request,
            com.example.wms.modules.system.dto.MenuExportData.MenuConfigExport menuConfig) {
        // 验证父菜单
        if (request.getParentId() != null && request.getParentId() > 0) {
            SysMenu parentMenu = menuMapper.selectById(request.getParentId());
            if (parentMenu == null) {
                throw new BusinessException("父菜单不存在");
            }
        }

        // 创建新菜单
        SysMenu newMenu = new SysMenu();
        newMenu.setPageName(menuConfig.getPageName());
        newMenu.setIcon(menuConfig.getIcon());
        newMenu.setTypeCode(menuConfig.getTypeCode());
        newMenu.setMenuPositionCode(menuConfig.getMenuPositionCode());
        newMenu.setSortNumber(menuConfig.getSortNumber());
        newMenu.setUrl(menuConfig.getUrl());
        newMenu.setLinkType(menuConfig.getLinkType());
        newMenu.setSqlText(menuConfig.getSqlText());
        newMenu.setTableName(menuConfig.getTableName());
        newMenu.setPageType(menuConfig.getPageType());
        newMenu.setConfigJson(menuConfig.getConfigJson());
        newMenu.setI18nJson(menuConfig.getI18nJson());

        newMenu.setId(IdWorker.getId());
        newMenu.setParentId(request.getParentId() != null && request.getParentId() > 0
            ? request.getParentId() : 0L);
        newMenu.setCreateBy(getCurrentUsername());
        newMenu.setCreateTime(java.time.LocalDateTime.now());
        newMenu.setStatus(0); // 新建的菜单默认禁用，让用户手动启用

        menuMapper.insert(newMenu);

        // 自动同步按钮权限
        try {
            syncMenuButtons(newMenu.getId());
        } catch (Exception e) {
            log.warn("同步菜单按钮失败: menuId={}, error={}", newMenu.getId(), e.getMessage(), e);
        }

        com.example.wms.modules.system.dto.MenuImportResponse response =
            new com.example.wms.modules.system.dto.MenuImportResponse();
        response.setMenuId(newMenu.getId());
        response.setPageName(newMenu.getPageName());
        response.setWarnings(new java.util.ArrayList<>());

        log.info("从导入配置创建菜单成功: menuId={}, pageName={}", newMenu.getId(), newMenu.getPageName());

        return response;
    }

    /**
     * 从导入配置覆盖已有菜单
     */
    private com.example.wms.modules.system.dto.MenuImportResponse overwriteMenuFromImport(
            com.example.wms.modules.system.dto.MenuImportRequest request,
            com.example.wms.modules.system.dto.MenuExportData.MenuConfigExport menuConfig) {
        Long menuId = request.getMenuId();
        SysMenu existingMenu = menuMapper.selectById(menuId);
        if (existingMenu == null) {
            throw new BusinessException("菜单不存在");
        }

        // 计算差异
        java.util.Map<String, com.example.wms.modules.system.dto.MenuImportResponse.ConfigDiff> diffs =
            calculateConfigDiff(existingMenu, menuConfig);

        // 归档当前配置
        archiveMenuConfig(existingMenu, "导入配置前自动归档");

        // 更新配置
        SysMenu updateMenu = new SysMenu();
        updateMenu.setId(menuId);
        updateMenu.setPageName(menuConfig.getPageName());
        updateMenu.setIcon(menuConfig.getIcon());
        updateMenu.setTypeCode(menuConfig.getTypeCode());
        updateMenu.setMenuPositionCode(menuConfig.getMenuPositionCode());
        updateMenu.setSortNumber(menuConfig.getSortNumber());
        updateMenu.setUrl(menuConfig.getUrl());
        updateMenu.setLinkType(menuConfig.getLinkType());
        updateMenu.setSqlText(menuConfig.getSqlText());
        updateMenu.setTableName(menuConfig.getTableName());
        updateMenu.setPageType(menuConfig.getPageType());
        updateMenu.setConfigJson(menuConfig.getConfigJson());
        updateMenu.setI18nJson(menuConfig.getI18nJson());

        updateMenu.setParentId(existingMenu.getParentId()); // 保持原有父菜单
        updateMenu.setUpdateBy(getCurrentUsername());
        updateMenu.setUpdateTime(java.time.LocalDateTime.now());

        menuMapper.updateById(updateMenu);

        // 自动同步按钮权限
        try {
            syncMenuButtons(menuId);
        } catch (Exception e) {
            log.warn("同步菜单按钮失败: menuId={}, error={}", menuId, e.getMessage(), e);
        }

        com.example.wms.modules.system.dto.MenuImportResponse response =
            new com.example.wms.modules.system.dto.MenuImportResponse();
        response.setMenuId(menuId);
        response.setPageName(updateMenu.getPageName());
        response.setDiffs(diffs);
        response.setWarnings(new java.util.ArrayList<>());

        log.info("从导入配置覆盖菜单成功: menuId={}, pageName={}", menuId, updateMenu.getPageName());

        return response;
    }

    /**
     * 计算配置差异
     */
    private java.util.Map<String, com.example.wms.modules.system.dto.MenuImportResponse.ConfigDiff> calculateConfigDiff(
            SysMenu existing,
            com.example.wms.modules.system.dto.MenuExportData.MenuConfigExport newConfig) {
        java.util.Map<String, com.example.wms.modules.system.dto.MenuImportResponse.ConfigDiff> diffs =
            new java.util.LinkedHashMap<>();

        compareAndAddDiff(diffs, "页面名称", existing.getPageName(), newConfig.getPageName());
        compareAndAddDiff(diffs, "图标", existing.getIcon(), newConfig.getIcon());
        compareAndAddDiff(diffs, "类型编码", existing.getTypeCode(), newConfig.getTypeCode());
        compareAndAddDiff(diffs, "菜单位置", existing.getMenuPositionCode(), newConfig.getMenuPositionCode());
        compareAndAddDiff(diffs, "路由路径", existing.getUrl(), newConfig.getUrl());
        compareAndAddDiff(diffs, "链接类型", existing.getLinkType(), newConfig.getLinkType());
        compareAndAddDiff(diffs, "SQL语句", existing.getSqlText(), newConfig.getSqlText());
        compareAndAddDiff(diffs, "表名", existing.getTableName(), newConfig.getTableName());
        compareAndAddDiff(diffs, "页面类型", existing.getPageType(), newConfig.getPageType());

        // 对于JSON字段，只标记是否有变化，不显示具体内容（太长）
        String oldConfigJson = existing.getConfigJson();
        String newConfigJson = newConfig.getConfigJson();
        boolean configChanged = !java.util.Objects.equals(oldConfigJson, newConfigJson);
        if (configChanged) {
            com.example.wms.modules.system.dto.MenuImportResponse.ConfigDiff diff =
                new com.example.wms.modules.system.dto.MenuImportResponse.ConfigDiff();
            diff.setField("配置JSON");
            diff.setOldValue(oldConfigJson != null && oldConfigJson.length() > 100
                ? oldConfigJson.substring(0, 100) + "..." : oldConfigJson);
            diff.setNewValue(newConfigJson != null && newConfigJson.length() > 100
                ? newConfigJson.substring(0, 100) + "..." : newConfigJson);
            diffs.put("配置JSON", diff);
        }

        boolean i18nChanged = !java.util.Objects.equals(existing.getI18nJson(), newConfig.getI18nJson());
        if (i18nChanged) {
            com.example.wms.modules.system.dto.MenuImportResponse.ConfigDiff diff =
                new com.example.wms.modules.system.dto.MenuImportResponse.ConfigDiff();
            diff.setField("多语言配置");
            String oldI18n = existing.getI18nJson();
            String newI18n = newConfig.getI18nJson();
            diff.setOldValue(oldI18n != null && oldI18n.length() > 100
                ? oldI18n.substring(0, 100) + "..." : oldI18n);
            diff.setNewValue(newI18n != null && newI18n.length() > 100
                ? newI18n.substring(0, 100) + "..." : newI18n);
            diffs.put("多语言配置", diff);
        }

        return diffs;
    }

    /**
     * 比较并添加差异
     */
    private void compareAndAddDiff(
            java.util.Map<String, com.example.wms.modules.system.dto.MenuImportResponse.ConfigDiff> diffs,
            String fieldName, String oldValue, String newValue) {
        if (!java.util.Objects.equals(oldValue, newValue)) {
            com.example.wms.modules.system.dto.MenuImportResponse.ConfigDiff diff =
                new com.example.wms.modules.system.dto.MenuImportResponse.ConfigDiff();
            diff.setField(fieldName);
            diff.setOldValue(oldValue);
            diff.setNewValue(newValue);
            diffs.put(fieldName, diff);
        }
    }

    /**
     * 验证导入配置
     */
    private void validateImportConfig(com.example.wms.modules.system.dto.MenuExportData.MenuConfigExport menuConfig) {
        if (menuConfig == null) {
            throw new BusinessException("菜单配置不能为空");
        }
        if (!StringUtils.hasText(menuConfig.getPageName())) {
            throw new BusinessException("页面名称不能为空");
        }
        if (!StringUtils.hasText(menuConfig.getTypeCode())) {
            throw new BusinessException("类型编码不能为空");
        }

        // 验证configJson格式
        if (StringUtils.hasText(menuConfig.getConfigJson())) {
            try {
                objectMapper.readValue(menuConfig.getConfigJson(), MenuConfigDO.class);
            } catch (JsonProcessingException e) {
                throw new BusinessException("菜单配置JSON格式错误: " + e.getMessage());
            }
        }

        // SQL安全验证（只验证sqlText字段，不验证configJson中的按钮SQL）
        // sqlText为空时跳过验证（可能是目录类型的菜单）
        if (StringUtils.hasText(menuConfig.getSqlText())) {
            if (!isSafeSqlForImport(menuConfig.getSqlText())) {
                throw new BusinessException("sqlText包含不安全的操作");
            }
        }
    }

    /**
     * 导入时的SQL安全验证（比普通验证更宽松，因为这是从已存在的配置导入）
     * @param sql 要验证的SQL
     * @return true=安全, false=不安全
     */
    private boolean isSafeSqlForImport(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            return false;
        }

        String upperSql = sql.toUpperCase().trim();

        // 必须以SELECT开头（或者为空，允许空SQL）
        if (!upperSql.startsWith("SELECT") && !sql.trim().isEmpty()) {
            return false;
        }

        // 导入时的危险关键词检查 - 只检查真正危险的操作
        // 不检查 DELETE/UPDATE/INSERT，因为按钮配置中可能包含这些
        String[] dangerousKeywords = {
            "DROP", "TRUNCATE", "ALTER", "CREATE", "EXEC", "EXECUTE", "SCRIPT",
            "JAVASCRIPT", "DECLARE", "CURSOR",
            "XP_", "SP_", "GRANT", "REVOKE",
            "SHUTDOWN", "KILL"
        };

        for (String keyword : dangerousKeywords) {
            if (upperSql.contains(keyword)) {
                return false;
            }
        }

        // 检查是否包含多语句（分号，排除末尾的分号）
        if (sql.contains(";") && !sql.trim().endsWith(";")) {
            return false;
        }

        return true;
    }

    /**
     * 大数据量同步导出（使用 SXSSFWorkbook 流式写入）
     * @param request 导出请求
     * @param response HTTP响应
     */
    public void exportLargeData(com.example.wms.modules.system.dto.LargeDataExportRequest request,
                                 jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        SysMenu menu = menuMapper.selectById(request.getMenuId());
        if (menu == null) {
            throw new BusinessException("菜单不存在");
        }

        try {
            // 解析菜单配置
            MenuConfigDO config = null;
            if (StringUtils.hasText(menu.getConfigJson())) {
                config = objectMapper.readValue(menu.getConfigJson(), MenuConfigDO.class);
            }

            // 解析 i18nJson 用于获取本地化列名
            com.fasterxml.jackson.databind.JsonNode i18nRoot = null;
            if (StringUtils.hasText(menu.getI18nJson())) {
                try {
                    i18nRoot = objectMapper.readTree(menu.getI18nJson());
                } catch (Exception e) {
                    log.warn("Failed to parse i18nJson for menu: {}", menu.getId(), e);
                }
            }

            // 获取主键字段名
            String primaryKeyField = "id";
            if (config != null && config.getColumnList() != null) {
                for (ColumnConfigDO column : config.getColumnList()) {
                    if (column.getIsPrimaryKey() != null && column.getIsPrimaryKey()) {
                        primaryKeyField = column.getField();
                        break;
                    }
                }
            }

            // 构建主表查询SQL
            String masterSql = request.getExportSql();
            if (!StringUtils.hasText(masterSql)) {
                masterSql = menu.getSqlText();
            }

            // 根据导出模式处理SQL
            String finalMasterSql = masterSql;
            if ("selected".equals(request.getExportMode()) && request.getSelectedIds() != null && !request.getSelectedIds().isEmpty()) {
                String idsStr = request.getSelectedIds().stream()
                    .map(String::valueOf)
                    .collect(java.util.stream.Collectors.joining(","));
                String upperSql = masterSql.toUpperCase();
                String whereClause = upperSql.contains(" WHERE ")
                    ? " AND " + primaryKeyField + " IN (" + idsStr + ")"
                    : " WHERE " + primaryKeyField + " IN (" + idsStr + ")";
                finalMasterSql = masterSql + whereClause;
            }

            // 处理动态参数
            if (request.getParams() != null && !request.getParams().isEmpty()) {
                finalMasterSql = buildDynamicSql(finalMasterSql, request.getParams());
            }

            // 添加排序
            if (StringUtils.hasText(request.getSortField())) {
                boolean isValidSortField = false;
                if (config != null && config.getColumnList() != null) {
                    for (ColumnConfigDO column : config.getColumnList()) {
                        if (request.getSortField().equals(column.getField())) {
                            isValidSortField = true;
                            break;
                        }
                    }
                }
                if (isValidSortField) {
                    String sortOrder = StringUtils.hasText(request.getSortOrder()) ? request.getSortOrder() : "ASC";
                    finalMasterSql += " ORDER BY " + request.getSortField() + " " + sortOrder;
                }
            } else {
                finalMasterSql += " ORDER BY " + primaryKeyField + " DESC";
            }

            // 设置响应头
            String fileName = java.net.URLEncoder.encode(menu.getPageName() + "_" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".xlsx", "UTF-8");
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + fileName);

            // 使用 SXSSFWorkbook 进行流式写入
            try (org.apache.poi.xssf.streaming.SXSSFWorkbook workbook = new org.apache.poi.xssf.streaming.SXSSFWorkbook()) {
                // 导出主表数据
                exportMasterSheet(workbook, menu, config, finalMasterSql, i18nRoot);

                // 导出从表数据
                if (request.getIncludeDetailTables() != null && request.getIncludeDetailTables()
                    && config != null && config.getDetailTables() != null && !config.getDetailTables().isEmpty()) {
                    exportDetailSheets(workbook, menu, config, primaryKeyField, i18nRoot, masterSql);
                }

                // 写入响应输出流
                workbook.write(response.getOutputStream());
                response.getOutputStream().flush();
            }

        } catch (Exception e) {
            log.error("导出大数据失败: menuId={}, error={}", request.getMenuId(), e.getMessage(), e);
            throw new BusinessException("导出失败: " + e.getMessage());
        }
    }

    /**
     * 导出主表数据
     */
    private void exportMasterSheet(org.apache.poi.xssf.streaming.SXSSFWorkbook workbook, SysMenu menu,
                                     MenuConfigDO config, String sql,
                                     com.fasterxml.jackson.databind.JsonNode i18nRoot) {
        org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet(menu.getPageName());

        // 创建表头样式
        org.apache.poi.ss.usermodel.CellStyle headerStyle = createHeaderStyle(workbook);

        // 创建列配置
        List<ColumnConfigDO> columns = config != null && config.getColumnList() != null ? config.getColumnList() : new java.util.ArrayList<>();

        // 写入表头（使用本地化列名）
        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(0);
        for (int i = 0; i < columns.size(); i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            ColumnConfigDO column = columns.get(i);

            // 尝试从i18n配置中获取列标签
            String columnLabel = column.getField();
            if (i18nRoot != null && i18nRoot.has("columns")) {
                com.fasterxml.jackson.databind.JsonNode columnsNode = i18nRoot.get("columns");
                if (columnsNode != null && columnsNode.has(column.getField())) {
                    com.fasterxml.jackson.databind.JsonNode columnNode = columnsNode.get(column.getField());
                    if (columnNode != null && columnNode.has("label")) {
                        com.fasterxml.jackson.databind.JsonNode labelNode = columnNode.get("label");
                        if (labelNode.has("zh-CN")) {
                            columnLabel = labelNode.get("zh-CN").asText();
                        } else if (labelNode.has("en-US")) {
                            columnLabel = labelNode.get("en-US").asText();
                        }
                    }
                }
            }

            cell.setCellValue(columnLabel);
            cell.setCellStyle(headerStyle);
        }

        // 分批查询数据并写入（每批5000条）
        int batchSize = 5000;
        int offset = 0;

        while (true) {
            String limitSql = sql + " LIMIT " + batchSize + " OFFSET " + offset;
            List<Map<String, Object>> batchData = jdbcTemplate.queryForList(limitSql);

            if (batchData.isEmpty()) {
                break;
            }

            // 写入数据行
            for (Map<String, Object> row : batchData) {
                org.apache.poi.ss.usermodel.Row dataRow = sheet.createRow(sheet.getLastRowNum() + 1);
                for (int i = 0; i < columns.size(); i++) {
                    org.apache.poi.ss.usermodel.Cell cell = dataRow.createCell(i);
                    Object value = row.get(columns.get(i).getField());
                    setCellValue(cell, value);
                }
            }

            offset += batchSize;

            if (batchData.size() < batchSize) {
                break;
            }
        }

        // 设置固定列宽
        for (int i = 0; i < columns.size(); i++) {
            int fieldLength = columns.get(i).getField() != null ? columns.get(i).getField().length() : 10;
            int columnWidth = Math.max(15, Math.min(50, fieldLength * 2));
            sheet.setColumnWidth(i, columnWidth * 256);
        }
    }

    /**
     * 导出从表数据
     */
    private void exportDetailSheets(org.apache.poi.xssf.streaming.SXSSFWorkbook workbook, SysMenu menu,
                                      MenuConfigDO config, String primaryKeyField,
                                      com.fasterxml.jackson.databind.JsonNode i18nRoot, String masterSql) {
        if (config.getDetailTables() == null) {
            return;
        }

        for (int detailTableIndex = 0; detailTableIndex < config.getDetailTables().size(); detailTableIndex++) {
            DetailTableConfigDO detailTable = config.getDetailTables().get(detailTableIndex);
            org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet(
                detailTable.getTableLabel() != null ? detailTable.getTableLabel() : detailTable.getTableName());

            List<ColumnConfigDO> columns = detailTable.getColumnList() != null ? detailTable.getColumnList() : new java.util.ArrayList<>();

            // 写入表头
            org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(0);
            org.apache.poi.ss.usermodel.CellStyle headerStyle = createHeaderStyle(workbook);
            for (int i = 0; i < columns.size(); i++) {
                org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
                ColumnConfigDO column = columns.get(i);

                String columnLabel = column.getField();
                if (i18nRoot != null && i18nRoot.has("detailTables")) {
                    com.fasterxml.jackson.databind.JsonNode detailTablesNode = i18nRoot.get("detailTables");
                    if (detailTablesNode != null && detailTablesNode.has(String.valueOf(detailTableIndex))) {
                        com.fasterxml.jackson.databind.JsonNode detailTableI18n = detailTablesNode.get(String.valueOf(detailTableIndex));
                        if (detailTableI18n != null && detailTableI18n.has("columns")) {
                            com.fasterxml.jackson.databind.JsonNode detailColumnsNode = detailTableI18n.get("columns");
                            if (detailColumnsNode != null && detailColumnsNode.has(column.getField())) {
                                com.fasterxml.jackson.databind.JsonNode columnNode = detailColumnsNode.get(column.getField());
                                if (columnNode != null && columnNode.has("label")) {
                                    com.fasterxml.jackson.databind.JsonNode labelNode = columnNode.get("label");
                                    if (labelNode.has("zh-CN")) {
                                        columnLabel = labelNode.get("zh-CN").asText();
                                    } else if (labelNode.has("en-US")) {
                                        columnLabel = labelNode.get("en-US").asText();
                                    }
                                }
                            }
                        }
                    }
                }

                cell.setCellValue(columnLabel);
                cell.setCellStyle(headerStyle);
            }

            // 分批查询主表数据
            int batchSize = 5000;
            int offset = 0;

            while (true) {
                String masterIdSql = masterSql + " LIMIT " + batchSize + " OFFSET " + offset;
                List<Map<String, Object>> masterBatch = jdbcTemplate.queryForList(masterIdSql);

                if (masterBatch.isEmpty()) {
                    break;
                }

                // 查询从表数据
                for (Map<String, Object> masterRow : masterBatch) {
                    Object masterKeyValue = masterRow.get(primaryKeyField);
                    if (masterKeyValue == null) continue;

                    String detailSql = detailTable.getSqlText();
                    String upperSql = detailSql.toUpperCase();
                    String whereClause = upperSql.contains(" WHERE ")
                        ? " AND " + detailTable.getForeignKey() + " = " + masterKeyValue
                        : " WHERE " + detailTable.getForeignKey() + " = " + masterKeyValue;
                    detailSql = detailSql + whereClause;

                    List<Map<String, Object>> detailRows = jdbcTemplate.queryForList(detailSql);

                    for (Map<String, Object> row : detailRows) {
                        org.apache.poi.ss.usermodel.Row dataRow = sheet.createRow(sheet.getLastRowNum() + 1);
                        for (int i = 0; i < columns.size(); i++) {
                            org.apache.poi.ss.usermodel.Cell cell = dataRow.createCell(i);
                            Object value = row.get(columns.get(i).getField());
                            setCellValue(cell, value);
                        }
                    }
                }

                offset += batchSize;

                if (masterBatch.size() < batchSize) {
                    break;
                }
            }

            // 设置固定列宽
            for (int i = 0; i < columns.size(); i++) {
                int fieldLength = columns.get(i).getField() != null ? columns.get(i).getField().length() : 10;
                int columnWidth = Math.max(15, Math.min(50, fieldLength * 2));
                sheet.setColumnWidth(i, columnWidth * 256);
            }
        }
    }

    /**
     * 创建表头样式
     */
    private org.apache.poi.ss.usermodel.CellStyle createHeaderStyle(org.apache.poi.xssf.streaming.SXSSFWorkbook workbook) {
        org.apache.poi.ss.usermodel.CellStyle style = workbook.createCellStyle();
        org.apache.poi.ss.usermodel.Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(org.apache.poi.ss.usermodel.BorderStyle.THIN);
        return style;
    }

    /**
     * 设置单元格值
     */
    private void setCellValue(org.apache.poi.ss.usermodel.Cell cell, Object value) {
        if (value == null) {
            cell.setCellValue("");
        } else if (value instanceof Number) {
            cell.setCellValue(((Number) value).doubleValue());
        } else if (value instanceof Boolean) {
            cell.setCellValue((Boolean) value);
        } else {
            cell.setCellValue(String.valueOf(value));
        }
    }

    /**
     * 获取树形数据
     * 用于树表关联页面的左侧树数据获取
     * @param request 树数据请求
     * @return 树形数据列表
     */
    public List<TreeDataResponse> getTreeData(TreeDataRequest request) {
        SysMenu menu = menuMapper.selectById(request.getMenuId());
        if (menu == null) {
            throw new BusinessException("菜单不存在");
        }

        // 检查菜单配置
        if (!StringUtils.hasText(menu.getConfigJson())) {
            throw new BusinessException("菜单配置为空");
        }

        // 解析配置
        MenuConfigDO config;
        try {
            config = objectMapper.readValue(menu.getConfigJson(), MenuConfigDO.class);
        } catch (JsonProcessingException e) {
            throw new BusinessException("菜单配置解析失败");
        }

        // 获取主表的树配置（树表关联页面使用主表作为树）
        TreeTableConfigDO treeTableConfig = config.getTreeConfig();
        if (treeTableConfig == null) {
            throw new BusinessException("树配置为空，请确认主表配置了treeConfig");
        }

        // 检查必要字段
        if (!StringUtils.hasText(treeTableConfig.getValueField())) {
            throw new BusinessException("树的值字段配置为空");
        }
        if (!StringUtils.hasText(treeTableConfig.getLabelField())) {
            throw new BusinessException("树的显示字段配置为空");
        }

        // 构建SQL - 使用主表的SQL
        String sql = menu.getSqlText();
        if (!StringUtils.hasText(sql)) {
            throw new BusinessException("树SQL配置为空");
        }

        // 应用查询参数（可选）
        if (request.getParams() != null && !request.getParams().isEmpty()) {
            sql = buildDynamicSql(sql, request.getParams());
        }

        // 执行SQL查询
        List<Map<String, Object>> rawData = jdbcTemplate.queryForList(sql);

        // 构建树形结构 - 根据配置选择分组模式或父子关系模式
        if (treeTableConfig.isGroupMode()) {
            return buildGroupedTreeStructure(rawData, treeTableConfig);
        } else {
            return buildTreeStructure(rawData, treeTableConfig);
        }
    }

    /**
     * 构建分组模式的树形结构
     * 适用于按状态值等字段分组的场景
     * @param rawData 原始数据列表
     * @param config 树配置
     * @return 树形数据列表
     */
    private List<TreeDataResponse> buildGroupedTreeStructure(List<Map<String, Object>> rawData, TreeTableConfigDO config) {
        if (rawData == null || rawData.isEmpty()) {
            return new java.util.ArrayList<>();
        }

        log.info("[buildGroupedTreeStructure] 原始数据数量: {}, config: {}", rawData.size(), config);

        String groupField = config.getGroupField();
        String valueField = config.getValueField();
        String labelField = config.getLabelField();

        // 解析分组标签映射（处理中文输入法的智能引号）
        // 使用 LinkedHashMap 保持配置的顺序
        Map<String, String> groupLabelMap = new java.util.LinkedHashMap<>();
        if (StringUtils.hasText(config.getGroupLabels())) {
            try {
                // 将智能引号转换为普通引号
                String normalizedLabels = normalizeSmartQuotes(config.getGroupLabels());
                @SuppressWarnings("unchecked")
                Map<String, String> map = objectMapper.readValue(normalizedLabels, LinkedHashMap.class);
                groupLabelMap.putAll(map);
                log.info("[buildGroupedTreeStructure] 分组标签映射: {}", groupLabelMap);
            } catch (JsonProcessingException e) {
                log.warn("[buildGroupedTreeStructure] 解析分组标签失败: {}", config.getGroupLabels(), e);
            }
        }

        // 按分组字段分组数据
        Map<String, List<Map<String, Object>>> groupedData = new java.util.LinkedHashMap<>();
        for (Map<String, Object> row : rawData) {
            Object groupValueObj = row.get(groupField);
            String groupValue = groupValueObj != null ? String.valueOf(groupValueObj) : "";

            // 跳过已经在分组中的虚拟父节点（如果有的话）
            if (isVirtualGroupNode(row, valueField)) {
                continue;
            }

            groupedData.computeIfAbsent(groupValue, k -> new java.util.ArrayList<>()).add(row);
        }

        log.info("[buildGroupedTreeStructure] 分组结果: {}", groupedData.keySet());

        // 为每个分组创建根节点，按照 groupLabelMap 的顺序
        List<TreeDataResponse> rootNodes = new java.util.ArrayList<>();

        // 如果配置了分组标签映射，按照配置的顺序遍历
        if (!groupLabelMap.isEmpty()) {
            for (Map.Entry<String, String> labelEntry : groupLabelMap.entrySet()) {
                String groupValue = labelEntry.getKey();
                String groupLabel = labelEntry.getValue();

                // 检查是否有该分组的数据
                List<Map<String, Object>> groupRows = groupedData.get(groupValue);
                if (groupRows == null || groupRows.isEmpty()) {
                    continue;
                }

                // 创建分组根节点
                TreeDataResponse groupNode = createGroupNode(groupValue, groupLabel, groupRows,
                    groupField, valueField, labelField);
                rootNodes.add(groupNode);
            }
        }

        // 处理没有在 groupLabelMap 中配置的分组（放在后面）
        for (Map.Entry<String, List<Map<String, Object>>> entry : groupedData.entrySet()) {
            String groupValue = entry.getKey();

            // 跳过已经在 groupLabelMap 中处理的分组
            if (!groupLabelMap.isEmpty() && groupLabelMap.containsKey(groupValue)) {
                continue;
            }

            List<Map<String, Object>> groupRows = entry.getValue();
            String groupLabel = groupValue;

            // 创建分组根节点
            TreeDataResponse groupNode = createGroupNode(groupValue, groupLabel, groupRows,
                groupField, valueField, labelField);
            rootNodes.add(groupNode);
        }

        log.info("[buildGroupedTreeStructure] 最终根节点数量: {}", rootNodes.size());
        return rootNodes;
    }

    /**
     * 创建分组节点
     */
    private TreeDataResponse createGroupNode(String groupValue, String groupLabel,
            List<Map<String, Object>> groupRows, String groupField, String valueField, String labelField) {
        // 创建分组根节点
        TreeDataResponse groupNode = new TreeDataResponse();
        String groupId = "GROUP_" + groupValue;
        groupNode.setId(groupId);
        groupNode.setLabel(groupLabel);

        // 创建子节点列表
        List<TreeDataResponse> children = new java.util.ArrayList<>();

        // 为该分组下的每条数据创建子节点
        for (Map<String, Object> row : groupRows) {
            TreeDataResponse childNode = new TreeDataResponse();

            Object valueObj = row.get(valueField);
            String value = valueObj != null ? String.valueOf(valueObj) : "";

            childNode.setId(value);

            // 获取标签字段的值
            Object labelObj = row.get(labelField);
            String label = labelObj != null ? String.valueOf(labelObj) : value;
            childNode.setLabel(label);

            log.info("[buildGroupedTreeStructure] 子节点: id={}, label={}, row={}", value, label, row);

            // 保存原始数据
            Map<String, Object> nodeData = new java.util.HashMap<>();
            nodeData.putAll(row);
            childNode.setData(nodeData);

            childNode.setLevel(1);
            children.add(childNode);
        }

        groupNode.setChildren(children);
        groupNode.setData(createGroupNodeData(groupField, groupValue, groupLabel));
        groupNode.setLevel(0);
        return groupNode;
    }

    /**
     * 判断是否为虚拟分组节点
     */
    private boolean isVirtualGroupNode(Map<String, Object> row, String valueField) {
        Object valueObj = row.get(valueField);
        if (valueObj == null) return false;
        String value = String.valueOf(valueObj);
        return value.startsWith("GROUP_");
    }

    /**
     * 创建分组节点的数据对象
     */
    private Map<String, Object> createGroupNodeData(String groupField, String groupValue, String groupLabel) {
        Map<String, Object> data = new java.util.HashMap<>();
        data.put(groupField, groupValue);
        data.put("_isGroupNode", true);
        data.put("_groupLabel", groupLabel);
        return data;
    }

    /**
     * 将智能引号转换为普通引号（处理中文输入法输入的引号）
     * 中文输入法的智能引号: "" '' （全角/半角智能引号）
     * 标准JSON引号: " "
     */
    private String normalizeSmartQuotes(String input) {
        if (input == null) {
            return null;
        }
        // 将中文智能引号替换为标准ASCII引号
        return input
                // 中文智能双引号
                .replace("\u201C", "\"")  // "
                .replace("\u201D", "\"")  // "
                // 中文智能单引号
                .replace("\u2018", "'")   // '
                .replace("\u2019", "'");  // '
    }

    /**
     * 构建树形结构（父子关系模式）
     * @param rawData 原始数据列表
     * @param config 树配置
     * @return 树形数据列表
     */
    private List<TreeDataResponse> buildTreeStructure(List<Map<String, Object>> rawData, TreeTableConfigDO config) {
        if (rawData == null || rawData.isEmpty()) {
            return new java.util.ArrayList<>();
        }

        // 创建ID到节点的映射
        Map<String, TreeDataResponse> nodeMap = new java.util.HashMap<>();
        List<TreeDataResponse> rootNodes = new java.util.ArrayList<>();

        String parentField = config.getParentField();
        String valueField = config.getValueField();
        String labelField = config.getLabelField();

        // 第一遍：创建所有节点
        for (Map<String, Object> row : rawData) {
            TreeDataResponse node = new TreeDataResponse();

            Object valueObj = row.get(valueField);
            if (valueObj == null) {
                continue;
            }

            node.setId(String.valueOf(valueObj));

            Object labelObj = row.get(labelField);
            node.setLabel(labelObj != null ? String.valueOf(labelObj) : "");

            // 保存原始数据
            node.setData(row);
            node.setChildren(new java.util.ArrayList<>());

            nodeMap.put(node.getId(), node);
        }

        // 第二遍：建立父子关系
        for (Map<String, Object> row : rawData) {
            Object valueObj = row.get(valueField);
            if (valueObj == null) {
                continue;
            }

            String nodeId = String.valueOf(valueObj);
            TreeDataResponse node = nodeMap.get(nodeId);

            if (node == null) {
                continue;
            }

            // 获取父节点ID
            Object parentIdObj = StringUtils.hasText(parentField) ? row.get(parentField) : null;

            if (parentIdObj != null && !String.valueOf(parentIdObj).equals("0") &&
                !String.valueOf(parentIdObj).equals(nodeId)) {
                String parentId = String.valueOf(parentIdObj);
                TreeDataResponse parent = nodeMap.get(parentId);

                if (parent != null) {
                    parent.getChildren().add(node);
                } else {
                    // 父节点不存在，作为根节点
                    rootNodes.add(node);
                }
            } else {
                // 没有父节点或父节点为空，作为根节点
                rootNodes.add(node);
            }
        }

        // 设置节点层级
        setNodeLevel(rootNodes, 0);

        return rootNodes;
    }

    /**
     * 递归设置节点层级
     */
    private void setNodeLevel(List<TreeDataResponse> nodes, int level) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        for (TreeDataResponse node : nodes) {
            node.setLevel(level);
            if (node.getChildren() != null && !node.getChildren().isEmpty()) {
                setNodeLevel(node.getChildren(), level + 1);
            }
        }
    }

    // ========== 数据源查询相关方法 ==========

    /**
     * 查询列数据源（支持SQL查询）
     * 用于列配置中的数据源下拉选项
     * @param sql SQL查询语句，应返回value和label两列
     * @return 数据源列表，每项包含value和label
     */
    public List<Map<String, Object>> queryDataSource(String sql) {
        // 安全检查：只允许SELECT查询
        if (!StringUtils.hasText(sql)) {
            throw new BusinessException("SQL查询语句不能为空");
        }

        String trimmedSql = sql.trim().toUpperCase();
        if (!trimmedSql.startsWith("SELECT")) {
            throw new BusinessException("仅允许SELECT查询语句");
        }

        // 拒绝危险的SQL关键字（使用正则匹配单词边界，避免误判字段名）
        // 例如：DESCRIPTION 中的 SCRIPT 不应该被拦截
        String[] dangerousKeywords = {
            "\\BDROP\\B", "\\BDELETE\\B", "\\BTRUNCATE\\B", "\\BINSERT\\B",
            "\\BUPDATE\\B", "\\BALTER\\B", "\\BCREATE\\B", "\\BEXEC\\B",
            "\\BEXECUTE\\B", "--", "/\\*", "\\*/", "\\bXP_", "\\bSP_",
            "\\BDECLARE\\B", "\\BCURSOR\\B"
        };

        for (String keyword : dangerousKeywords) {
            if (keyword.matches(".*\\\\b.*") || keyword.contains("--") || keyword.contains("/*")) {
                // 使用正则匹配
                if (java.util.regex.Pattern.compile(keyword).matcher(trimmedSql).find()) {
                    throw new BusinessException("SQL语句包含不允许的关键字: " + keyword.replaceAll("\\\\b", ""));
                }
            }
        }

        try {
            // 执行查询
            List<Map<String, Object>> results = jdbcTemplate.queryForList(sql);

            // 转换为统一格式 {value, label}
            List<Map<String, Object>> formattedResults = new ArrayList<>();
            for (Map<String, Object> row : results) {
                Map<String, Object> formattedRow = new HashMap<>();

                // 尝试获取value和label字段
                Object value = row.get("value");
                Object label = row.get("label");

                // 如果没有value/label列，尝试使用第一列作为value，第二列作为label
                if (value == null && !row.isEmpty()) {
                    List<String> keys = new ArrayList<>(row.keySet());
                    if (!keys.isEmpty()) {
                        value = row.get(keys.get(0));
                        if (keys.size() > 1) {
                            label = row.get(keys.get(1));
                        } else {
                            label = value;
                        }
                    }
                }

                // 如果仍然没有值，跳过此行
                if (value == null) {
                    continue;
                }

                formattedRow.put("value", value);
                formattedRow.put("label", label != null ? label : value);

                formattedResults.add(formattedRow);
            }

            log.info("Successfully queried data source with SQL: {}, results: {}", sql, formattedResults.size());
            return formattedResults;

        } catch (Exception e) {
            log.error("Failed to query data source with SQL: {}", sql, e);
            throw new BusinessException("执行数据源查询失败: " + e.getMessage());
        }
    }

    // ==================== 数据映射辅助方法 ====================

    /**
     * 检查从表是否配置了 dataMapping
     * @param detailTable 从表配置
     * @return 是否配置了 dataMapping
     */
    private boolean hasDataMapping(DetailTableConfigDO detailTable) {
        return detailTable.getDataMapping() != null && !detailTable.getDataMapping().isEmpty();
    }

    /**
     * 从请求中获取映射字段的值
     * 优先从 parentData 中获取，其次从 params 中查找
     * @param request 查询请求
     * @param mapping 数据映射配置
     * @return 映射字段的值
     */
    private Object getMappingValue(DynamicQueryRequest request, DetailTableConfigDO.DataMappingDO mapping) {
        // 优先从 parentData 中获取
        if (request.getParentData() != null) {
            Object value = request.getParentData().get(mapping.getSourceField());
            if (value != null) return value;
        }

        // 兼容：从 params 中查找
        if (request.getParams() != null) {
            Object value = request.getParams().get(mapping.getSourceField());
            if (value != null) return value;
        }

        // 兼容：如果 sourceField 是 "id"，尝试从 masterKeyValue 获取
        if ("id".equalsIgnoreCase(mapping.getSourceField()) && request.getMasterKeyValue() != null) {
            return request.getMasterKeyValue();
        }

        return null;
    }

    /**
     * 追加WHERE条件到SQL
     * @param sql 原始SQL
     * @param params WHERE条件参数
     * @return 添加了WHERE条件的SQL
     */
    private String appendWhereConditions(String sql, Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return sql;
        }

        String upperSql = sql.toUpperCase();
        boolean hasWhere = upperSql.contains(" WHERE ");

        StringBuilder conditions = new StringBuilder();
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            if (conditions.length() > 0) {
                conditions.append(" AND ");
            }
            conditions.append(entry.getKey()).append(" = '").append(entry.getValue()).append("'");
        }

        if (conditions.length() == 0) {
            return sql;
        }

        String whereClause = hasWhere ? " AND " : " WHERE ";
        return sql + whereClause + conditions;
    }

    /**
     * 参数化追加 WHERE 条件（主从表/树表关联用）。
     * 关联值作为命名参数传入，杜绝拼接注入。
     * 字段名经白名单校验。
     *
     * 语义与 appendWhereConditions 等价，仅执行方式不同（参数化 vs 拼接）。
     * 返回 SqlWithParams：SQL 用 :rpN 占位符，值在 params Map 中。
     */
    private SqlWithParams appendWhereConditionsParametrized(String sql, Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return SqlWithParams.of(sql);
        }

        Map<String, Object> paramMap = new LinkedHashMap<>();
        StringBuilder conditions = new StringBuilder();
        int seq = 0;

        for (Map.Entry<String, Object> entry : params.entrySet()) {
            String fieldName = entry.getKey();
            Object value = entry.getValue();
            if (value == null) continue;

            validateFieldName(fieldName);

            if (conditions.length() > 0) {
                conditions.append(" AND ");
            }
            String pName = "rp" + (seq++);
            conditions.append(fieldName).append(" = :").append(pName);
            paramMap.put(pName, value);
        }

        if (conditions.length() == 0) {
            return SqlWithParams.of(sql);
        }

        String upperSql = sql.toUpperCase();
        boolean hasWhere = upperSql.contains(" WHERE ");
        String whereKeyword = hasWhere ? " AND " : " WHERE ";
        return new SqlWithParams(sql + whereKeyword + conditions, paramMap);
    }

    /**
     * 解析存储过程参数配置JSON字符串
     * @param procedureParams JSON格式的参数配置字符串
     * @return 参数配置列表
     */
    private List<com.example.wms.modules.system.dto.config.ProcedureParamConfigDO> parseProcedureParams(String procedureParams) {
        if (!StringUtils.hasText(procedureParams)) {
            return null;
        }

        try {
            return objectMapper.readValue(procedureParams,
                new TypeReference<List<com.example.wms.modules.system.dto.config.ProcedureParamConfigDO>>() {});
        } catch (JsonProcessingException e) {
            log.error("解析存储过程参数配置失败: {}", e.getMessage(), e);
            throw new BusinessException("存储过程参数配置格式错误");
        }
    }

}
