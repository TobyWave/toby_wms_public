package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wms.entity.SysButton;
import com.example.wms.entity.SysMenu;
import com.example.wms.entity.SysRoleButton;
import com.example.wms.entity.SysUserRole;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.config.ButtonConfigDO;
import com.example.wms.modules.system.dto.config.ButtonPageConfigDO;
import com.example.wms.modules.system.dto.config.ColumnConfigDO;
import com.example.wms.modules.system.dto.config.DetailTableConfigDO;
import com.example.wms.modules.system.dto.config.MenuConfigDO;
import com.example.wms.modules.system.mapper.ButtonMapper;
import com.example.wms.modules.system.mapper.MenuMapper;
import com.example.wms.modules.system.mapper.RoleButtonMapper;
import com.example.wms.modules.system.mapper.UserRoleMapper;
import com.example.wms.security.LoginUser;
import com.example.wms.utils.SqlTableIdentifier;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 低代码运行时鉴权。按钮必须已经同步到 fts_sys_button，并经过 fts_sys_role_button。
 * 系统管理按对应菜单授权，保留原有管理员权限。
 */
@Service
public class LowCodeAccessService {

    public static final String BUTTON_MAIN = "main";
    public static final String BUTTON_DETAIL = "detail";
    public static final String BUTTON_DIALOG = "dialog";
    public static final String DETAIL_SCOPE_PREFIX = "__detail_scope__:";

    private final MenuMapper menuMapper;
    private final ButtonMapper buttonMapper;
    private final UserRoleMapper userRoleMapper;
    private final RoleButtonMapper roleButtonMapper;
    private final ObjectMapper objectMapper;

    public LowCodeAccessService(MenuMapper menuMapper,
                                ButtonMapper buttonMapper,
                                UserRoleMapper userRoleMapper,
                                RoleButtonMapper roleButtonMapper,
                                ObjectMapper objectMapper) {
        this.menuMapper = menuMapper;
        this.buttonMapper = buttonMapper;
        this.userRoleMapper = userRoleMapper;
        this.roleButtonMapper = roleButtonMapper;
        this.objectMapper = objectMapper;
    }

    /**
     * 计算从表列表中每个从表的稳定、唯一身份标识（基于 detailKey 或 tableName）。
     * 若某从表未配置稳定标识，或与同列表内其他从表冲突（不唯一），则对应位置返回 null。
     */
    public static List<String> computeDetailIdentities(List<DetailTableConfigDO> detailTables) {
        if (detailTables == null || detailTables.isEmpty()) {
            return List.of();
        }
        List<String> raw = new ArrayList<>(detailTables.size());
        List<String> countKeys = new ArrayList<>(detailTables.size());
        Map<String, Integer> counts = new HashMap<>();
        for (DetailTableConfigDO detail : detailTables) {
            String candidate = rawDetailIdentity(detail);
            String countKey = detailIdentityCountKey(candidate);
            raw.add(candidate);
            countKeys.add(countKey);
            if (countKey != null) {
                counts.merge(countKey, 1, Integer::sum);
            }
        }
        List<String> resolved = new ArrayList<>(detailTables.size());
        for (int i = 0; i < raw.size(); i++) {
            String candidate = raw.get(i);
            String countKey = countKeys.get(i);
            if (candidate != null && Integer.valueOf(1).equals(counts.get(countKey))) {
                resolved.add(candidate);
            } else {
                resolved.add(null);
            }
        }
        return resolved;
    }

    /**
     * 备注仍保存调用方写下的原始 tableName。唯一性按分段身份计数，
     * 因此 `Hist_A` 与 Hist_A 算同一张表，Hist_A 与 hist_a 不算。
     */
    private static String detailIdentityCountKey(String candidate) {
        if (candidate == null) {
            return null;
        }
        if (candidate.startsWith("table:")) {
            SqlTableIdentifier identifier = SqlTableIdentifier.parse(candidate.substring("table:".length()));
            if (identifier == null) {
                throw new BusinessException("从表表名无法无歧义解析，拒绝自动迁移");
            }
            return "table:" + identifier.canonical();
        }
        return candidate;
    }

    private static String rawDetailIdentity(DetailTableConfigDO detail) {
        if (detail == null) {
            return null;
        }
        if (StringUtils.hasText(detail.getDetailKey())) {
            return "key:" + detail.getDetailKey().trim();
        }
        if (StringUtils.hasText(detail.getTableName())) {
            return "table:" + detail.getTableName().trim();
        }
        return null;
    }

    public static String encodeDetailScopeRemark(String detailIdentity) {
        if (!StringUtils.hasText(detailIdentity)) {
            return null;
        }
        return DETAIL_SCOPE_PREFIX + detailIdentity.trim();
    }

    public static String extractDetailIdentityFromRemark(String remark) {
        if (!StringUtils.hasText(remark) || !remark.startsWith(DETAIL_SCOPE_PREFIX)) {
            return null;
        }
        String value = remark.substring(DETAIL_SCOPE_PREFIX.length()).trim();
        return StringUtils.hasText(value) ? value : null;
    }

    /**
     * 从数据源配置字符串中提取 SQL：
     * 兼容 SQL: 前缀与历史不带前缀的原始 SELECT/WITH 语句，排除 DIC: 等字典配置。
     */
    public static String extractSqlDataSource(String dataSource) {
        if (!StringUtils.hasText(dataSource)) {
            return null;
        }
        String trimmed = dataSource.trim();
        if (trimmed.regionMatches(true, 0, "DIC:", 0, 4)) {
            return null;
        }
        if (trimmed.regionMatches(true, 0, "SQL:", 0, 4)) {
            String sql = trimmed.substring(4).trim();
            return StringUtils.hasText(sql) ? sql : null;
        }
        if (trimmed.regionMatches(true, 0, "SELECT", 0, 6)
                && (trimmed.length() == 6 || Character.isWhitespace(trimmed.charAt(6)))) {
            return trimmed;
        }
        if (trimmed.regionMatches(true, 0, "WITH", 0, 4)
                && (trimmed.length() == 4 || Character.isWhitespace(trimmed.charAt(4)))) {
            return trimmed;
        }
        return null;
    }

    public SysMenu requireMenu(Long menuId) {
        if (menuId == null) {
            throw new BusinessException("菜单不存在");
        }
        SysMenu menu = menuMapper.selectById(menuId);
        if (menu == null) {
            throw new BusinessException("菜单不存在");
        }
        if (isAdmin()) {
            return menu;
        }
        LoginUser user = currentUser();
        if (user == null || user.getUserId() == null) {
            throw new BusinessException("无权访问该菜单");
        }
        boolean allowed = menuMapper.selectMenusByUserId(user.getUserId()).stream()
                .anyMatch(item -> menuId.equals(item.getId()));
        if (!allowed) {
            throw new BusinessException("无权访问该菜单");
        }
        return menu;
    }

    public void requireMenuDesigner() {
        requireManagementMenu("menu");
    }

    public java.util.Set<Long> readableMenuIds() {
        LoginUser user = currentUser();
        if (!isAdmin() && (user == null || user.getUserId() == null)) return java.util.Set.of();
        return (isAdmin() ? menuMapper.selectAllMenus() : menuMapper.selectMenusByUserId(user.getUserId()))
                .stream().map(SysMenu::getId).collect(java.util.stream.Collectors.toSet());
    }

    public boolean hasMenuGrant(String code) {
        LoginUser user = currentUser();
        return user != null && user.getUserId() != null && menuMapper.hasMenuGrant(user.getUserId(), code);
    }

    public void requireManagementMenu(String code) {
        if (!isAdmin() && !hasMenuGrant(code)) {
            throw new BusinessException("无对应的系统管理菜单权限");
        }
    }

    public boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        if ("admin".equals(authentication.getName())) {
            return true;
        }
        if (authentication.getPrincipal() instanceof LoginUser loginUser && "admin".equals(loginUser.getUsername())) {
            return true;
        }
        return authentication.getAuthorities() != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority != null && ("ROLE_ADMIN".equals(authority.getAuthority())
                        || "ROLE_SUPERADMIN".equals(authority.getAuthority())));
    }

    public MenuConfigDO readConfig(SysMenu menu) {
        if (menu == null || !StringUtils.hasText(menu.getConfigJson())) {
            throw new BusinessException("菜单配置为空");
        }
        try {
            return objectMapper.readValue(menu.getConfigJson(), MenuConfigDO.class);
        } catch (Exception e) {
            throw new BusinessException("菜单配置解析失败");
        }
    }

    public ButtonConfigDO requireButton(SysMenu menu, String buttonCode, String parentButtonCode, Integer detailTableIndex) {
        MenuConfigDO config = readConfig(menu);
        Located dialogOwner = requireDialogOwnerChain(menu.getId(), config, parentButtonCode);
        Located located = locateInScope(config, dialogOwner, buttonCode, detailTableIndex);
        assertButtonPermission(menu.getId(), located);
        return located.button();
    }

    /**
     * 校验导出权限：
     * 1. 若显式传入 buttonCode，先校验目标按钮类型为 ButtonType_ExportButton，再逐层校验父按钮链与目标按钮授权；
     * 2. 若省略 buttonCode，先从外到内逐层校验弹窗所有者链按钮权限，再在目标作用域内校验对应导出按钮权限，
     *    绝不用主表导出按钮权限放行弹窗或从表导出。
     */
    public void requireExportPermission(SysMenu menu, String buttonCode, String parentButtonCode, Integer detailTableIndex) {
        MenuConfigDO config = readConfig(menu);
        if (StringUtils.hasText(buttonCode)) {
            List<Located> ownerChain = StringUtils.hasText(parentButtonCode)
                    ? findDialogOwnerChain(config, parentButtonCode) : List.of();
            Located dialogOwner = ownerChain.isEmpty() ? null : ownerChain.get(ownerChain.size() - 1);
            Located located = locateInScope(config, dialogOwner, buttonCode, detailTableIndex);
            if (!"ButtonType_ExportButton".equals(located.button().getTypeCode())) {
                throw new BusinessException("仅允许使用导出按钮执行导出操作");
            }
            for (Located owner : ownerChain) {
                assertButtonPermission(menu.getId(), owner);
            }
            assertButtonPermission(menu.getId(), located);
            com.example.wms.aspect.OperationAudit.recordButton(menu.getPageName(), located.button(), "export");
            return;
        }
        Located dialogOwner = requireDialogOwnerChain(menu.getId(), config, parentButtonCode);
        List<Located> exports = findExportButtonsInScope(config, dialogOwner, detailTableIndex);
        if (exports.isEmpty()) {
            throw new BusinessException("没有导出权限");
        }
        for (Located exportButton : exports) {
            try {
                assertButtonPermission(menu.getId(), exportButton);
                com.example.wms.aspect.OperationAudit.recordButton(menu.getPageName(), exportButton.button(), "export");
                return;
            } catch (BusinessException ignored) {
                // 继续看目标作用域内的下一个导出按钮
            }
        }
        throw new BusinessException("没有导出权限");
    }

    public String resolveSql(ButtonConfigDO button) {
        if (button == null || !StringUtils.hasText(button.getSqlText())) {
            throw new BusinessException("按钮未配置SQL");
        }
        return button.getSqlText();
    }

    public ButtonConfigDO findDialogOwner(MenuConfigDO config, String parentButtonCode) {
        List<Located> chain = findDialogOwnerChain(config, parentButtonCode);
        return chain.get(chain.size() - 1).button();
    }

    /**
     * 校验弹窗所有者链上全部按钮权限（从最外层主表/从表按钮到目标弹窗所有者按钮）。
     */
    public void requireOwnedButton(SysMenu menu, String buttonCode) {
        requireDialogOwnerChain(menu.getId(), readConfig(menu), buttonCode);
    }

    public DetailTableConfigDO detailTableForScope(MenuConfigDO config, String parentButtonCode, Integer detailTableIndex) {
        if (detailTableIndex == null) {
            throw new BusinessException("从表索引超出范围");
        }
        if (StringUtils.hasText(parentButtonCode)) {
            ButtonConfigDO parent = findDialogOwner(config, parentButtonCode);
            ButtonPageConfigDO page = parent.getPageConfig();
            if (page == null) {
                throw new BusinessException("弹窗页面未配置");
            }
            return detailAt(page.getDetailTables(), detailTableIndex);
        }
        return detailAt(config.getDetailTables(), detailTableIndex);
    }

    /**
     * 鉴权并解析列数据源配置：
     * 1. parentButtonCode 非空时先递归校验弹窗所有者按钮权限；
     * 2. buttonCode 非空时校验该作用域目标按钮权限，可查该按钮 formFields 与当前作用域 columnList；
     * 3. buttonCode 为空时仅允许在当前已授权作用域的 columnList 查找数据源，严禁遍历任何按钮的 formFields。
     */
    public ColumnConfigDO requireDataSourceColumn(SysMenu menu, MenuConfigDO config, String columnField,
                                                  Integer detailTableIndex, String parentButtonCode,
                                                  String buttonCode) {
        if (!StringUtils.hasText(columnField)) {
            throw new BusinessException("列字段不能为空");
        }
        Located dialogOwner = requireDialogOwnerChain(menu.getId(), config, parentButtonCode);
        List<ColumnConfigDO> candidates = new ArrayList<>();
        if (StringUtils.hasText(buttonCode)) {
            Located target = locateInScope(config, dialogOwner, buttonCode, detailTableIndex);
            assertButtonPermission(menu.getId(), target);
            addFormFields(candidates, target.button());
            addColumns(candidates, columnsForScope(config, dialogOwner, detailTableIndex));
        } else {
            addColumns(candidates, columnsForScope(config, dialogOwner, detailTableIndex));
        }
        return matchSqlDataSourceColumn(candidates, columnField);
    }

    public ColumnConfigDO findDataSourceColumn(MenuConfigDO config, String columnField,
                                                Integer detailTableIndex, String parentButtonCode) {
        return findDataSourceColumn(config, columnField, detailTableIndex, parentButtonCode, null);
    }

    public ColumnConfigDO findDataSourceColumn(MenuConfigDO config, String columnField,
                                                Integer detailTableIndex, String parentButtonCode,
                                                String buttonCode) {
        if (!StringUtils.hasText(columnField)) {
            throw new BusinessException("列字段不能为空");
        }
        Located dialogOwner = null;
        if (StringUtils.hasText(parentButtonCode)) {
            List<Located> ownerChain = findDialogOwnerChain(config, parentButtonCode);
            dialogOwner = ownerChain.get(ownerChain.size() - 1);
        }
        List<ColumnConfigDO> candidates = new ArrayList<>();
        if (StringUtils.hasText(buttonCode)) {
            Located located = locateInScope(config, dialogOwner, buttonCode, detailTableIndex);
            addFormFields(candidates, located.button());
            addColumns(candidates, columnsForScope(config, dialogOwner, detailTableIndex));
        } else {
            addColumns(candidates, columnsForScope(config, dialogOwner, detailTableIndex));
        }
        return matchSqlDataSourceColumn(candidates, columnField);
    }

    private ColumnConfigDO matchSqlDataSourceColumn(List<ColumnConfigDO> candidates, String columnField) {
        for (ColumnConfigDO column : candidates) {
            if (column != null
                    && columnField.equals(column.getField())
                    && extractSqlDataSource(column.getDataSource()) != null) {
                return column;
            }
        }
        throw new BusinessException("未找到列数据源配置");
    }

    public List<ColumnConfigDO> columnsForScope(MenuConfigDO config, String parentButtonCode, Integer detailTableIndex) {
        Located dialogOwner = null;
        if (StringUtils.hasText(parentButtonCode)) {
            List<Located> ownerChain = findDialogOwnerChain(config, parentButtonCode);
            dialogOwner = ownerChain.get(ownerChain.size() - 1);
        }
        return columnsForScope(config, dialogOwner, detailTableIndex);
    }

    private List<ColumnConfigDO> columnsForScope(MenuConfigDO config, Located dialogOwner, Integer detailTableIndex) {
        if (dialogOwner != null) {
            ButtonPageConfigDO page = dialogOwner.button().getPageConfig();
            if (page == null) {
                throw new BusinessException("弹窗页面未配置");
            }
            if (detailTableIndex != null) {
                DetailTableConfigDO detail = detailAt(page.getDetailTables(), detailTableIndex);
                return detail.getColumnList() == null ? List.of() : detail.getColumnList();
            }
            return page.getColumnList() == null ? List.of() : page.getColumnList();
        }
        if (detailTableIndex != null) {
            DetailTableConfigDO detail = detailAt(config.getDetailTables(), detailTableIndex);
            return detail.getColumnList() == null ? List.of() : detail.getColumnList();
        }
        return config.getColumnList() == null ? List.of() : config.getColumnList();
    }

    private Located requireDialogOwnerChain(Long menuId, MenuConfigDO config, String parentButtonCode) {
        if (!StringUtils.hasText(parentButtonCode)) {
            return null;
        }
        List<Located> ownerChain = findDialogOwnerChain(config, parentButtonCode);
        for (Located owner : ownerChain) {
            assertButtonPermission(menuId, owner);
        }
        return ownerChain.get(ownerChain.size() - 1);
    }

    private Located locate(MenuConfigDO config, String buttonCode, String parentButtonCode, Integer detailTableIndex) {
        Located dialogOwner = null;
        if (StringUtils.hasText(parentButtonCode)) {
            List<Located> ownerChain = findDialogOwnerChain(config, parentButtonCode);
            dialogOwner = ownerChain.get(ownerChain.size() - 1);
        }
        return locateInScope(config, dialogOwner, buttonCode, detailTableIndex);
    }

    private Located locateInScope(MenuConfigDO config, Located dialogOwner, String buttonCode, Integer detailTableIndex) {
        if (!StringUtils.hasText(buttonCode)) {
            throw new BusinessException("按钮不存在");
        }
        if (dialogOwner != null) {
            ButtonPageConfigDO page = dialogOwner.button().getPageConfig();
            if (page == null) {
                throw new BusinessException("弹窗页面未配置");
            }
            if (detailTableIndex != null) {
                List<DetailTableConfigDO> tables = page.getDetailTables();
                DetailTableConfigDO detail = detailAt(tables, detailTableIndex);
                List<String> identities = computeDetailIdentities(tables);
                ButtonConfigDO button = unique(detail.getButtonList(), buttonCode, "弹窗从表按钮不存在");
                return new Located(button, buttonCodeOf(button), BUTTON_DIALOG,
                        dialogOwner, detailTableIndex, identities.get(detailTableIndex), tables.size());
            }
            ButtonConfigDO button = unique(page.getButtonList(), buttonCode, "弹窗按钮不存在");
            return new Located(button, buttonCodeOf(button), BUTTON_DIALOG,
                    dialogOwner, null, null, 0);
        }
        if (detailTableIndex != null) {
            List<DetailTableConfigDO> tables = config.getDetailTables();
            DetailTableConfigDO detail = detailAt(tables, detailTableIndex);
            List<String> identities = computeDetailIdentities(tables);
            ButtonConfigDO button = unique(detail.getButtonList(), buttonCode, "从表按钮不存在");
            return new Located(button, buttonCodeOf(button), BUTTON_DETAIL,
                    null, detailTableIndex, identities.get(detailTableIndex), tables.size());
        }
        ButtonConfigDO button = unique(config.getButtonList(), buttonCode, "按钮不存在");
        return new Located(button, buttonCodeOf(button), BUTTON_MAIN,
                null, null, null, 0);
    }

    private List<Located> findExportButtonsInScope(MenuConfigDO config, Located dialogOwner, Integer detailTableIndex) {
        List<Located> exports = new ArrayList<>();
        if (dialogOwner != null) {
            ButtonPageConfigDO page = dialogOwner.button().getPageConfig();
            if (page == null) {
                throw new BusinessException("弹窗页面未配置");
            }
            if (detailTableIndex != null) {
                List<DetailTableConfigDO> tables = page.getDetailTables();
                DetailTableConfigDO detail = detailAt(tables, detailTableIndex);
                List<String> identities = computeDetailIdentities(tables);
                String detailIdentity = identities.get(detailTableIndex);
                if (detail.getButtonList() != null) {
                    for (ButtonConfigDO button : detail.getButtonList()) {
                        if (button != null && "ButtonType_ExportButton".equals(button.getTypeCode())) {
                            exports.add(new Located(button, buttonCodeOf(button), BUTTON_DIALOG,
                                    dialogOwner, detailTableIndex, detailIdentity, tables.size()));
                        }
                    }
                }
            } else if (page.getButtonList() != null) {
                for (ButtonConfigDO button : page.getButtonList()) {
                    if (button != null && "ButtonType_ExportButton".equals(button.getTypeCode())) {
                        exports.add(new Located(button, buttonCodeOf(button), BUTTON_DIALOG,
                                dialogOwner, null, null, 0));
                    }
                }
            }
            return exports;
        }
        if (detailTableIndex != null) {
            List<DetailTableConfigDO> tables = config.getDetailTables();
            DetailTableConfigDO detail = detailAt(tables, detailTableIndex);
            List<String> identities = computeDetailIdentities(tables);
            String detailIdentity = identities.get(detailTableIndex);
            if (detail.getButtonList() != null) {
                for (ButtonConfigDO button : detail.getButtonList()) {
                    if (button != null && "ButtonType_ExportButton".equals(button.getTypeCode())) {
                        exports.add(new Located(button, buttonCodeOf(button), BUTTON_DETAIL,
                                null, detailTableIndex, detailIdentity, tables.size()));
                    }
                }
            }
            return exports;
        }
        if (config.getButtonList() != null) {
            for (ButtonConfigDO button : config.getButtonList()) {
                if (button != null && "ButtonType_ExportButton".equals(button.getTypeCode())) {
                    exports.add(new Located(button, buttonCodeOf(button), BUTTON_MAIN,
                            null, null, null, 0));
                }
            }
        }
        return exports;
    }

    private List<Located> findDialogOwnerChain(MenuConfigDO config, String buttonCode) {
        if (!StringUtils.hasText(buttonCode)) {
            throw new BusinessException("按钮不存在");
        }
        List<List<Located>> matches = new ArrayList<>();
        List<Located> currentPath = new ArrayList<>();
        collectMatchingChains(config.getButtonList(), BUTTON_MAIN, null, null, null, 0, buttonCode, currentPath, matches);
        if (config.getDetailTables() != null) {
            List<DetailTableConfigDO> tables = config.getDetailTables();
            List<String> identities = computeDetailIdentities(tables);
            for (int i = 0; i < tables.size(); i++) {
                DetailTableConfigDO detail = tables.get(i);
                if (detail == null) {
                    continue;
                }
                collectMatchingChains(detail.getButtonList(), BUTTON_DETAIL, null, i, identities.get(i), tables.size(),
                        buttonCode, currentPath, matches);
            }
        }
        if (matches.isEmpty()) {
            throw new BusinessException("按钮不存在");
        }
        if (matches.size() > 1) {
            throw new BusinessException("按钮不唯一");
        }
        return matches.get(0);
    }

    private void collectMatchingChains(List<ButtonConfigDO> buttons, String buttonType, Located parent,
                                       Integer detailTableIndex, String detailIdentity, int detailTableCount,
                                       String targetButtonCode, List<Located> currentPath,
                                       List<List<Located>> matches) {
        if (buttons == null || buttons.isEmpty()) {
            return;
        }
        for (ButtonConfigDO button : buttons) {
            if (button == null) {
                continue;
            }
            Located node = new Located(button, buttonCodeOf(button), buttonType,
                    parent, detailTableIndex, detailIdentity, detailTableCount);
            currentPath.add(node);
            if (sameCode(button, targetButtonCode)) {
                matches.add(new ArrayList<>(currentPath));
            }
            ButtonPageConfigDO page = button.getPageConfig();
            if (page != null) {
                collectMatchingChains(page.getButtonList(), BUTTON_DIALOG, node, null, null, 0,
                        targetButtonCode, currentPath, matches);
                if (page.getDetailTables() != null) {
                    List<DetailTableConfigDO> tables = page.getDetailTables();
                    List<String> identities = computeDetailIdentities(tables);
                    for (int i = 0; i < tables.size(); i++) {
                        DetailTableConfigDO detail = tables.get(i);
                        if (detail == null) {
                            continue;
                        }
                        collectMatchingChains(detail.getButtonList(), BUTTON_DIALOG, node, i, identities.get(i),
                                tables.size(), targetButtonCode, currentPath, matches);
                    }
                }
            }
            currentPath.remove(currentPath.size() - 1);
        }
    }

    private void assertButtonPermission(Long menuId, Located located) {
        boolean admin = isAdmin();
        SysButton targetButton = resolveUniqueSysButton(menuId, located, admin);
        if (targetButton != null && !Integer.valueOf(1).equals(targetButton.getStatus())) {
            throw new BusinessException("按钮已禁用");
        }
        if (admin) {
            return;
        }
        LoginUser user = currentUser();
        if (user == null || user.getUserId() == null) {
            throw new BusinessException("无权执行该按钮");
        }
        List<SysUserRole> roles = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, user.getUserId())
                .eq(SysUserRole::getStatus, 1));
        if (roles.isEmpty()) {
            throw new BusinessException("无权执行该按钮");
        }
        List<Long> roleIds = roles.stream().map(SysUserRole::getRoleId).toList();
        Long count = roleButtonMapper.selectCount(new LambdaQueryWrapper<SysRoleButton>()
                .in(SysRoleButton::getRoleId, roleIds)
                .eq(SysRoleButton::getButtonId, targetButton.getId()));
        if (count == null || count == 0) {
            throw new BusinessException("无权执行该按钮");
        }
    }

    private SysButton resolveUniqueSysButton(Long menuId, Located located, boolean allowMissing) {
        Long parentButtonId = null;
        if (BUTTON_DIALOG.equals(located.buttonType())) {
            SysButton owner = resolveOwnerSysButton(menuId, located.parent());
            if (owner != null) {
                if (!Integer.valueOf(1).equals(owner.getStatus())) {
                    throw new BusinessException("按钮已禁用");
                }
                parentButtonId = owner.getId();
            }
        }

        List<SysButton> buttons = List.of();
        Long configuredId = located.button() != null ? located.button().getId() : null;
        if (configuredId != null && (!BUTTON_DIALOG.equals(located.buttonType()) || parentButtonId != null)) {
            LambdaQueryWrapper<SysButton> byId = new LambdaQueryWrapper<>();
            byId.eq(SysButton::getId, configuredId)
                    .eq(SysButton::getMenuId, menuId)
                    .eq(SysButton::getButtonCode, located.buttonCode())
                    .eq(SysButton::getButtonType, located.buttonType());
            if (parentButtonId != null) {
                byId.eq(SysButton::getParentButtonId, parentButtonId);
            } else {
                byId.isNull(SysButton::getParentButtonId);
            }
            buttons = buttonMapper.selectList(byId);
        }

        if (buttons.isEmpty()) {
            if (BUTTON_DIALOG.equals(located.buttonType())) {
                if (parentButtonId != null) {
                    LambdaQueryWrapper<SysButton> exact = new LambdaQueryWrapper<>();
                    exact.eq(SysButton::getMenuId, menuId)
                            .eq(SysButton::getButtonCode, located.buttonCode())
                            .eq(SysButton::getButtonType, BUTTON_DIALOG)
                            .eq(SysButton::getParentButtonId, parentButtonId);
                    if (located.detailTableIndex() != null) {
                        exact.eq(SysButton::getDetailTableIndex, located.detailTableIndex());
                    } else {
                        exact.isNull(SysButton::getDetailTableIndex);
                    }
                    buttons = buttonMapper.selectList(exact);
                }
                if (buttons.isEmpty() && (located.detailTableIndex() == null || located.detailTableCount() <= 1)) {
                    // 兼容历史未记录 parent_button_id / detail_table_index 的数据：仅当唯一命中且无多从表歧义时回退
                    buttons = buttonMapper.selectList(new LambdaQueryWrapper<SysButton>()
                            .eq(SysButton::getMenuId, menuId)
                            .eq(SysButton::getButtonCode, located.buttonCode())
                            .eq(SysButton::getButtonType, BUTTON_DIALOG)
                            .isNull(SysButton::getParentButtonId)
                            .isNull(SysButton::getDetailTableIndex));
                }
            } else if (BUTTON_DETAIL.equals(located.buttonType())) {
                LambdaQueryWrapper<SysButton> exact = new LambdaQueryWrapper<>();
                exact.eq(SysButton::getMenuId, menuId)
                        .eq(SysButton::getButtonCode, located.buttonCode())
                        .eq(SysButton::getButtonType, BUTTON_DETAIL)
                        .isNull(SysButton::getParentButtonId)
                        .eq(SysButton::getDetailTableIndex, located.detailTableIndex());
                buttons = buttonMapper.selectList(exact);
                if (buttons.isEmpty() && located.detailTableCount() <= 1) {
                    buttons = buttonMapper.selectList(new LambdaQueryWrapper<SysButton>()
                            .eq(SysButton::getMenuId, menuId)
                            .eq(SysButton::getButtonCode, located.buttonCode())
                            .eq(SysButton::getButtonType, BUTTON_DETAIL)
                            .isNull(SysButton::getParentButtonId)
                            .isNull(SysButton::getDetailTableIndex));
                }
            } else {
                buttons = buttonMapper.selectList(new LambdaQueryWrapper<SysButton>()
                        .eq(SysButton::getMenuId, menuId)
                        .eq(SysButton::getButtonCode, located.buttonCode())
                        .eq(SysButton::getButtonType, BUTTON_MAIN)
                        .isNull(SysButton::getParentButtonId)
                        .isNull(SysButton::getDetailTableIndex));
            }
        }

        if (buttons.isEmpty()) {
            if (allowMissing) {
                return null;
            }
            throw new BusinessException("按钮未同步到权限表，请先保存菜单");
        }
        if (buttons.size() > 1) {
            throw new BusinessException("按钮权限存在冲突，请重新保存菜单同步按钮");
        }
        SysButton resolved = buttons.get(0);
        String storedDetailIdentity = extractDetailIdentityFromRemark(resolved.getRemark());
        if (located.detailTableIndex() != null
                && StringUtils.hasText(located.detailIdentity())
                && StringUtils.hasText(storedDetailIdentity)
                && !Objects.equals(located.detailIdentity(), storedDetailIdentity)) {
            throw new BusinessException("按钮权限与当前从表不匹配，请重新保存菜单同步按钮");
        }
        return resolved;
    }

    private SysButton resolveOwnerSysButton(Long menuId, Located owner) {
        if (owner == null || !StringUtils.hasText(owner.buttonCode()) || !StringUtils.hasText(owner.buttonType())) {
            return null;
        }
        Long grandParentId = null;
        if (owner.parent() != null) {
            SysButton grandParent = resolveOwnerSysButton(menuId, owner.parent());
            if (grandParent == null) {
                return null;
            }
            if (!Integer.valueOf(1).equals(grandParent.getStatus())) {
                throw new BusinessException("按钮已禁用");
            }
            grandParentId = grandParent.getId();
        }
        LambdaQueryWrapper<SysButton> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysButton::getMenuId, menuId)
                .eq(SysButton::getButtonCode, owner.buttonCode())
                .eq(SysButton::getButtonType, owner.buttonType());
        if (grandParentId != null) {
            wrapper.eq(SysButton::getParentButtonId, grandParentId);
        } else {
            wrapper.isNull(SysButton::getParentButtonId);
        }
        if (owner.detailTableIndex() != null) {
            wrapper.eq(SysButton::getDetailTableIndex, owner.detailTableIndex());
        } else {
            wrapper.isNull(SysButton::getDetailTableIndex);
        }
        List<SysButton> rows = buttonMapper.selectList(wrapper);
        if (rows.isEmpty() && owner.detailTableIndex() != null && owner.detailTableCount() <= 1 && grandParentId == null) {
            rows = buttonMapper.selectList(new LambdaQueryWrapper<SysButton>()
                    .eq(SysButton::getMenuId, menuId)
                    .eq(SysButton::getButtonCode, owner.buttonCode())
                    .eq(SysButton::getButtonType, owner.buttonType())
                    .isNull(SysButton::getParentButtonId)
                    .isNull(SysButton::getDetailTableIndex));
        }
        if (rows.size() == 1) {
            SysButton resolvedOwner = rows.get(0);
            String storedDetailIdentity = extractDetailIdentityFromRemark(resolvedOwner.getRemark());
            if (owner.detailTableIndex() != null
                    && StringUtils.hasText(owner.detailIdentity())
                    && StringUtils.hasText(storedDetailIdentity)
                    && !Objects.equals(owner.detailIdentity(), storedDetailIdentity)) {
                throw new BusinessException("按钮权限与当前从表不匹配，请重新保存菜单同步按钮");
            }
            return resolvedOwner;
        }
        if (rows.size() > 1) {
            throw new BusinessException("按钮权限存在冲突，请重新保存菜单同步按钮");
        }
        return null;
    }

    private ButtonConfigDO unique(List<ButtonConfigDO> buttons, String buttonCode, String missingMessage) {
        List<ButtonConfigDO> found = new ArrayList<>();
        if (buttons != null) {
            for (ButtonConfigDO button : buttons) {
                if (sameCode(button, buttonCode)) {
                    found.add(button);
                }
            }
        }
        if (found.isEmpty()) {
            throw new BusinessException(missingMessage);
        }
        if (found.size() > 1) {
            throw new BusinessException("按钮不唯一");
        }
        return found.get(0);
    }

    private boolean sameCode(ButtonConfigDO button, String buttonCode) {
        if (button == null || !StringUtils.hasText(buttonCode)) {
            return false;
        }
        return buttonCode.equals(button.getButtonCode()) || buttonCode.equals(button.getTypeCode());
    }

    private String buttonCodeOf(ButtonConfigDO button) {
        if (StringUtils.hasText(button.getButtonCode())) {
            return button.getButtonCode();
        }
        return button.getTypeCode();
    }

    private DetailTableConfigDO detailAt(List<DetailTableConfigDO> tables, Integer index) {
        if (tables == null || index == null || index < 0 || index >= tables.size()) {
            throw new BusinessException("从表索引超出范围");
        }
        return tables.get(index);
    }

    private void addColumns(List<ColumnConfigDO> target, List<ColumnConfigDO> columns) {
        if (columns != null) {
            target.addAll(columns);
        }
    }

    private void addFormFields(List<ColumnConfigDO> target, ButtonConfigDO button) {
        if (button == null || !StringUtils.hasText(button.getFormFields())) {
            return;
        }
        try {
            List<ColumnConfigDO> fields = objectMapper.readValue(button.getFormFields(), new TypeReference<List<ColumnConfigDO>>() {});
            addColumns(target, fields);
        } catch (Exception ignored) {
            // 表单字段不是列配置时跳过，列清单仍可用
        }
    }

    private LoginUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginUser loginUser) {
            return loginUser;
        }
        return null;
    }

    private record Located(
            ButtonConfigDO button,
            String buttonCode,
            String buttonType,
            Located parent,
            Integer detailTableIndex,
            String detailIdentity,
            int detailTableCount) {
    }
}
