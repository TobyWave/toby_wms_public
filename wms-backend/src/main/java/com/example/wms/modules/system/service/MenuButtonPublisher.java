package com.example.wms.modules.system.service;

import com.example.wms.modules.system.service.DetailButtonMigration.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.example.wms.entity.SysMenu;
import com.example.wms.entity.SysButton;
import com.example.wms.exception.BusinessException;
import com.example.wms.common.WmsTables;
import com.example.wms.modules.system.dto.config.MenuConfigDO;
import com.example.wms.modules.system.dto.config.ButtonConfigDO;
import com.example.wms.modules.system.dto.config.DetailTableConfigDO;
import com.example.wms.modules.system.mapper.MenuMapper;
import com.example.wms.modules.system.mapper.ButtonMapper;
import com.example.wms.modules.system.dto.config.ButtonPageConfigDO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.util.StringUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@lombok.RequiredArgsConstructor
@lombok.extern.slf4j.Slf4j
final class MenuButtonPublisher {
    private final DetailButtonMigration migration = new DetailButtonMigration();
    private final MenuMapper menuMapper;
    private final ButtonMapper buttonMapper;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final LowCodeAccessService lowCodeAccessService;

    String publish(Long menuId, String previousConfigJson) {
        lowCodeAccessService.requireMenuDesigner();
        SysMenu menu = menuMapper.selectById(menuId);
        if (menu == null) {
            throw new BusinessException("菜单不存在: " + menuId);
        }

        // 如果菜单没有配置，清理该菜单下所有按钮后返回
        if (!StringUtils.hasText(menu.getConfigJson())) {
            jdbcTemplate.update("DELETE FROM " + WmsTables.BUTTON + " WHERE menu_id = ?", menuId);
            return null;
        }

        try {
            MenuConfigDO config = objectMapper.readValue(menu.getConfigJson(), MenuConfigDO.class);
            MenuConfigDO previousConfig = null;
            if (StringUtils.hasText(previousConfigJson)) {
                try {
                    previousConfig = objectMapper.readValue(previousConfigJson, MenuConfigDO.class);
                } catch (JsonProcessingException e) {
                    log.warn("解析更新前菜单配置失败，将按无旧配置处理: menuId={}", menuId, e);
                }
            }

            boolean[] configMutated = new boolean[]{false};

            List<SysButton> existingButtons = buttonMapper.selectList(
                    new LambdaQueryWrapper<SysButton>().eq(SysButton::getMenuId, menuId));
            Map<Long, SysButton> existingById = new LinkedHashMap<>();
            Map<NonDetailButtonKey, List<SysButton>> nonDetailExactMap = new LinkedHashMap<>();
            Map<DetailIdentityKey, List<SysButton>> detailIdentityMap = new LinkedHashMap<>();
            Map<LegacyButtonKey, Deque<SysButton>> legacyNonDetailPool = new LinkedHashMap<>();
            Map<DetailScopeOwnerKey, List<SysButton>> existingKeyScopedDetailByScope = new LinkedHashMap<>();
            Map<DetailScopeOwnerKey, List<SysButton>> legacyTableScopedDetailByScope = new LinkedHashMap<>();
            Map<DetailScopeOwnerKey, List<SysButton>> legacyUnscopedDetailByScope = new LinkedHashMap<>();
            Map<DetailScopeOwnerKey, List<SysButton>> legacyNullIndexDetailByScope = new LinkedHashMap<>();
            Set<String> globalUsedDetailKeys = new HashSet<>();
            migration.collectExistingConfigDetailKeys(config, globalUsedDetailKeys);
            for (SysButton existing : existingButtons) {
                if (existing == null || existing.getId() == null) {
                    continue;
                }
                existingById.put(existing.getId(), existing);
                String storedIdentity = LowCodeAccessService.extractDetailIdentityFromRemark(existing.getRemark());
                boolean isDetailButton = migration.isDetailSysButton(existing);
                if (!isDetailButton) {
                    NonDetailButtonKey key = new NonDetailButtonKey(
                            existing.getButtonType(),
                            existing.getParentButtonId(),
                            existing.getButtonCode());
                    migration.registerNonDetailButton(nonDetailExactMap, key, existing);
                    if (existing.getParentButtonId() == null) {
                        LegacyButtonKey legacyKey = new LegacyButtonKey(existing.getButtonType(), existing.getButtonCode());
                        legacyNonDetailPool.computeIfAbsent(legacyKey, ignored -> new ArrayDeque<>()).add(existing);
                    }
                } else {
                    DetailScopeOwnerKey scopeKey = new DetailScopeOwnerKey(existing.getButtonType(), existing.getParentButtonId());
                    if (StringUtils.hasText(storedIdentity)) {
                        DetailIdentityKey detailKey = new DetailIdentityKey(
                                existing.getButtonType(),
                                existing.getParentButtonId(),
                                storedIdentity,
                                existing.getButtonCode());
                        migration.registerDetailIdentityButton(detailIdentityMap, detailKey, existing);
                        if (storedIdentity.startsWith("table:")) {
                            legacyTableScopedDetailByScope.computeIfAbsent(scopeKey, ignored -> new ArrayList<>()).add(existing);
                        } else if (storedIdentity.startsWith("key:")) {
                            String persistedKey = migration.trimToNull(storedIdentity.substring("key:".length()));
                            if (persistedKey != null) {
                                globalUsedDetailKeys.add(persistedKey);
                            }
                            existingKeyScopedDetailByScope.computeIfAbsent(scopeKey, ignored -> new ArrayList<>()).add(existing);
                        }
                    } else if (existing.getDetailTableIndex() == null) {
                        legacyNullIndexDetailByScope.computeIfAbsent(scopeKey, ignored -> new ArrayList<>()).add(existing);
                    } else {
                        legacyUnscopedDetailByScope.computeIfAbsent(scopeKey, ignored -> new ArrayList<>()).add(existing);
                    }
                }
            }

            Set<Long> retainedIds = new LinkedHashSet<>();
            DetailSyncPools pools = new DetailSyncPools(
                    existingById, nonDetailExactMap, detailIdentityMap, legacyNonDetailPool,
                    existingKeyScopedDetailByScope, legacyTableScopedDetailByScope,
                    legacyUnscopedDetailByScope, legacyNullIndexDetailByScope,
                    globalUsedDetailKeys, retainedIds, configMutated);

            // 先在生成新 UUID 和写入任何按钮前，基于旧配置快照与现存按钮协调主从表 detailKey 并校验历史迁移
            List<DetailTableConfigDO> mainDetailTables = config.getDetailTables();
            List<DetailTableConfigDO> prevMainDetailTables = previousConfig == null ? null : previousConfig.getDetailTables();
            ReconciledDetailScope mainDetailScope = migration.reconcileAndPrepareDetailScope(
                    LowCodeAccessService.BUTTON_DETAIL, null, mainDetailTables, prevMainDetailTables, pools);

            int mainCount = syncButtonTree(menuId, config.getButtonList(),
                    previousConfig == null ? null : previousConfig.getButtonList(),
                    LowCodeAccessService.BUTTON_MAIN, null, null, null, null, pools);
            int detailCount = 0;
            if (mainDetailTables != null) {
                List<String> detailIdentities = LowCodeAccessService.computeDetailIdentities(mainDetailTables);
                for (int detailIdx = 0; detailIdx < mainDetailTables.size(); detailIdx++) {
                    DetailTableConfigDO detailTable = mainDetailTables.get(detailIdx);
                    if (detailTable == null) {
                        continue;
                    }
                    DetailTableConfigDO matchedOld = mainDetailScope.matchedOldDetailByNewIdx().get(detailIdx);
                    List<ButtonConfigDO> prevDetailButtons = matchedOld == null ? null : matchedOld.getButtonList();
                    detailCount += syncButtonTree(menuId, detailTable.getButtonList(), prevDetailButtons,
                            LowCodeAccessService.BUTTON_DETAIL, null, detailIdx,
                            detailIdentities.get(detailIdx),
                            mainDetailScope.legacyTableIdentityByNewIdx().get(detailIdx), pools);
                }
            }

            // 仅清理配置中已移除的按钮，保留仍在配置中的按钮 ID 及其 fts_sys_role_button 授权
            for (SysButton existing : existingButtons) {
                if (!retainedIds.contains(existing.getId())) {
                    jdbcTemplate.update("DELETE FROM " + WmsTables.BUTTON + " WHERE id = ?", existing.getId());
                }
            }

            if (configMutated[0]) {
                String normalizedConfigJson = objectMapper.writeValueAsString(config);
                menu.setConfigJson(normalizedConfigJson);
                menuMapper.updateById(menu);
            }

            log.info("同步菜单按钮成功: menuId={}, 主表按钮={}, 从表按钮={}", menuId, mainCount, detailCount);
            return menu.getConfigJson();
        } catch (JsonProcessingException e) {
            throw new BusinessException("解析菜单配置失败: " + e.getMessage(), e);
        }
    }

    private int syncButtonTree(Long menuId, List<ButtonConfigDO> buttons,
                               List<ButtonConfigDO> previousButtons,
                               String buttonType,
                               Long parentButtonId, Integer detailTableIndex, String detailIdentity,
                               String legacyTableIdentity,
                               DetailSyncPools pools) {
        if (buttons == null || buttons.isEmpty()) {
            return 0;
        }
        validateScopeButtonCodeUniqueness(
                buttons, previousButtons, buttonType, parentButtonId, detailTableIndex, detailIdentity, pools);
        int count = 0;
        String encodedDetailScope = detailTableIndex != null
                ? LowCodeAccessService.encodeDetailScopeRemark(detailIdentity) : null;
        for (ButtonConfigDO buttonConfig : buttons) {
            if (buttonConfig == null) {
                continue;
            }
            String buttonCode = migration.resolveButtonCode(buttonConfig);
            if (!StringUtils.hasText(buttonCode)) {
                continue;
            }
            SysButton matched = resolveMatchedSysButton(
                    menuId, buttonConfig, buttonType, parentButtonId, detailTableIndex, detailIdentity,
                    legacyTableIdentity, buttonCode, pools.existingById(), pools.nonDetailExactMap(),
                    pools.detailIdentityMap(), pools.legacyNonDetailPool(), pools.retainedIds());

            Long currentButtonId;
            if (matched != null) {
                matched.setParentButtonId(parentButtonId);
                matched.setDetailTableIndex(detailTableIndex);
                matched.setButtonName(buttonConfig.getButtonName());
                matched.setIcon(buttonConfig.getIcon());
                matched.setSortNumber(buttonConfig.getSortNumber() != null ? buttonConfig.getSortNumber() : 999);
                if (detailTableIndex != null) {
                    matched.setRemark(encodedDetailScope);
                }
                buttonMapper.updateById(matched);
                currentButtonId = matched.getId();
            } else {
                SysButton button = new SysButton();
                button.setId(IdWorker.getId());
                button.setMenuId(menuId);
                button.setParentButtonId(parentButtonId);
                button.setDetailTableIndex(detailTableIndex);
                button.setButtonType(buttonType);
                button.setButtonCode(buttonCode);
                button.setButtonName(buttonConfig.getButtonName());
                button.setIcon(buttonConfig.getIcon());
                button.setSortNumber(buttonConfig.getSortNumber() != null ? buttonConfig.getSortNumber() : 999);
                button.setStatus(1);
                if (detailTableIndex != null) {
                    button.setRemark(encodedDetailScope);
                }
                buttonMapper.insert(button);
                currentButtonId = button.getId();
            }
            if (!Objects.equals(buttonConfig.getId(), currentButtonId)) {
                buttonConfig.setId(currentButtonId);
                pools.configMutated()[0] = true;
            }
            pools.retainedIds().add(currentButtonId);
            count++;

            if (buttonConfig.getPageConfig() != null) {
                ButtonConfigDO prevButton = migration.findPreviousMatchingButton(buttonConfig, previousButtons);
                ButtonPageConfigDO prevPage = prevButton == null ? null : prevButton.getPageConfig();
                List<DetailTableConfigDO> dialogDetails = buttonConfig.getPageConfig().getDetailTables();
                List<DetailTableConfigDO> prevDialogDetails = prevPage == null ? null : prevPage.getDetailTables();
                ReconciledDetailScope dialogDetailScope = migration.reconcileAndPrepareDetailScope(
                        LowCodeAccessService.BUTTON_DIALOG, currentButtonId, dialogDetails, prevDialogDetails, pools);

                count += syncButtonTree(menuId, buttonConfig.getPageConfig().getButtonList(),
                        prevPage == null ? null : prevPage.getButtonList(),
                        LowCodeAccessService.BUTTON_DIALOG, currentButtonId, null, null, null, pools);
                if (dialogDetails != null) {
                    List<String> dialogDetailIdentities = LowCodeAccessService.computeDetailIdentities(dialogDetails);
                    for (int detailIdx = 0; detailIdx < dialogDetails.size(); detailIdx++) {
                        DetailTableConfigDO detailTable = dialogDetails.get(detailIdx);
                        if (detailTable == null) {
                            continue;
                        }
                        DetailTableConfigDO matchedOldDialogDetail = dialogDetailScope.matchedOldDetailByNewIdx().get(detailIdx);
                        List<ButtonConfigDO> prevDialogDetailButtons = matchedOldDialogDetail == null
                                ? null : matchedOldDialogDetail.getButtonList();
                        count += syncButtonTree(menuId, detailTable.getButtonList(), prevDialogDetailButtons,
                                LowCodeAccessService.BUTTON_DIALOG, currentButtonId, detailIdx,
                                dialogDetailIdentities.get(detailIdx),
                                dialogDetailScope.legacyTableIdentityByNewIdx().get(detailIdx), pools);
                    }
                }
            }
        }
        return count;
    }

    private void validateScopeButtonCodeUniqueness(List<ButtonConfigDO> buttons,
                                                   List<ButtonConfigDO> previousButtons,
                                                   String buttonType,
                                                   Long parentButtonId,
                                                   Integer detailTableIndex,
                                                   String detailIdentity,
                                                   DetailSyncPools pools) {
        Map<String, List<ButtonConfigDO>> newByCode = new LinkedHashMap<>();
        Set<Long> scopeSeenExistingIds = new HashSet<>();
        for (ButtonConfigDO bc : buttons) {
            if (bc == null) {
                continue;
            }
            String code = migration.resolveButtonCode(bc);
            if (!StringUtils.hasText(code)) {
                continue;
            }
            if (bc.getId() != null && pools.existingById().containsKey(bc.getId())
                    && !scopeSeenExistingIds.add(bc.getId())) {
                throw new BusinessException("同一作用域内按钮 ID(" + bc.getId() + ")重复引用，无法安全同步按钮权限");
            }
            newByCode.computeIfAbsent(code, ignored -> new ArrayList<>()).add(bc);
        }

        Map<String, Integer> prevCountByCode = new HashMap<>();
        if (previousButtons != null) {
            for (ButtonConfigDO prev : previousButtons) {
                if (prev == null) {
                    continue;
                }
                String code = migration.resolveButtonCode(prev);
                if (StringUtils.hasText(code)) {
                    prevCountByCode.merge(code, 1, Integer::sum);
                }
            }
        }

        for (Map.Entry<String, List<ButtonConfigDO>> entry : newByCode.entrySet()) {
            String buttonCode = entry.getKey();
            List<ButtonConfigDO> configList = entry.getValue();
            int unmatchedByIdCount = 0;
            for (ButtonConfigDO bc : configList) {
                if (bc.getId() == null || !pools.existingById().containsKey(bc.getId())) {
                    unmatchedByIdCount++;
                }
            }
            List<SysButton> dbList;
            if (detailTableIndex != null) {
                dbList = StringUtils.hasText(detailIdentity)
                        ? pools.detailIdentityMap().getOrDefault(
                        new DetailIdentityKey(buttonType, parentButtonId, detailIdentity, buttonCode), List.of())
                        : List.of();
            } else {
                dbList = pools.nonDetailExactMap().getOrDefault(
                        new NonDetailButtonKey(buttonType, parentButtonId, buttonCode), List.of());
            }
            int prevCount = prevCountByCode.getOrDefault(buttonCode, 0);
            if (unmatchedByIdCount > 0 && !dbList.isEmpty()
                    && (dbList.size() > 1 || configList.size() > 1 || prevCount > 1)) {
                throw new BusinessException("同一作用域下按钮编码(" + buttonCode
                        + ")存在重复配置或多条既有记录，无法按有效无冲突按钮 ID 唯一消歧，已拒绝同步以防误删或丢失权限");
            }
            if (detailTableIndex != null && configList.size() > 1 && unmatchedByIdCount > 0) {
                throw new BusinessException("同一从表内存在重复按钮编码(" + buttonCode
                        + ")且缺少有效无冲突按钮 ID 消歧，已拒绝同步");
            }
        }
    }

    private SysButton resolveMatchedSysButton(Long menuId, ButtonConfigDO buttonConfig, String buttonType,
                                              Long parentButtonId, Integer detailTableIndex, String detailIdentity,
                                              String legacyTableIdentity, String buttonCode,
                                              Map<Long, SysButton> existingById,
                                              Map<NonDetailButtonKey, List<SysButton>> nonDetailExactMap,
                                              Map<DetailIdentityKey, List<SysButton>> detailIdentityMap,
                                              Map<LegacyButtonKey, Deque<SysButton>> legacyNonDetailPool,
                                              Set<Long> retainedIds) {
        boolean targetIsDetail = detailTableIndex != null
                || LowCodeAccessService.BUTTON_DETAIL.equals(buttonType)
                || StringUtils.hasText(detailIdentity);

        // 1. 优先按按钮不可变 ID 匹配；若该 ID 存在于本菜单中但已被认领或与当前作用域/类型/父级/编码冲突，必须直接拒绝并回滚
        if (buttonConfig.getId() != null) {
            SysButton byId = existingById.get(buttonConfig.getId());
            if (byId != null) {
                if (retainedIds.contains(byId.getId())) {
                    throw new BusinessException("按钮 ID(" + byId.getId() + ")被多个配置按钮重复认领，已拒绝同步并回滚");
                }
                if (!Objects.equals(menuId, byId.getMenuId())
                        || !Objects.equals(buttonType, byId.getButtonType())
                        || !Objects.equals(parentButtonId, byId.getParentButtonId())
                        || !Objects.equals(buttonCode, byId.getButtonCode())) {
                    throw new BusinessException("按钮 ID(" + byId.getId() + ")与本菜单既有按钮类型、父级或编码冲突，已拒绝同步以防误删原按钮权限");
                }
                boolean existingIsDetail = migration.isDetailSysButton(byId);
                if (existingIsDetail != targetIsDetail) {
                    throw new BusinessException("按钮 ID(" + byId.getId() + ")与当前目标按钮的从表作用域冲突，已拒绝同步以防误删或串权");
                }
                if (targetIsDetail) {
                    String storedIdentity = LowCodeAccessService.extractDetailIdentityFromRemark(byId.getRemark());
                    if (StringUtils.hasText(storedIdentity)) {
                        boolean identityMatched = StringUtils.hasText(detailIdentity)
                                && (Objects.equals(detailIdentity, storedIdentity)
                                || (StringUtils.hasText(legacyTableIdentity)
                                && Objects.equals(legacyTableIdentity, storedIdentity)));
                        if (!identityMatched) {
                            throw new BusinessException("从表按钮 ID(" + byId.getId() + ")所属从表作用域(" + storedIdentity
                                    + ")与当前目标从表(" + detailIdentity + ")冲突，已拒绝跨表复用权限");
                        }
                    } else {
                        List<SysButton> boundCandidates = StringUtils.hasText(detailIdentity)
                                ? detailIdentityMap.getOrDefault(
                                new DetailIdentityKey(buttonType, parentButtonId, detailIdentity, buttonCode), List.of())
                                : List.of();
                        boolean boundToCurrentDetail = false;
                        for (SysButton candidate : boundCandidates) {
                            if (Objects.equals(candidate.getId(), byId.getId())) {
                                boundToCurrentDetail = true;
                                break;
                            }
                        }
                        if (!boundToCurrentDetail) {
                            throw new BusinessException("历史从表按钮 ID(" + byId.getId() + ")未绑定到当前目标从表("
                                    + detailIdentity + ")，已拒绝跨表复用权限");
                        }
                    }
                }
                return byId;
            }
            // 若该 ID 在本菜单 existingById 中不存在（例如跨环境覆盖导入/历史归档携带未碰撞 ID），继续按已校验的稳定身份唯一安全复用
        }

        // 2. 从表按钮 / 弹窗从表按钮：严禁仅凭可变 detailTableIndex 继承旧 ID，仅允许凭唯一稳定从表身份匹配
        if (detailTableIndex != null) {
            if (!StringUtils.hasText(detailIdentity)) {
                return null;
            }
            List<SysButton> candidates = detailIdentityMap.get(
                    new DetailIdentityKey(buttonType, parentButtonId, detailIdentity, buttonCode));
            if (candidates == null || candidates.isEmpty()) {
                return null;
            }
            if (candidates.size() > 1) {
                throw new BusinessException("从表作用域(" + detailIdentity + ")下按钮编码(" + buttonCode
                        + ")对应多条既有按钮记录，无法无歧义匹配，已拒绝同步并回滚");
            }
            SysButton byIdentity = candidates.get(0);
            if (retainedIds.contains(byIdentity.getId())) {
                throw new BusinessException("从表作用域(" + detailIdentity + ")下按钮编码(" + buttonCode
                        + ")重复认领同一既有按钮 ID(" + byIdentity.getId() + ")，已拒绝同步并回滚");
            }
            return byIdentity;
        }

        // 3. 主表按钮 / 弹窗主按钮（无可变从表下标）
        List<SysButton> candidates = nonDetailExactMap.get(new NonDetailButtonKey(buttonType, parentButtonId, buttonCode));
        if (candidates != null && candidates.size() > 1) {
            throw new BusinessException("同一作用域下按钮编码(" + buttonCode
                    + ")对应多条既有按钮记录，无法无歧义匹配，已拒绝同步并回滚");
        }
        SysButton matched = (candidates != null && candidates.size() == 1) ? candidates.get(0) : null;
        if (matched != null && retainedIds.contains(matched.getId())) {
            throw new BusinessException("同一作用域下按钮编码(" + buttonCode
                    + ")重复认领同一既有按钮 ID(" + matched.getId() + ")，已拒绝同步并回滚");
        }
        if (matched == null && parentButtonId != null) {
            Deque<SysButton> legacyQueue = legacyNonDetailPool.get(new LegacyButtonKey(buttonType, buttonCode));
            while (legacyQueue != null && !legacyQueue.isEmpty()) {
                SysButton candidate = legacyQueue.pollFirst();
                if (!retainedIds.contains(candidate.getId())) {
                    matched = candidate;
                    break;
                }
            }
        }
        return matched;
    }
}
