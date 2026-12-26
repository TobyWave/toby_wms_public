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
import com.example.wms.common.WmsTables;
import com.example.wms.modules.system.dto.*;
import com.example.wms.modules.system.dto.config.MenuConfigDO;
import com.example.wms.modules.system.dto.config.ColumnConfigDO;
import com.example.wms.modules.system.dto.config.ButtonConfigDO;
import com.example.wms.modules.system.dto.config.DetailTableConfigDO;
import com.example.wms.modules.system.dto.config.TreeTableConfigDO;
import com.example.wms.modules.system.mapper.MenuMapper;
import com.example.wms.modules.system.mapper.ButtonMapper;
import com.example.wms.modules.system.mapper.MenuArchiveMapper;
import com.example.wms.modules.system.dto.config.ButtonPageConfigDO;
import com.example.wms.utils.SqlParserUtil;
import com.example.wms.utils.SqlSafetyValidator;
import com.example.wms.utils.SqlTableIdentifier;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.time.LocalDateTime;

/**
 * 菜单Service - SQL配置菜单
 */
@Slf4j
@Service
public class MenuService {
    @org.springframework.beans.factory.annotation.Value("${agent.enabled:false}")
    private boolean agentEnabled;

    private List<SysMenu> visibleMenus(List<SysMenu> menus) {
        if (agentEnabled || menus == null) return menus;
        return menus.stream().filter(menu -> !"ai-model".equals(menu.getMenuCode())
                && !"/system/ai-model".equals(menu.getUrl())).toList();
    }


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

    @Autowired
    private LowCodeAccessService lowCodeAccessService;

    @Autowired
    private DynamicSqlBinder dynamicSqlBinder;

    @Autowired
    private DynamicDmlExecutor dynamicDmlExecutor;

    private NamedParameterJdbcTemplate namedJdbc;

    @org.springframework.beans.factory.annotation.Value("${export.max-sync-rows:10000}")
    private int maxSyncRows = 10000;

    private java.util.concurrent.Semaphore exportSlots = new java.util.concurrent.Semaphore(2);

    @org.springframework.beans.factory.annotation.Value("${export.max-concurrent:2}")
    void configureExportSlots(int count) {
        if (count < 1) throw new IllegalArgumentException("export.max-concurrent 必须为正数");
        exportSlots = new java.util.concurrent.Semaphore(count);
    }

    void acquireExportSlot() {
        if (!exportSlots.tryAcquire()) throw new BusinessException("导出任务繁忙，请稍后重试");
    }

    void releaseExportSlot() {
        exportSlots.release();
    }


    private NamedParameterJdbcTemplate namedJdbc() {
        if (namedJdbc == null) {
            namedJdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
        }
        return namedJdbc;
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
        return buildMenuTree(visibleMenus(menus), 0L, locale);
    }

    /**
     * 获取所有菜单树（用于菜单管理）
     * @param locale 语言代码
     * @return 菜单树
     */
    public List<MenuResponse> getAllMenuTree(String locale) {
        List<SysMenu> menus = menuMapper.selectAllMenus();
        return buildMenuTree(visibleMenus(menus), 0L, locale);
    }

    /**
     * 获取所有菜单树（用于菜单管理，不使用多语言）
     * @return 菜单树
     */
    public List<MenuResponse> getAllMenuTreeForManagement() {
        List<SysMenu> menus = menuMapper.selectAllMenus();
        return buildManagementMenuTree(visibleMenus(menus), 0L);
    }

    /**
     * 菜单管理按需加载完整编辑数据。传入 revision 时校验当前版本。
     */
    public MenuResponse getManagementEditor(Long id, String revision) {
        lowCodeAccessService.requireMenuDesigner();
        SysMenu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException("菜单不存在");
        }
        if (StringUtils.hasText(revision) && !MenuRevision.of(menu).equals(revision)) {
            throw new BusinessException("菜单已由其他人发布，请重新加载后再保存");
        }
        return buildMenuResponseWithoutI18n(menu);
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
                throw new BusinessException("菜单配置解析失败", e);
            }
        }
        omitViewButtons(config);

        // 查询该菜单下的所有按钮类型的子菜单
        LambdaQueryWrapper<SysMenu> buttonWrapper = new LambdaQueryWrapper<>();
        buttonWrapper.eq(SysMenu::getParentId, id)
                .eq(SysMenu::getStatus, 1)
                .in(SysMenu::getTypeCode, Arrays.asList(
                    "ButtonType_AddButton",
                    "ButtonType_EditButton",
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

        // 按作用域区分按钮ID，避免弹窗或从表同名按钮覆盖主表按钮ID
        Map<String, Long> mainButtonIdMap = new HashMap<>();
        Map<String, Long> detailButtonIdMap = new HashMap<>();
        Map<String, Long> fallbackButtonIdMap = new HashMap<>();
        for (SysButton sysButton : sysButtons) {
            if (LowCodeAccessService.BUTTON_MAIN.equals(sysButton.getButtonType())) {
                mainButtonIdMap.put(sysButton.getButtonCode(), sysButton.getId());
            } else if (LowCodeAccessService.BUTTON_DETAIL.equals(sysButton.getButtonType())) {
                String key = (sysButton.getDetailTableIndex() == null ? "" : sysButton.getDetailTableIndex()) + "::" + sysButton.getButtonCode();
                detailButtonIdMap.put(key, sysButton.getId());
                detailButtonIdMap.putIfAbsent("::" + sysButton.getButtonCode(), sysButton.getId());
            }
            fallbackButtonIdMap.putIfAbsent(sysButton.getButtonCode(), sysButton.getId());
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
                        // 编辑、删除按钮默认显示在行操作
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
            // 配置了 buttonList，需要为每个按钮添加 id 字段（含弹窗内按钮及嵌套弹窗按钮）
            if (config.getButtonList() != null && !config.getButtonList().isEmpty()) {
                for (com.example.wms.modules.system.dto.config.ButtonConfigDO buttonConfig : config.getButtonList()) {
                    // 从 sysButton 表中查找对应的按钮ID
                    String buttonCode = buttonConfig.getButtonCode() != null ? buttonConfig.getButtonCode() : buttonConfig.getTypeCode();
                    Long matchedId = mainButtonIdMap.getOrDefault(buttonCode, fallbackButtonIdMap.get(buttonCode));
                    if (matchedId != null) {
                        buttonConfig.setId(matchedId);
                    }
                    attachDialogButtonIds(buttonConfig, buttonConfig.getId(), sysButtons);
                }
            }
        }

        // 同样为从表按钮添加 id 字段（严禁跨从表或跨主表回退借用 ID）
        if (config.getDetailTables() != null && !config.getDetailTables().isEmpty()) {
            boolean singleDetailTable = config.getDetailTables().size() == 1;
            for (int detailIdx = 0; detailIdx < config.getDetailTables().size(); detailIdx++) {
                com.example.wms.modules.system.dto.config.DetailTableConfigDO detailTable = config.getDetailTables().get(detailIdx);
                if (detailTable.getButtonList() != null && !detailTable.getButtonList().isEmpty()) {
                    for (com.example.wms.modules.system.dto.config.ButtonConfigDO buttonConfig : detailTable.getButtonList()) {
                        String buttonCode = buttonConfig.getButtonCode() != null ? buttonConfig.getButtonCode() : buttonConfig.getTypeCode();
                        Long matchedId = detailButtonIdMap.get(detailIdx + "::" + buttonCode);
                        if (matchedId == null && singleDetailTable) {
                            matchedId = detailButtonIdMap.get("::" + buttonCode);
                        }
                        if (matchedId != null) {
                            buttonConfig.setId(matchedId);
                        }
                        attachDialogButtonIds(buttonConfig, buttonConfig.getId(), sysButtons);
                    }
                }
            }
        }

        // 设置 i18nJson 配置（在 configJson 解析之后，确保不会被覆盖）
        config.setI18nJson(menu.getI18nJson());

        return config;
    }

    /**
     * 递归为弹窗页面及弹窗从表中的按钮回填 fts_sys_button.id，与 LowCodeAccessService 的作用域定位保持一致。
     */
    private void attachDialogButtonIds(com.example.wms.modules.system.dto.config.ButtonConfigDO ownerButton,
                                       Long ownerButtonId,
                                       List<SysButton> sysButtons) {
        if (ownerButton == null || ownerButton.getPageConfig() == null || ownerButtonId == null) {
            return;
        }
        ButtonPageConfigDO page = ownerButton.getPageConfig();
        if (page.getButtonList() != null && !page.getButtonList().isEmpty()) {
            for (com.example.wms.modules.system.dto.config.ButtonConfigDO dialogBtn : page.getButtonList()) {
                if (dialogBtn == null) {
                    continue;
                }
                Long matchedId = resolveDialogButtonId(dialogBtn, ownerButtonId, null, 0, sysButtons);
                if (matchedId != null) {
                    dialogBtn.setId(matchedId);
                }
                attachDialogButtonIds(dialogBtn, dialogBtn.getId(), sysButtons);
            }
        }
        if (page.getDetailTables() != null && !page.getDetailTables().isEmpty()) {
            int detailCount = page.getDetailTables().size();
            for (int detailIdx = 0; detailIdx < detailCount; detailIdx++) {
                com.example.wms.modules.system.dto.config.DetailTableConfigDO detailTable = page.getDetailTables().get(detailIdx);
                if (detailTable == null || detailTable.getButtonList() == null || detailTable.getButtonList().isEmpty()) {
                    continue;
                }
                for (com.example.wms.modules.system.dto.config.ButtonConfigDO dialogBtn : detailTable.getButtonList()) {
                    if (dialogBtn == null) {
                        continue;
                    }
                    Long matchedId = resolveDialogButtonId(dialogBtn, ownerButtonId, detailIdx, detailCount, sysButtons);
                    if (matchedId != null) {
                        dialogBtn.setId(matchedId);
                    }
                    attachDialogButtonIds(dialogBtn, dialogBtn.getId(), sysButtons);
                }
            }
        }
    }

    private Long resolveDialogButtonId(com.example.wms.modules.system.dto.config.ButtonConfigDO dialogBtn,
                                       Long parentButtonId,
                                       Integer detailTableIndex,
                                       int detailTableCount,
                                       List<SysButton> sysButtons) {
        String buttonCode = dialogBtn.getButtonCode() != null ? dialogBtn.getButtonCode() : dialogBtn.getTypeCode();
        if (!StringUtils.hasText(buttonCode)) {
            return null;
        }
        Long configuredId = dialogBtn.getId();
        if (configuredId != null) {
            for (SysButton candidate : sysButtons) {
                if (configuredId.equals(candidate.getId())
                        && LowCodeAccessService.BUTTON_DIALOG.equals(candidate.getButtonType())
                        && parentButtonId.equals(candidate.getParentButtonId())
                        && buttonCode.equals(candidate.getButtonCode())
                        && java.util.Objects.equals(detailTableIndex, candidate.getDetailTableIndex())) {
                    return candidate.getId();
                }
            }
        }
        List<SysButton> exact = sysButtons.stream()
                .filter(b -> LowCodeAccessService.BUTTON_DIALOG.equals(b.getButtonType())
                        && parentButtonId.equals(b.getParentButtonId())
                        && buttonCode.equals(b.getButtonCode())
                        && java.util.Objects.equals(detailTableIndex, b.getDetailTableIndex()))
                .toList();
        if (exact.size() == 1) {
            return exact.get(0).getId();
        }
        if (detailTableIndex == null || detailTableCount <= 1) {
            List<SysButton> legacy = sysButtons.stream()
                    .filter(b -> LowCodeAccessService.BUTTON_DIALOG.equals(b.getButtonType())
                            && b.getParentButtonId() == null
                            && b.getDetailTableIndex() == null
                            && buttonCode.equals(b.getButtonCode()))
                    .toList();
            if (legacy.size() == 1) {
                return legacy.get(0).getId();
            }
        }
        return null;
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
    @Transactional(rollbackFor = Exception.class)
    public MenuResponse createMenu(MenuCreateRequest request) {
        lowCodeAccessService.requireMenuDesigner();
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

        menu.setMenuCode(resolveMenuCode(request.getMenuCode(), null, menu.getPageName()));
        menuMapper.insert(menu);

        // 自动同步按钮权限（失败时触发整个创建事务回滚）
        String syncedConfigJson = syncMenuButtonsInternal(menu.getId(), null);
        if (syncedConfigJson != null) {
            menu.setConfigJson(syncedConfigJson);
        }

        return buildMenuResponse(menu);
    }

    private SysMenu checkRevision(Long id, String revision) {
        SysMenu menu = revision == null ? menuMapper.selectById(id) : menuMapper.lockForPublish(id);
        if (menu == null) throw new BusinessException("菜单不存在");
        if (revision != null && !MenuRevision.of(menu).equals(revision)) {
            throw new BusinessException("菜单已由其他人发布，请重新加载后再保存");
        }
        return menu;
    }

    /**
     * 更新菜单
     * @param request 更新请求
     * @return 菜单响应
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = {"menuConfig", "i18nConfig"}, key = "#request.id")
    public MenuResponse updateMenu(MenuUpdateRequest request) {
        lowCodeAccessService.requireMenuDesigner();
        SysMenu existingMenu = checkRevision(request.getId(), request.getRevision());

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
        menu.setMenuCode(resolveMenuCode(request.getMenuCode(), existingMenu, menu.getPageName()));

        menuMapper.updateById(menu);

        // 自动同步按钮权限（失败时触发整个更新事务回滚）
        String syncedConfigJson = syncMenuButtonsInternal(request.getId(), existingMenu.getConfigJson());
        if (syncedConfigJson != null) {
            menu.setConfigJson(syncedConfigJson);
        }

        return buildMenuResponse(menu);
    }

    // 旧客户端和旧导入文件不传编码时，保留目标菜单地址。
    String resolveMenuCode(String requested, SysMenu existing, String pageName) {
        if (!StringUtils.hasText(requested) && existing != null && StringUtils.hasText(existing.getMenuCode())) {
            return existing.getMenuCode();
        }
        if (StringUtils.hasText(requested)) {
            String code = requested.trim().toLowerCase(java.util.Locale.ROOT);
            if (!code.matches("[a-z][a-z0-9-]{0,63}")) {
                throw new BusinessException("菜单编码需以英文字母开头，仅允许字母、数字和短横线，最长64位");
            }
            Long owner = menuMapper.findCodeOwner(code);
            if (owner != null && (existing == null || !owner.equals(existing.getId()))) {
                throw new BusinessException("菜单编码已存在：" + code);
            }
            return code;
        }
        String base = pageName == null ? "" : pageName.toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        if (!base.matches("[a-z].*")) base = "menu";
        if (base.length() > 54) base = base.substring(0, 54);
        if (!base.equals("menu") && menuMapper.findCodeOwner(base) == null) return base;
        return base + "-" + java.util.UUID.randomUUID().toString().substring(0, 8);
    }

    /**
     * 复制菜单
     * @param menuId 要复制的菜单ID
     * @return 复制后的菜单
     */
    @Transactional
    @CacheEvict(value = {"menuConfig", "i18nConfig"}, allEntries = true)
    public MenuResponse copyMenu(Long menuId) {
        lowCodeAccessService.requireMenuDesigner();
        SysMenu originalMenu = menuMapper.selectById(menuId);
        if (originalMenu == null) {
            throw new BusinessException("菜单不存在");
        }

        SysMenu newMenu = new SysMenu();
        BeanUtils.copyProperties(originalMenu, newMenu);
        newMenu.setId(IdWorker.getId());
        newMenu.setPageName(originalMenu.getPageName() + "(副本)");
        newMenu.setMenuCode(resolveMenuCode(null, null, originalMenu.getMenuCode() + "-copy"));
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
            log.error("菜单配置归档失败: menuId={}", menu.getId(), e);
            throw new BusinessException("菜单归档失败，已停止发布", e);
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
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = {"menuConfig", "i18nConfig"}, allEntries = true)
    public MenuResponse rollbackMenuConfig(MenuRollbackRequest request) {
        lowCodeAccessService.requireMenuDesigner();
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
        SysMenu currentMenu = checkRevision(archive.getMenuId(), request.getRevision());
        if (currentMenu != null) {
            archiveMenuConfig(currentMenu, backupDescription);
        }

        // 回滚配置
        SysMenu updateMenu = new SysMenu();
        updateMenu.setId(archive.getMenuId());
        updateMenu.setPageName(archive.getPageName());
        updateMenu.setIcon(archive.getIcon());
        updateMenu.setMenuPositionCode(archive.getMenuPositionCode());
        updateMenu.setSqlText(archive.getSqlText());
        updateMenu.setConfigJson(archive.getConfigJson());
        updateMenu.setI18nJson(archive.getI18nJson());
        updateMenu.setTableName(archive.getTableName());
        updateMenu.setPageType(archive.getPageType());

        menuMapper.updateById(updateMenu);

        // 同步按钮权限（失败时触发整个回滚事务回滚）
        String syncedConfigJson = syncMenuButtonsInternal(
                archive.getMenuId(), currentMenu != null ? currentMenu.getConfigJson() : null);
        if (syncedConfigJson != null) {
            updateMenu.setConfigJson(syncedConfigJson);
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
        lowCodeAccessService.requireMenuDesigner();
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
        try {
            SqlSafetyValidator.assertSingleReadSelect(sql);
            return true;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    /**
     * 动态查询数据。执行哪条 SQL、哪个存储过程只来自菜单配置。
     */
    public IPage<Map<String, Object>> queryDynamicData(DynamicQueryRequest request) {
        rejectClientSql(request.getSql(), request.getParams());
        int[] page = DynamicPageQuery.normalizePage(request.getPageNum(), request.getPageSize());
        SysMenu menu = lowCodeAccessService.requireMenu(request.getMenuId());
        if (org.slf4j.MDC.get("traceId") != null) {
            org.slf4j.MDC.put("menuCode", menu.getMenuCode());
        }
        MenuConfigDO config = StringUtils.hasText(menu.getConfigJson())
                ? lowCodeAccessService.readConfig(menu) : new MenuConfigDO();

        if (StringUtils.hasText(request.getButtonCode())) {
            if ("document".equals(menu.getPageType()) || "form".equals(menu.getPageType())) {
                throw new BusinessException("请通过表单或单据保存接口提交变更");
            }
            return new ConfiguredButtonExecutor(lowCodeAccessService, procedureExecutor, dynamicDmlExecutor, objectMapper)
                    .execute(menu, config, request, getCurrentUsername());
        }

        try {
            return new DynamicPageQuery(lowCodeAccessService, dynamicSqlBinder, namedJdbc(), objectMapper)
                    .query(menu, config, request, page);
        } catch (DataAccessException ex) {
            String reason = MenuQueryDiagnostic.describe(ex, lowCodeAccessService);
            if (reason == null) throw ex;

            String scope = StringUtils.hasText(request.getParentButtonCode()) ? "弹窗" : "";
            scope += request.getDetailTableIndex() == null ? "主表" : "从表 " + (request.getDetailTableIndex() + 1);
            throw new BusinessException(scope + "查询失败（" + reason + "）", ex);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateDetailBatch(List<DynamicQueryRequest> rows) {
        if (rows == null || rows.isEmpty() || rows.size() > 1000 || rows.getFirst() == null) {
            throw new BusinessException("每批需要 1 至 1000 行");
        }
        var first = rows.getFirst();
        var menu = lowCodeAccessService.requireMenu(first.getMenuId());
        if ("document".equals(menu.getPageType()) || "form".equals(menu.getPageType())
                || first.getDetailTableIndex() == null || !StringUtils.hasText(first.getButtonCode())) {
            throw new BusinessException("请选择从表更新按钮");
        }
        var button = lowCodeAccessService.requireButton(menu, first.getButtonCode(),
                first.getParentButtonCode(), first.getDetailTableIndex());
        var statements = SqlParserUtil.parseMultipleSql(lowCodeAccessService.resolveSql(button));
        if (!"sql".equalsIgnoreCase(button.getButtonConfigType()) || statements.size() != 1
                || !statements.getFirst().stripLeading().matches("(?is)^UPDATE\\s+.*")
                || !List.of("ButtonType_BatchEditButton", "ButtonType_OperationButton").contains(button.getTypeCode())) {
            throw new BusinessException("批量保存需要配置单条 UPDATE 语句");
        }
        SqlParserUtil.validateSqlStatements(statements);
        var config = lowCodeAccessService.readConfig(menu);
        var executor = new ConfiguredButtonExecutor(lowCodeAccessService, procedureExecutor, dynamicDmlExecutor, objectMapper);
        var columns = lowCodeAccessService.columnsForScope(config, first.getParentButtonCode(), first.getDetailTableIndex());
        var username = getCurrentUsername();
        var detail = lowCodeAccessService.detailTableForScope(config, first.getParentButtonCode(), first.getDetailTableIndex());
        int index = 0;
        for (var row : rows) {
            if (row == null || !java.util.Objects.equals(first.getMenuId(), row.getMenuId())
                    || !first.getButtonCode().equals(row.getButtonCode())
                    || !first.getDetailTableIndex().equals(row.getDetailTableIndex())
                    || !java.util.Objects.equals(first.getParentButtonCode(), row.getParentButtonCode())
                    || !java.util.Objects.equals(first.getParentData(), row.getParentData())) {
                throw new BusinessException("批量操作必须属于同一主记录和从表按钮");
            }
            rejectClientSql(row.getSql(), row.getParams());
            index++;
            if ("ButtonType_BatchEditButton".equals(button.getTypeCode())) {
                if (row.getParams() == null) throw new BusinessException("缺少批量编辑参数");
                var values = new java.util.HashMap<>(row.getParams());
                if (detail.getDataMapping() != null) {
                    for (var mapping : detail.getDataMapping()) {
                        Object parent = row.getParentData() == null ? null : row.getParentData().get(mapping.getSourceField());
                        if (parent == null || parent.toString().isBlank()) throw new BusinessException("主表关联字段不能为空");
                        values.put(mapping.getTargetField(), parent);
                    }
                }
                ColumnValidation.check(columns, values);
                row.setParams(values);
            }
            if (executor.executeAuthorized(menu, config, row, username, button).getTotal() != 1) {
                throw new BusinessException("第 " + index + " 行未命中唯一记录，整批已回滚");
            }
        }
        return index;
    }

    @Transactional(rollbackFor = Exception.class)
    public String saveDocument(DocumentSaveRequest request) {
        SysMenu menu = lowCodeAccessService.requireMenu(request.menuId());
        var config = lowCodeAccessService.readConfig(menu);
        var header = request.header();
        var changes = request.changes();
        if (!("document".equals(menu.getPageType()) || "form".equals(menu.getPageType()))
                || header == null || header.detailTableIndex() != null || header.values() == null
                || !("add".equals(header.action()) || "edit".equals(header.action()))
                || changes == null || changes.size() > 1000
                || ("form".equals(menu.getPageType()) && !changes.isEmpty())) {
            throw new BusinessException("表单或单据参数无效，明细变更上限为 1000 行");
        }
        var parent = new java.util.HashMap<>(header.values());
        if (config.getColumnList() == null || config.getColumnList().isEmpty()) {
            throw new BusinessException("请配置表单字段");
        }
        String key = config.getColumnList().stream().filter(c -> Boolean.TRUE.equals(c.getIsPrimaryKey()))
                .map(c -> c.getField()).findFirst().orElse("id");
        if ("add".equals(header.action())) {
            parent.put(key, IdWorker.getId());
        } else if (parent.get(key) == null || parent.get(key).toString().isBlank()) {
            throw new BusinessException("编辑记录需要主键");
        }
        saveDocumentRow(menu, config, header, parent, null);
        for (var change : changes) {
            if (change == null || change.detailTableIndex() == null || change.values() == null
                    || ("add".equals(header.action()) && !"add".equals(change.action()))) {
                throw new BusinessException("明细操作无效");
            }
            var detail = lowCodeAccessService.detailTableForScope(config, null, change.detailTableIndex());
            if (detail.getDataMapping() == null || detail.getDataMapping().isEmpty()) {
                throw new BusinessException("请配置单据明细关联");
            }
            var values = new java.util.HashMap<>(change.values());
            for (var mapping : detail.getDataMapping()) {
                Object value = parent.get(mapping.getSourceField());
                if (value == null || value.toString().isBlank()) throw new BusinessException("单头关联字段不能为空");
                values.put(mapping.getTargetField(), value);
            }
            saveDocumentRow(menu, config, change, values, parent);
        }
        return parent.get(key).toString();
    }

    private void saveDocumentRow(SysMenu menu, MenuConfigDO config, DocumentSaveRequest.Change change,
                                 Map<String, Object> values, Map<String, Object> parent) {
        rejectClientSql(null, values);
        var button = lowCodeAccessService.requireButton(menu, change.buttonCode(), null, change.detailTableIndex());
        String type = switch (String.valueOf(change.action())) {
            case "add" -> "ButtonType_AddButton";
            case "edit" -> "ButtonType_EditButton";
            case "delete" -> "ButtonType_DeleteButton";
            default -> throw new BusinessException("未知单据操作");
        };
        var sql = lowCodeAccessService.resolveSql(button);
        var statements = SqlParserUtil.parseMultipleSql(sql);
        if (!type.equals(button.getTypeCode()) || !"sql".equalsIgnoreCase(button.getButtonConfigType())
                || statements.size() != 1) {
            throw new BusinessException("单据操作需要对应类型的单条 SQL 按钮");
        }
        SqlParserUtil.validateSqlStatements(statements);
        if (!"delete".equals(change.action())) {
            ColumnValidation.check(lowCodeAccessService.columnsForScope(config, null, change.detailTableIndex()), values);
        }
        if (parent != null && !"add".equals(change.action())) {
            var parameters = SqlParserUtil.extractParameters(sql);
            var detail = lowCodeAccessService.detailTableForScope(config, null, change.detailTableIndex());
            if (detail.getDataMapping().stream().anyMatch(m -> !parameters.contains(m.getTargetField()))) {
                throw new BusinessException("明细修改和删除 SQL 必须绑定全部关联字段");
            }
        }
        DynamicQueryRequest row = new DynamicQueryRequest();
        row.setMenuId(menu.getId());
        row.setDetailTableIndex(change.detailTableIndex());
        row.setButtonCode(change.buttonCode());
        row.setParams(values);
        row.setParentData(parent);
        var result = new ConfiguredButtonExecutor(lowCodeAccessService, procedureExecutor, dynamicDmlExecutor, objectMapper)
                .execute(menu, config, row, getCurrentUsername());
        if (result.getTotal() != 1) throw new BusinessException("保存未命中唯一记录，请检查版本、关联条件或刷新重试");
    }

    private void rejectClientSql(String sql, Map<String, Object> params) {
        if (StringUtils.hasText(sql)) {
            throw new BusinessException("不允许在请求中指定SQL");
        }
        if (params == null) {
            return;
        }
        String[] forbidden = {"_sql", "_procedureName", "_procedureParams", "_buttonConfigType", "_action"};
        for (String key : forbidden) {
            Object value = params.get(key);
            if (value != null && StringUtils.hasText(String.valueOf(value))) {
                throw new BusinessException("不允许在请求中指定SQL或存储过程");
            }
        }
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
        lowCodeAccessService.requireMenuDesigner();
        SqlSafetyValidator.assertSingleReadSelect(sql);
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
                    ps.setMaxRows(1);
                    ps.setQueryTimeout(5);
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

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据SQL生成列失败", e);
            throw new BusinessException("SQL执行失败");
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
                    // 包装形态（wrapAsDerivedTable 产物）下，indexOf 会误命中 derived table 内层，
                    // 强制按"外层无 WHERE 无 ORDER BY"处理，走末尾添加分支
                    boolean isWrapped = sql.toUpperCase().startsWith("SELECT * FROM (");
                    int whereIndex = isWrapped ? -1 : sql.toUpperCase().indexOf(" WHERE ");
                    int orderIndex = isWrapped ? -1 : sql.toUpperCase().indexOf(" ORDER BY ");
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
    private List<MenuResponse> buildManagementMenuTree(List<SysMenu> menus, Long parentId) {
        return menus.stream()
                .filter(menu -> {
                    Long menuParentId = menu.getParentId();
                    if (parentId == 0L) {
                        return menuParentId == null || menuParentId == 0L;
                    }
                    return parentId.equals(menuParentId);
                })
                .map(menu -> {
                    MenuResponse response = buildManagementTreeNode(menu);
                    List<MenuResponse> children = buildManagementMenuTree(menus, menu.getId());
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

                    // 从 fts_sys_button 表中读取该菜单的按钮权限
                    LambdaQueryWrapper<SysButton> buttonWrapper = new LambdaQueryWrapper<>();
                    buttonWrapper.eq(SysButton::getMenuId, menu.getId())
                            .eq(SysButton::getStatus, 1)
                            .orderByAsc(SysButton::getSortNumber);
                    List<SysButton> buttons = buttonMapper.selectList(buttonWrapper);

                    // 添加主表、从表与弹窗按钮（弹窗按钮按 parent_button_id 挂在所属父按钮下，主表按钮优先于从表按钮分组排列）
                    com.fasterxml.jackson.databind.JsonNode i18nRoot = parseI18nRoot(menu.getI18nJson(), menu.getId());
                    Map<Long, SysButton> buttonEntityMap = new java.util.LinkedHashMap<>();
                    for (SysButton btn : buttons) {
                        buttonEntityMap.put(btn.getId(), btn);
                    }
                    Map<String, String> detailTableLabelMap = buildDetailTableLabelMap(menu, buttons, i18nRoot, locale);

                    Map<Long, MenuTreeResponse> buttonNodeMap = new java.util.LinkedHashMap<>();
                    for (SysButton btn : buttons) {
                        String detailTableLabel = resolveDetailTableLabel(btn, detailTableLabelMap);
                        MenuTreeResponse buttonResponse = MenuTreeResponse.builder()
                                .id(btn.getId())
                                .name(getButtonLocalizedNameFromDb(btn, buttonEntityMap, i18nRoot, locale))
                                .type(3) // 按钮类型
                                .typeCode(btn.getButtonCode())
                                .buttonType(btn.getButtonType())
                                .detailTableIndex(btn.getDetailTableIndex())
                                .detailTableLabel(detailTableLabel)
                                .icon(btn.getIcon())
                                .parentId(btn.getParentButtonId() != null ? btn.getParentButtonId() : menu.getId())
                                .sortNumber(btn.getSortNumber())
                                .selected(selectedIdSet.contains(btn.getId()))
                                .build();
                        buttonNodeMap.put(btn.getId(), buttonResponse);
                    }

                    java.util.Comparator<SysButton> buttonOrder = java.util.Comparator
                            .comparing((SysButton b) -> b.getSortNumber() == null ? Integer.MAX_VALUE : b.getSortNumber())
                            .thenComparing(SysButton::getId, java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()));

                    buttons.stream()
                            .filter(btn -> LowCodeAccessService.BUTTON_MAIN.equals(btn.getButtonType()))
                            .sorted(buttonOrder)
                            .forEach(btn -> children.add(buttonNodeMap.get(btn.getId())));

                    buttons.stream()
                            .filter(btn -> LowCodeAccessService.BUTTON_DETAIL.equals(btn.getButtonType()))
                            .sorted(java.util.Comparator
                                    .comparing((SysButton b) -> b.getDetailTableIndex() == null ? Integer.MAX_VALUE : b.getDetailTableIndex())
                                    .thenComparing(buttonOrder))
                            .forEach(btn -> children.add(buttonNodeMap.get(btn.getId())));

                    buttons.stream()
                            .filter(btn -> LowCodeAccessService.BUTTON_DIALOG.equals(btn.getButtonType()))
                            .sorted(java.util.Comparator
                                    .comparing((SysButton b) -> b.getDetailTableIndex() == null ? -1 : b.getDetailTableIndex())
                                    .thenComparing(buttonOrder))
                            .forEach(btn -> {
                                MenuTreeResponse dialogNode = buttonNodeMap.get(btn.getId());
                                MenuTreeResponse parentNode = btn.getParentButtonId() != null
                                        ? buttonNodeMap.get(btn.getParentButtonId()) : null;
                                if (parentNode != null && parentNode != dialogNode) {
                                    if (parentNode.getChildren() == null) {
                                        parentNode.setChildren(new ArrayList<>());
                                    }
                                    parentNode.getChildren().add(dialogNode);
                                } else {
                                    children.add(dialogNode);
                                }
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

    private com.fasterxml.jackson.databind.JsonNode parseI18nRoot(String i18nJson, Long menuId) {
        if (!StringUtils.hasText(i18nJson)) {
            return null;
        }
        try {
            return objectMapper.readTree(i18nJson);
        } catch (Exception e) {
            log.warn("Failed to parse i18nJson for menu: {}", menuId, e);
            return null;
        }
    }

    private String readLocaleText(com.fasterxml.jackson.databind.JsonNode localeMap, String locale) {
        if (localeMap == null || !localeMap.isObject()) {
            return null;
        }
        if (StringUtils.hasText(locale) && localeMap.has(locale)) {
            String text = localeMap.get(locale).asText();
            if (StringUtils.hasText(text)) {
                return text;
            }
        }
        if (localeMap.has("zh-CN")) {
            String text = localeMap.get("zh-CN").asText();
            if (StringUtils.hasText(text)) {
                return text;
            }
        }
        return null;
    }

    private com.fasterxml.jackson.databind.JsonNode findDetailTableI18nNode(
            com.fasterxml.jackson.databind.JsonNode detailTablesNode, Integer detailTableIndex) {
        if (detailTablesNode == null || detailTableIndex == null || !detailTablesNode.isObject()) {
            return null;
        }
        String prefixedKey = "detail_" + detailTableIndex;
        if (detailTablesNode.has(prefixedKey)) {
            return detailTablesNode.get(prefixedKey);
        }
        String plainKey = String.valueOf(detailTableIndex);
        if (detailTablesNode.has(plainKey)) {
            return detailTablesNode.get(plainKey);
        }
        return null;
    }

    private Map<String, String> buildDetailTableLabelMap(SysMenu menu,
                                                         List<SysButton> buttons,
                                                         com.fasterxml.jackson.databind.JsonNode i18nRoot,
                                                         String locale) {
        Map<String, String> labels = new HashMap<>();
        if (menu == null || !StringUtils.hasText(menu.getConfigJson())) {
            return labels;
        }
        MenuConfigDO config;
        try {
            config = objectMapper.readValue(menu.getConfigJson(), MenuConfigDO.class);
        } catch (Exception e) {
            log.warn("解析菜单配置以提取从表名称失败: menuId={}", menu.getId(), e);
            return labels;
        }
        if (config == null) {
            return labels;
        }
        if (config.getDetailTables() != null) {
            com.fasterxml.jackson.databind.JsonNode menuDetailI18n = i18nRoot == null ? null : i18nRoot.get("detailTables");
            for (int i = 0; i < config.getDetailTables().size(); i++) {
                DetailTableConfigDO detail = config.getDetailTables().get(i);
                if (detail == null) {
                    continue;
                }
                String label = resolveConfiguredDetailLabel(detail, findDetailTableI18nNode(menuDetailI18n, i), locale);
                if (StringUtils.hasText(label)) {
                    labels.put("menu:" + i, label);
                }
            }
        }
        collectDialogDetailTableLabels(config.getButtonList(), LowCodeAccessService.BUTTON_MAIN, null, null, 0,
                buttons, i18nRoot, locale, labels);
        if (config.getDetailTables() != null) {
            int detailCount = config.getDetailTables().size();
            for (int i = 0; i < detailCount; i++) {
                DetailTableConfigDO detail = config.getDetailTables().get(i);
                if (detail != null) {
                    collectDialogDetailTableLabels(detail.getButtonList(), LowCodeAccessService.BUTTON_DETAIL, null, i,
                            detailCount, buttons, i18nRoot, locale, labels);
                }
            }
        }
        return labels;
    }

    private void collectDialogDetailTableLabels(List<ButtonConfigDO> buttonConfigs,
                                                String buttonType,
                                                Long parentButtonId,
                                                Integer detailTableIndex,
                                                int detailTableCount,
                                                List<SysButton> buttons,
                                                com.fasterxml.jackson.databind.JsonNode i18nRoot,
                                                String locale,
                                                Map<String, String> labels) {
        if (buttonConfigs == null || buttonConfigs.isEmpty()) {
            return;
        }
        for (ButtonConfigDO buttonConfig : buttonConfigs) {
            if (buttonConfig == null || buttonConfig.getPageConfig() == null) {
                continue;
            }
            Long ownerButtonId = resolvePermissionTreeButtonId(
                    buttonConfig, buttonType, parentButtonId, detailTableIndex, detailTableCount, buttons);
            if (ownerButtonId == null) {
                continue;
            }
            String ownerCode = StringUtils.hasText(buttonConfig.getButtonCode())
                    ? buttonConfig.getButtonCode() : buttonConfig.getTypeCode();
            com.fasterxml.jackson.databind.JsonNode dialogDetailI18n = null;
            if (i18nRoot != null && StringUtils.hasText(ownerCode)) {
                dialogDetailI18n = i18nRoot.path("buttons").path(ownerCode).path("dialogConfig").path("detailTables");
            }
            ButtonPageConfigDO page = buttonConfig.getPageConfig();
            if (page.getDetailTables() != null) {
                int nestedCount = page.getDetailTables().size();
                for (int i = 0; i < nestedCount; i++) {
                    DetailTableConfigDO detail = page.getDetailTables().get(i);
                    if (detail == null) {
                        continue;
                    }
                    String label = resolveConfiguredDetailLabel(detail, findDetailTableI18nNode(dialogDetailI18n, i), locale);
                    if (StringUtils.hasText(label)) {
                        labels.put(ownerButtonId + ":" + i, label);
                    }
                    collectDialogDetailTableLabels(detail.getButtonList(), LowCodeAccessService.BUTTON_DIALOG,
                            ownerButtonId, i, nestedCount, buttons, i18nRoot, locale, labels);
                }
            }
            collectDialogDetailTableLabels(page.getButtonList(), LowCodeAccessService.BUTTON_DIALOG,
                    ownerButtonId, null, 0, buttons, i18nRoot, locale, labels);
        }
    }

    private Long resolvePermissionTreeButtonId(ButtonConfigDO buttonConfig,
                                               String buttonType,
                                               Long parentButtonId,
                                               Integer detailTableIndex,
                                               int detailTableCount,
                                               List<SysButton> buttons) {
        String buttonCode = StringUtils.hasText(buttonConfig.getButtonCode())
                ? buttonConfig.getButtonCode() : buttonConfig.getTypeCode();
        if (!StringUtils.hasText(buttonCode)) {
            return null;
        }
        if (buttonConfig.getId() != null) {
            for (SysButton candidate : buttons) {
                if (buttonConfig.getId().equals(candidate.getId())
                        && Objects.equals(buttonType, candidate.getButtonType())
                        && Objects.equals(parentButtonId, candidate.getParentButtonId())
                        && buttonCode.equals(candidate.getButtonCode())
                        && Objects.equals(detailTableIndex, candidate.getDetailTableIndex())) {
                    return candidate.getId();
                }
            }
        }
        List<SysButton> exact = buttons.stream()
                .filter(b -> Objects.equals(buttonType, b.getButtonType())
                        && Objects.equals(parentButtonId, b.getParentButtonId())
                        && buttonCode.equals(b.getButtonCode())
                        && Objects.equals(detailTableIndex, b.getDetailTableIndex()))
                .toList();
        if (exact.size() == 1) {
            return exact.get(0).getId();
        }
        if (detailTableIndex != null && detailTableCount <= 1 && LowCodeAccessService.BUTTON_DETAIL.equals(buttonType)) {
            List<SysButton> singleDetailLegacy = buttons.stream()
                    .filter(b -> LowCodeAccessService.BUTTON_DETAIL.equals(b.getButtonType())
                            && b.getParentButtonId() == null
                            && b.getDetailTableIndex() == null
                            && buttonCode.equals(b.getButtonCode()))
                    .toList();
            if (singleDetailLegacy.size() == 1) {
                return singleDetailLegacy.get(0).getId();
            }
        }
        return null;
    }

    private String resolveConfiguredDetailLabel(DetailTableConfigDO detail,
                                                com.fasterxml.jackson.databind.JsonNode detailI18nNode,
                                                String locale) {
        if (detailI18nNode != null && detailI18nNode.has("tableLabel")) {
            String localized = readLocaleText(detailI18nNode.get("tableLabel"), locale);
            if (StringUtils.hasText(localized)) {
                return localized.trim();
            }
        }
        return StringUtils.hasText(detail.getTableLabel()) ? detail.getTableLabel().trim() : null;
    }

    private String resolveDetailTableLabel(SysButton btn, Map<String, String> detailTableLabelMap) {
        if (btn == null || btn.getDetailTableIndex() == null || detailTableLabelMap == null || detailTableLabelMap.isEmpty()) {
            return null;
        }
        if (LowCodeAccessService.BUTTON_DIALOG.equals(btn.getButtonType()) && btn.getParentButtonId() != null) {
            return detailTableLabelMap.get(btn.getParentButtonId() + ":" + btn.getDetailTableIndex());
        }
        if (LowCodeAccessService.BUTTON_DETAIL.equals(btn.getButtonType())) {
            return detailTableLabelMap.get("menu:" + btn.getDetailTableIndex());
        }
        return null;
    }

    /**
     * 从数据库中的按钮记录获取本地化名称（按主表、从表、弹窗作用域读取对应 i18n，避免主表同名 buttonCode 覆盖从表或弹窗按钮）
     */
    private String getButtonLocalizedNameFromDb(SysButton button,
                                                Map<Long, SysButton> buttonEntityMap,
                                                com.fasterxml.jackson.databind.JsonNode i18nRoot,
                                                String locale) {
        if (i18nRoot != null && StringUtils.hasText(button.getButtonCode())) {
            com.fasterxml.jackson.databind.JsonNode buttonI18n = null;
            if (LowCodeAccessService.BUTTON_MAIN.equals(button.getButtonType())) {
                buttonI18n = i18nRoot.path("buttons").path(button.getButtonCode());
            } else if (LowCodeAccessService.BUTTON_DETAIL.equals(button.getButtonType())) {
                com.fasterxml.jackson.databind.JsonNode detailNode = findDetailTableI18nNode(
                        i18nRoot.get("detailTables"), button.getDetailTableIndex());
                if (detailNode != null) {
                    buttonI18n = detailNode.path("buttons").path(button.getButtonCode());
                }
            } else if (LowCodeAccessService.BUTTON_DIALOG.equals(button.getButtonType()) && button.getParentButtonId() != null) {
                SysButton parent = buttonEntityMap.get(button.getParentButtonId());
                if (parent != null && StringUtils.hasText(parent.getButtonCode())) {
                    com.fasterxml.jackson.databind.JsonNode dialogConfigNode =
                            i18nRoot.path("buttons").path(parent.getButtonCode()).path("dialogConfig");
                    if (button.getDetailTableIndex() != null) {
                        com.fasterxml.jackson.databind.JsonNode detailNode = findDetailTableI18nNode(
                                dialogConfigNode.get("detailTables"), button.getDetailTableIndex());
                        if (detailNode != null) {
                            buttonI18n = detailNode.path("buttons").path(button.getButtonCode());
                        }
                    } else {
                        buttonI18n = dialogConfigNode.path("buttons").path(button.getButtonCode());
                    }
                }
            }
            if (buttonI18n != null && buttonI18n.has("label")) {
                String localized = readLocaleText(buttonI18n.get("label"), locale);
                if (StringUtils.hasText(localized)) {
                    return localized;
                }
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
     * 查看已改为双击行打开详情，配置里残留的查看按钮不再下发。
     */
    private void omitViewButtons(MenuConfigDO config) {
        if (config == null) {
            return;
        }
        omitViewButtons(config.getButtonList());
        if (config.getDetailTables() == null) {
            return;
        }
        for (DetailTableConfigDO table : config.getDetailTables()) {
            omitViewButtons(table.getButtonList());
        }
    }

    private void omitViewButtons(List<ButtonConfigDO> buttons) {
        if (buttons == null || buttons.isEmpty()) {
            return;
        }
        buttons.removeIf(button -> button != null && "ButtonType_ViewButton".equals(button.getTypeCode()));
        for (ButtonConfigDO button : buttons) {
            ButtonPageConfigDO page = button.getPageConfig();
            if (page == null) {
                continue;
            }
            omitViewButtons(page.getButtonList());
            if (page.getDetailTables() == null) {
                continue;
            }
            for (DetailTableConfigDO table : page.getDetailTables()) {
                omitViewButtons(table.getButtonList());
            }
        }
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
                .revision(MenuRevision.of(menu))
                .id(menu.getId())
                .pageName(localizedName) // 使用本地化后的名称
                .icon(menu.getIcon())
                .typeCode(menu.getTypeCode())
                .menuPositionCode(menu.getMenuPositionCode())
                .sortNumber(menu.getSortNumber())
                .parentId(menu.getParentId())
                .menuCode(menu.getMenuCode())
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
                .revision(MenuRevision.of(menu))
                .id(menu.getId())
                .pageName(menu.getPageName()) // 直接使用 pageName，不进行多语言转换
                .icon(menu.getIcon())
                .typeCode(menu.getTypeCode())
                .menuPositionCode(menu.getMenuPositionCode())
                .sortNumber(menu.getSortNumber())
                .parentId(menu.getParentId())
                .menuCode(menu.getMenuCode())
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

    /** 管理树只返回导航字段和 revision，SQL、配置和多语言按需加载。 */
    private MenuResponse buildManagementTreeNode(SysMenu menu) {
        return MenuResponse.builder()
                .revision(MenuRevision.of(menu))
                .id(menu.getId())
                .pageName(menu.getPageName())
                .icon(menu.getIcon())
                .typeCode(menu.getTypeCode())
                .menuPositionCode(menu.getMenuPositionCode())
                .sortNumber(menu.getSortNumber())
                .parentId(menu.getParentId())
                .menuCode(menu.getMenuCode())
                .url(menu.getUrl())
                .linkType(menu.getLinkType())
                .tableName(menu.getTableName())
                .pageType(menu.getPageType())
                .status(menu.getStatus())
                .createBy(menu.getCreateBy())
                .remark(menu.getRemark())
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
    @CacheEvict(value = {"menuConfig", "i18nConfig"}, key = "#menuId")
    public String saveI18nConfig(Long menuId, java.util.Map<String, Object> i18nConfig, String revision) {
        lowCodeAccessService.requireMenuDesigner();
        SysMenu menu = checkRevision(menuId, revision);
        archiveMenuConfig(menu, "多语言发布前自动归档");
        try {
            String i18nJson = objectMapper.writeValueAsString(i18nConfig);
            menu.setI18nJson(i18nJson);
            menuMapper.updateById(menu);
            log.info("保存菜单多语言配置成功: menuId={}", menuId);
            return MenuRevision.of(menuMapper.selectById(menuId));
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
     * 同步菜单按钮到按钮权限表（按作用域就地 upsert，保留既有 fts_sys_button.id，避免破坏 fts_sys_role_button 授权；
     * 同时记录 parent_button_id 与 detail_table_index，隔离多个弹窗/弹窗从表的同名 buttonCode）。
     * @param menuId 菜单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncMenuButtons(Long menuId) {
        syncMenuButtonsInternal(menuId, null);
    }

    private String syncMenuButtonsInternal(Long menuId, String previousConfigJson) {
        return new MenuButtonPublisher(menuMapper, buttonMapper, jdbcTemplate, objectMapper, lowCodeAccessService)
                .publish(menuId, previousConfigJson);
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
        menuConfig.setMenuCode(menu.getMenuCode());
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
        acquireExportSlot();
        try {
            return readExportData(request);
        } finally {
            releaseExportSlot();
        }
    }

    private com.fasterxml.jackson.databind.JsonNode exportI18n(SysMenu menu, String parent, Integer index) {
        if (!StringUtils.hasText(menu.getI18nJson())) return null;
        try {
            var root = objectMapper.readTree(menu.getI18nJson());
            if (StringUtils.hasText(parent)) root = root.path("buttons").path(parent).path("dialogConfig");
            return index == null ? root : root.path("detailTables").path(index.toString());
        } catch (JsonProcessingException e) {
            log.warn("Failed to parse i18nJson for menu: {}", menu.getId(), e);
            return null;
        }
    }

    private DataExportResponse readExportData(DataExportRequest request) {
        SysMenu menu = lowCodeAccessService.requireMenu(request.getMenuId());
        if (org.slf4j.MDC.get("traceId") != null) {
            org.slf4j.MDC.put("menuCode", menu.getMenuCode());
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

            // 主表主键仅用于主从联导时按主行查从表；导出 SQL 排序与选中过滤主键由 prepareExportBound 按导出作用域独立判定
            String primaryKeyField = resolveScopePrimaryKey(
                    config == null ? null : lowCodeAccessService.columnsForScope(config, request.getParentButtonCode(), null));
            if (!StringUtils.hasText(primaryKeyField)) {
                primaryKeyField = "id";
            }

            DynamicSqlBinder.BoundQuery exportBound = prepareExportBound(
                    menu, config, request.getExportSql(), request.getButtonCode(), request.getParentButtonCode(),
                    request.getDetailTableIndex(), request.getExportMode(), request.getSelectedIds(),
                    request.getParams(), request.getSortField(), request.getSortOrder(), request.getParentData());
            List<DetailTableConfigDO> detailTablesToExport = new MenuExportPlanner(lowCodeAccessService)
                    .prepare(menu, config, request.getButtonCode(), request.getParentButtonCode(),
                            request.getDetailTableIndex(), request.getIncludeDetailTables());

            String finalMasterSql = exportBound.getSql();

            int limit = Math.max(1, maxSyncRows);
            String overflow = "同步导出主从合计最多 " + limit + " 行，请使用全部数据 Excel 导出或缩小范围";
            long rows = limit + 1L;
            long offset = 0;
            if ("current".equals(request.getExportMode())) {
                int[] page = DynamicPageQuery.normalizePage(request.getPageNum(), request.getPageSize());
                rows = Math.min(rows, page[1]);
                offset = (page[0] - 1L) * page[1];
            }
            Map<String, Object> params = new LinkedHashMap<>(exportBound.getParams());
            params.put("_exportRows", rows);
            params.put("_exportOffset", offset);
            List<Map<String, Object>> masterData = namedJdbc().queryForList(
                    finalMasterSql + " LIMIT :_exportRows OFFSET :_exportOffset", params);
            if (masterData.size() > limit) throw new BusinessException(overflow);
            int[] remaining = {limit - masterData.size()};
            response.setMasterData(masterData);
            response.setMasterTableName(menu.getPageName());

            var i18nRoot = exportI18n(menu, request.getParentButtonCode(), request.getDetailTableIndex());
            if (config != null && config.getColumnList() != null) {

                List<Map<String, Object>> masterColumns = new java.util.ArrayList<>();
                for (ColumnConfigDO column : config.getColumnList()) {
                    Map<String, Object> colMap = new java.util.HashMap<>();
                    colMap.put("field", column.getField());

                    colMap.put("label", MenuExportPlanner.columnLabel(column, i18nRoot, null));
                    colMap.put("controlTypeCode", column.getControlTypeCode());
                    colMap.put("width", column.getWidth());
                    masterColumns.add(colMap);
                }
                response.setMasterColumns(masterColumns);
            }

            // 处理从表数据
            if (!detailTablesToExport.isEmpty()) {

                List<com.example.wms.modules.system.dto.DataExportResponse.DetailTableData> detailTablesData =
                    new java.util.ArrayList<>();

                // 普通导出按主键分组，重复主键只保留一份明细。
                Map<String, Map<String, Object>> uniqueMasters = new LinkedHashMap<>();
                for (var row : masterData) {
                    Object key = row.get(primaryKeyField);
                    if (key != null) uniqueMasters.put(String.valueOf(key), row);
                }

                for (int detailTableIndex = 0; detailTableIndex < detailTablesToExport.size(); detailTableIndex++) {
                    DetailTableConfigDO detailTable = detailTablesToExport.get(detailTableIndex);
                    if (detailTable == null) {
                        continue;
                    }
                    com.example.wms.modules.system.dto.DataExportResponse.DetailTableData detailData =
                        new com.example.wms.modules.system.dto.DataExportResponse.DetailTableData();
                    detailData.setTableName(detailTable.getTableName());
                    detailData.setDisplayName(detailTable.getTableLabel() != null ? detailTable.getTableLabel() : detailTable.getTableName());

                    // 按主表记录分组查询从表数据
                    Map<String, List<Map<String, Object>>> groupedData = new java.util.LinkedHashMap<>();
                    var detailQuery = ExportDetailQuery.prepare(namedJdbc(), detailTable);
                    detailQuery.forEachRow(uniqueMasters.values(), primaryKeyField, () -> remaining[0], (key, row) -> {
                        if (--remaining[0] < 0) throw new BusinessException(overflow);
                        groupedData.computeIfAbsent(key, ignored -> new ArrayList<>()).add(row);
                    });

                    detailData.setData(groupedData);

                    // 设置从表列配置（带i18n支持）
                    if (detailTable.getColumnList() != null) {
                        List<Map<String, Object>> detailColumns = new java.util.ArrayList<>();
                        for (ColumnConfigDO column : detailTable.getColumnList()) {
                            Map<String, Object> colMap = new java.util.HashMap<>();
                            colMap.put("field", column.getField());
                            colMap.put("label", MenuExportPlanner.columnLabel(column, i18nRoot, detailTableIndex));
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

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("页面数据导出失败: menuId={}", request.getMenuId(), e);
            throw new BusinessException("页面数据导出失败");
        }

        return response;
    }

    /**
     * 导入菜单配置
     * @param request 导入请求
     * @return 导入响应
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = {"menuConfig", "i18nConfig"}, allEntries = true)
    public com.example.wms.modules.system.dto.MenuImportResponse importMenuConfig(
            com.example.wms.modules.system.dto.MenuImportRequest request) {
        lowCodeAccessService.requireMenuDesigner();
        com.example.wms.modules.system.dto.MenuExportData exportData = request.getConfig();
        com.example.wms.modules.system.dto.MenuExportData.MenuConfigExport menuConfig = exportData.getMenu();

        // 验证配置
        new MenuImportValidator(objectMapper).validateImportConfig(menuConfig);

        if (request.isPreviewOnly() && !"overwrite".equals(request.getMode())) throw new BusinessException("仅覆盖模式支持差异预览");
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
        newMenu.setMenuCode(resolveMenuCode(menuConfig.getMenuCode(), null, menuConfig.getPageName()));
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

        // 自动同步按钮权限（失败时触发整个导入事务回滚）
        syncMenuButtonsInternal(newMenu.getId(), null);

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
        SysMenu existingMenu = checkRevision(menuId, request.getRevision());

        menuConfig.setMenuCode(resolveMenuCode(menuConfig.getMenuCode(), existingMenu, menuConfig.getPageName()));
        // 计算差异
        java.util.Map<String, com.example.wms.modules.system.dto.MenuImportResponse.ConfigDiff> diffs =
            new MenuImportValidator(objectMapper).calculateConfigDiff(existingMenu, menuConfig);

        if (request.isPreviewOnly()) {
            MenuImportResponse preview = new MenuImportResponse();
            preview.setMenuId(menuId);
            preview.setPageName(menuConfig.getPageName());
            preview.setDiffs(diffs);
            return preview;
        }
        archiveMenuConfig(existingMenu, "导入配置前自动归档");

        // 更新配置
        SysMenu updateMenu = new SysMenu();
        updateMenu.setId(menuId);
        updateMenu.setPageName(menuConfig.getPageName());
        updateMenu.setIcon(menuConfig.getIcon());
        updateMenu.setTypeCode(menuConfig.getTypeCode());
        updateMenu.setMenuPositionCode(menuConfig.getMenuPositionCode());
        updateMenu.setSortNumber(menuConfig.getSortNumber());
        updateMenu.setMenuCode(menuConfig.getMenuCode());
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

        // 自动同步按钮权限（失败时触发整个覆盖导入事务回滚）
        syncMenuButtonsInternal(menuId, existingMenu.getConfigJson());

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
     * 大数据量同步导出（使用 SXSSFWorkbook 流式写入）
     * @param request 导出请求
     * @param response HTTP响应
     */
    public void exportLargeData(com.example.wms.modules.system.dto.LargeDataExportRequest request,
                                 jakarta.servlet.http.HttpServletResponse response) throws java.io.IOException {
        acquireExportSlot();
        try {
            WorkbookPlan plan = planWorkbook(request);
            // 设置响应头
            String fileName = java.net.URLEncoder.encode(plan.menu().getPageName() + "_" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + ".xlsx", "UTF-8");
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + fileName);

            writeWorkbook(plan, response.getOutputStream(), count -> {});
        } finally {
            releaseExportSlot();
        }
    }

    record WorkbookPlan(SysMenu menu, MenuConfigDO config, com.fasterxml.jackson.databind.JsonNode i18nRoot,
                        List<DetailTableConfigDO> details, String primaryKey, String sql, Map<String, Object> params) {}

    void writeWorkbook(WorkbookPlan plan, java.io.OutputStream stream, java.util.function.IntConsumer progress)
            throws java.io.IOException {
        new MenuWorkbookWriter(namedJdbc()).write(plan.menu(), plan.config(), plan.i18nRoot(), plan.details(),
                plan.primaryKey(), plan.sql(), plan.params(), stream, progress);
    }

    WorkbookPlan planWorkbook(LargeDataExportRequest request) {
        SysMenu menu = lowCodeAccessService.requireMenu(parseMenuId(request.getMenuId()));

        try {
            // 解析菜单配置
            MenuConfigDO config = null;
            if (StringUtils.hasText(menu.getConfigJson())) {
                config = objectMapper.readValue(menu.getConfigJson(), MenuConfigDO.class);
            }

            var i18nRoot = exportI18n(menu, request.getParentButtonCode(), request.getDetailTableIndex());

            // 主表主键仅用于主从联导时按主行查从表；导出 SQL 排序与选中过滤主键由 prepareExportBound 按导出作用域独立判定
            String primaryKeyField = resolveScopePrimaryKey(
                    config == null ? null : lowCodeAccessService.columnsForScope(config, request.getParentButtonCode(), null));
            if (!StringUtils.hasText(primaryKeyField)) {
                primaryKeyField = "id";
            }

            DynamicSqlBinder.BoundQuery exportBound = prepareExportBound(
                    menu, config, request.getExportSql(), request.getButtonCode(), request.getParentButtonCode(),
                    request.getDetailTableIndex(), request.getExportMode(), request.getSelectedIds(),
                    request.getParams(), request.getSortField(), request.getSortOrder(), request.getParentData());
            List<DetailTableConfigDO> detailTablesToExport = new MenuExportPlanner(lowCodeAccessService)
                    .prepare(menu, config, request.getButtonCode(), request.getParentButtonCode(),
                            request.getDetailTableIndex(), request.getIncludeDetailTables());

            String finalMasterSql = exportBound.getSql();
            Map<String, Object> exportParams = exportBound.getParams();

            return new WorkbookPlan(menu, config, i18nRoot, detailTablesToExport, primaryKeyField,
                    finalMasterSql, exportParams);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("导出大数据失败: menuId={}", request.getMenuId(), e);
            throw new BusinessException("导出失败");
        }
    }

    /**
     * 获取树形数据
     * 用于树表关联页面的左侧树数据获取
     * @param request 树数据请求
     * @return 树形数据列表
     */
    public List<TreeDataResponse> getTreeData(TreeDataRequest request) {
        rejectClientSql(null, request.getParams());
        SysMenu menu = lowCodeAccessService.requireMenu(request.getMenuId());
        if (org.slf4j.MDC.get("traceId") != null) {
            org.slf4j.MDC.put("menuCode", menu.getMenuCode());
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

        String sql = menu.getSqlText();
        if (!StringUtils.hasText(sql)) {
            throw new BusinessException("树SQL配置为空");
        }
        SqlSafetyValidator.assertReadSelect(sql, true);
        DynamicSqlBinder.BoundQuery bound = dynamicSqlBinder.bindSelect(
                DerivedTableSql.wrapAsDerivedTable(sql), request.getParams(), config.getColumnList());
        List<Map<String, Object>> rawData = namedJdbc().queryForList(bound.getSql(), bound.getParams());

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

    private static final Pattern DATA_SOURCE_PARAM_PATTERN = Pattern.compile("#\\{([A-Za-z_][A-Za-z0-9_]*)}");

    record BoundDataSourceSql(String sql, List<Object> parameters) {}

    static BoundDataSourceSql bindDataSourceParameters(String sql, Map<String, Object> parentData) {
        if (sql == null || !sql.contains("#{")) {
            return new BoundDataSourceSql(sql, Collections.emptyList());
        }
        StringBuilder out = new StringBuilder(sql.length());
        List<Object> params = new ArrayList<>();
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inBacktick = false;
        int len = sql.length();
        for (int i = 0; i < len; i++) {
            char c = sql.charAt(i);
            char next = i + 1 < len ? sql.charAt(i + 1) : '\0';
            if (c == '\'' && !inDouble && !inBacktick) {
                if (inSingle && next == '\'') {
                    out.append(c).append(next);
                    i++;
                    continue;
                }
                inSingle = !inSingle;
                out.append(c);
                continue;
            }
            if (c == '"' && !inSingle && !inBacktick) {
                if (inDouble && next == '"') {
                    out.append(c).append(next);
                    i++;
                    continue;
                }
                inDouble = !inDouble;
                out.append(c);
                continue;
            }
            if (c == '`' && !inSingle && !inDouble) {
                inBacktick = !inBacktick;
                out.append(c);
                continue;
            }
            if (!inSingle && !inDouble && !inBacktick && c == '#' && next == '{') {
                Matcher matcher = DATA_SOURCE_PARAM_PATTERN.matcher(sql);
                if (matcher.find(i) && matcher.start() == i) {
                    String paramName = matcher.group(1);
                    out.append('?');
                    params.add(resolveCaseInsensitiveParam(parentData, paramName));
                    i = matcher.end() - 1;
                    continue;
                }
            }
            out.append(c);
        }
        return new BoundDataSourceSql(out.toString(), params);
    }

    private static Object resolveCaseInsensitiveParam(Map<String, Object> source, String paramName) {
        if (source == null || source.isEmpty() || paramName == null) {
            return null;
        }
        if (source.containsKey(paramName)) {
            return source.get(paramName);
        }
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(paramName)) {
                return entry.getValue();
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> extractParentDataMap(Map<String, Object> body) {
        if (body == null) {
            return Collections.emptyMap();
        }
        Object raw = body.get("parentData");
        if (raw instanceof Map<?, ?> rawMap) {
            Map<String, Object> result = new HashMap<>();
            for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
                if (entry.getKey() != null) {
                    result.put(String.valueOf(entry.getKey()), entry.getValue());
                }
            }
            return result;
        }
        return Collections.emptyMap();
    }

    public List<Map<String, Object>> queryDataSource(Map<String, Object> body) {
        Map<String, Object> parentData = extractParentDataMap(body);
        if (body != null && Boolean.TRUE.equals(body.get("preview"))) {
            lowCodeAccessService.requireMenuDesigner();
            Object sqlValue = body.get("sql");
            return executeDataSourceSelect(sqlValue == null ? null : String.valueOf(sqlValue), false, 200, parentData);
        }
        if (body != null && body.get("sql") != null && StringUtils.hasText(String.valueOf(body.get("sql")))) {
            throw new BusinessException("不允许在请求中指定SQL");
        }
        Long menuId = parseMenuId(body == null ? null : body.get("menuId"));
        String columnField = body == null || body.get("columnField") == null ? null : String.valueOf(body.get("columnField"));
        String buttonCode = body == null || body.get("buttonCode") == null ? null : String.valueOf(body.get("buttonCode"));
        if (!StringUtils.hasText(buttonCode)) {
            buttonCode = null;
        }
        Integer detailIndex = toInteger(body == null ? null : body.get("detailTableIndex"));
        String parentButtonCode = body == null || body.get("parentButtonCode") == null
                ? null : String.valueOf(body.get("parentButtonCode"));
        if (!StringUtils.hasText(parentButtonCode)) {
            parentButtonCode = null;
        }
        SysMenu menu = lowCodeAccessService.requireMenu(menuId);
        MenuConfigDO config = lowCodeAccessService.readConfig(menu);
        ColumnConfigDO column = lowCodeAccessService.requireDataSourceColumn(
                menu, config, columnField, detailIndex, parentButtonCode, buttonCode);
        String sql = LowCodeAccessService.extractSqlDataSource(column.getDataSource());
        if (!StringUtils.hasText(sql)) {
            throw new BusinessException("列数据源不是SQL");
        }
        boolean treeSelect = "ControlType_TreeSelect".equals(column.getControlTypeCode())
                || "ControlType_MultiTreeSelect".equals(column.getControlTypeCode());
        return executeDataSourceSelect(sql, true, treeSelect ? 1000 : 200, parentData);
    }

    private List<Map<String, Object>> executeDataSourceSelect(String sql, boolean allowUnion, int maxRows,
                                                              Map<String, Object> parentData) {
        if (allowUnion) {
            SqlSafetyValidator.assertSavedMenuSelect(sql);
        } else {
            SqlSafetyValidator.assertSingleReadSelect(sql);
        }
        BoundDataSourceSql bound = bindDataSourceParameters(sql, parentData);
        try {
            List<Map<String, Object>> results = jdbcTemplate.execute((Connection conn) -> {
                try (PreparedStatement ps = conn.prepareStatement(bound.sql())) {
                    ps.setQueryTimeout(5);
                    ps.setMaxRows(maxRows + 1);
                    for (int i = 0; i < bound.parameters().size(); i++) {
                        ps.setObject(i + 1, bound.parameters().get(i));
                    }
                    try (java.sql.ResultSet rs = ps.executeQuery()) {
                        List<Map<String, Object>> rows = new ArrayList<>();
                        java.sql.ResultSetMetaData meta = rs.getMetaData();
                        int count = meta.getColumnCount();
                        while (rs.next()) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            for (int i = 1; i <= count; i++) {
                                String label = meta.getColumnLabel(i);
                                row.put(label, rs.getObject(i));
                            }
                            rows.add(row);
                        }
                        return rows;
                    }
                }
            });
            if (results != null && results.size() > maxRows) {
                throw new BusinessException("数据源结果超过" + maxRows + "行");
            }
            List<Map<String, Object>> formattedResults = new ArrayList<>();
            if (results == null) {
                return formattedResults;
            }
            for (Map<String, Object> row : results) {
                Map<String, Object> formattedRow = new HashMap<>();
                Object value = findColumnValue(row, "value");
                Object label = findColumnValue(row, "label");
                if (value == null && !row.isEmpty()) {
                    List<String> keys = new ArrayList<>(row.keySet());
                    value = row.get(keys.get(0));
                    label = keys.size() > 1 ? row.get(keys.get(1)) : value;
                }
                if (value == null) {
                    continue;
                }
                formattedRow.put("value", value);
                formattedRow.put("label", label != null ? label : value);
                Object parentValue = findColumnValue(row, "parentvalue", "parent_value", "parentid", "parent_id", "pid");
                if (parentValue != null) {
                    formattedRow.put("parentValue", parentValue);
                }
                Object disabled = findColumnValue(row, "disabled");
                if (disabled != null) {
                    formattedRow.put("disabled", toBooleanFlag(disabled));
                }
                formattedResults.add(formattedRow);
            }
            return formattedResults;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("执行数据源查询失败", e);
            throw new BusinessException("执行数据源查询失败");
        }
    }

    private Object findColumnValue(Map<String, Object> row, String... candidateNames) {
        for (String candidate : candidateNames) {
            if (row.containsKey(candidate)) {
                return row.get(candidate);
            }
        }
        for (String candidate : candidateNames) {
            for (Map.Entry<String, Object> entry : row.entrySet()) {
                if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(candidate)) {
                    return entry.getValue();
                }
            }
        }
        return null;
    }

    private boolean toBooleanFlag(Object value) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof Number n) {
            return n.intValue() != 0;
        }
        String text = String.valueOf(value).trim();
        return "1".equals(text) || "true".equalsIgnoreCase(text);
    }

    DynamicSqlBinder.BoundQuery prepareExportBound(SysMenu menu, MenuConfigDO config, String exportSql,
                                                   String buttonCode, String parentButtonCode,
                                                   Integer detailTableIndex, String exportMode,
                                                   List<?> selectedIds, Map<String, Object> params,
                                                   String sortField, String sortOrder) {
        return prepareExportBound(menu, config, exportSql, buttonCode, parentButtonCode, detailTableIndex,
                exportMode, selectedIds, params, sortField, sortOrder, null);
    }

    DynamicSqlBinder.BoundQuery prepareExportBound(SysMenu menu, MenuConfigDO config, String exportSql,
                                                   String buttonCode, String parentButtonCode,
                                                   Integer detailTableIndex, String exportMode,
                                                   List<?> selectedIds, Map<String, Object> params,
                                                   String sortField, String sortOrder, Map<String, Object> parentData) {
        rejectClientSql(exportSql, params);
        lowCodeAccessService.requireExportPermission(menu, buttonCode, parentButtonCode, detailTableIndex);
        String rawSql;
        List<ColumnConfigDO> columns;
        // 普通导出复用已授权作用域的查询，独立报表优先使用按钮 SQL。
        ButtonConfigDO button = StringUtils.hasText(buttonCode)
                ? lowCodeAccessService.requireButton(menu, buttonCode, parentButtonCode, detailTableIndex) : null;
        if (button != null && StringUtils.hasText(button.getSqlText())) {
            rawSql = button.getSqlText();
            columns = config == null ? List.of() : lowCodeAccessService.columnsForScope(config, parentButtonCode, detailTableIndex);
        } else if (StringUtils.hasText(parentButtonCode) || detailTableIndex != null) {
            if (config == null) {
                throw new BusinessException("菜单配置为空");
            }
            if (detailTableIndex != null) {
                DetailTableConfigDO detail = lowCodeAccessService.detailTableForScope(config, parentButtonCode, detailTableIndex);
                rawSql = detail.getSqlText();
                columns = detail.getColumnList() == null ? List.of() : detail.getColumnList();
            } else {
                ButtonConfigDO parent = lowCodeAccessService.findDialogOwner(config, parentButtonCode);
                ButtonPageConfigDO page = parent.getPageConfig();
                if (page == null) {
                    throw new BusinessException("弹窗页面未配置");
                }
                rawSql = page.getSqlText();
                columns = page.getColumnList() == null ? List.of() : page.getColumnList();
            }
        } else {
            rawSql = menu.getSqlText();
            columns = config == null || config.getColumnList() == null ? List.of() : config.getColumnList();
        }
        if (!StringUtils.hasText(rawSql)) {
            throw new BusinessException("菜单SQL配置为空");
        }
        SqlSafetyValidator.assertReadSelect(rawSql, true);
        Map<String, Object> relations = new LinkedHashMap<>();
        if (detailTableIndex != null && parentData != null) {
            var detail = lowCodeAccessService.detailTableForScope(config, parentButtonCode, detailTableIndex);
            if (detail.getDataMapping() == null || detail.getDataMapping().isEmpty()) {
                throw new BusinessException("请先配置从表关联字段");
            }
            params = params == null ? new LinkedHashMap<>() : new LinkedHashMap<>(params);
            for (var mapping : detail.getDataMapping()) {
                Object value = parentData.get(mapping.getSourceField());
                String target = mapping.getTargetField();
                if (value == null || "".equals(value) || !StringUtils.hasText(target)) {
                    throw new BusinessException("从表关联字段不完整");
                }
                // 独立报表可能在内层直接绑定关联参数，普通列表则在外层按关联列精确过滤。
                if (rawSql.contains("#{" + target + "}")) {
                    params.put(target, value);
                } else {
                    relations.put(target, value);
                }
            }
        }
        DynamicSqlBinder.BoundQuery bound = dynamicSqlBinder.bindSelect(DerivedTableSql.wrapAsDerivedTable(rawSql), params, columns);
        if (!relations.isEmpty()) bound = dynamicSqlBinder.appendEqualities(bound, relations);
        String scopePrimaryKey = resolveScopePrimaryKey(columns);
        if ("selected".equals(exportMode)) {
            if (selectedIds == null || selectedIds.isEmpty()) throw new BusinessException("请选择导出数据");
            if (!StringUtils.hasText(scopePrimaryKey)) {
                throw new BusinessException("当前导出范围未配置可用主键列");
            }
            DynamicSqlBinder.assertColumn(scopePrimaryKey, columns);
            assertNumericIds(selectedIds, columns, scopePrimaryKey);
            Map<String, Object> boundParams = new LinkedHashMap<>(bound.getParams());
            boundParams.put("_selectedIds", selectedIds);
            bound = new DynamicSqlBinder.BoundQuery(
                    DynamicSqlBinder.appendWhere(bound.getSql(), scopePrimaryKey + " IN (:_selectedIds)"),
                    boundParams);
        }
        if (StringUtils.hasText(sortField)) {
            bound = dynamicSqlBinder.appendOrderBy(bound, sortField, sortOrder, columns);
        } else if (StringUtils.hasText(scopePrimaryKey) && hasColumn(columns, scopePrimaryKey)) {
            bound = new DynamicSqlBinder.BoundQuery(bound.getSql() + " ORDER BY " + scopePrimaryKey + " DESC", bound.getParams());
        }
        return bound;
    }

    // 只修改本次导出的配置副本。筛选、排序和选中行仍使用原页面字段。
    String resolveScopePrimaryKey(List<ColumnConfigDO> columns) {
        if (columns == null || columns.isEmpty()) {
            return null;
        }
        for (ColumnConfigDO column : columns) {
            if (column != null
                    && Boolean.TRUE.equals(column.getIsPrimaryKey())
                    && StringUtils.hasText(column.getField())
                    && DynamicSqlBinder.IDENTIFIER.matcher(column.getField()).matches()) {
                return column.getField();
            }
        }
        for (ColumnConfigDO column : columns) {
            if (column != null && "id".equals(column.getField())) {
                return "id";
            }
        }
        return null;
    }

    private boolean hasColumn(List<ColumnConfigDO> columns, String field) {
        if (columns == null || !StringUtils.hasText(field)) {
            return false;
        }
        for (ColumnConfigDO column : columns) {
            if (column != null && field.equals(column.getField())) {
                return true;
            }
        }
        return false;
    }

    private void assertNumericIds(List<?> selectedIds, List<ColumnConfigDO> columns, String primaryKeyField) {
        ColumnConfigDO primary = null;
        if (columns != null) {
            for (ColumnConfigDO column : columns) {
                if (column != null && primaryKeyField.equals(column.getField())) {
                    primary = column;
                    break;
                }
            }
        }
        if (primary == null || primary.getControlTypeCode() == null) {
            return;
        }
        String type = primary.getControlTypeCode().toLowerCase();
        boolean numeric = type.contains("number") || type.contains("int") || type.contains("decimal") || type.contains("long");
        if (!numeric) {
            return;
        }
        for (Object id : selectedIds) {
            if (id == null || !String.valueOf(id).matches("^[0-9]+$")) {
                throw new BusinessException("选中主键格式不正确");
            }
        }
    }

    private Long parseMenuId(Object menuId) {
        if (menuId == null) {
            throw new BusinessException("菜单不存在");
        }
        if (menuId instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.valueOf(String.valueOf(menuId));
        } catch (NumberFormatException ex) {
            throw new BusinessException("菜单不存在");
        }
    }

    private Integer toInteger(Object value) {
        if (value == null || !StringUtils.hasText(String.valueOf(value))) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.valueOf(String.valueOf(value));
        } catch (NumberFormatException ex) {
            throw new BusinessException("从表索引超出范围");
        }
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
        // 包装形态（wrapAsDerivedTable 产物）下，外层无 WHERE，
        // 但 contains 会误命中 derived table 内层的 WHERE，强制按"无 WHERE"处理，走末尾拼接 WHERE 分支
        boolean hasWhere = upperSql.startsWith("SELECT * FROM (") ? false : upperSql.contains(" WHERE ");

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


}
