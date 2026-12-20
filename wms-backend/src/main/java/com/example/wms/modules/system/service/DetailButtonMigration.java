package com.example.wms.modules.system.service;

import com.example.wms.entity.SysButton;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.config.MenuConfigDO;
import com.example.wms.modules.system.dto.config.ButtonConfigDO;
import com.example.wms.modules.system.dto.config.DetailTableConfigDO;
import com.example.wms.modules.system.dto.config.ButtonPageConfigDO;
import com.example.wms.utils.SqlTableIdentifier;

import org.springframework.util.StringUtils;

import java.util.ArrayList;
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

/** 根据历史配置和已授权按钮匹配从表，保留可验证的从表标识。 */
final class DetailButtonMigration {
    record NonDetailButtonKey(String buttonType, Long parentButtonId, String buttonCode) {
    }

    record DetailIdentityKey(String buttonType, Long parentButtonId, String detailIdentity, String buttonCode) {
    }

    record DetailScopeOwnerKey(String buttonType, Long parentButtonId) {
    }

    record LegacyButtonKey(String buttonType, String buttonCode) {
    }

    record DetailSyncPools(
            Map<Long, SysButton> existingById,
            Map<NonDetailButtonKey, List<SysButton>> nonDetailExactMap,
            Map<DetailIdentityKey, List<SysButton>> detailIdentityMap,
            Map<LegacyButtonKey, Deque<SysButton>> legacyNonDetailPool,
            Map<DetailScopeOwnerKey, List<SysButton>> existingKeyScopedDetailByScope,
            Map<DetailScopeOwnerKey, List<SysButton>> legacyTableScopedDetailByScope,
            Map<DetailScopeOwnerKey, List<SysButton>> legacyUnscopedDetailByScope,
            Map<DetailScopeOwnerKey, List<SysButton>> legacyNullIndexDetailByScope,
            Set<String> globalUsedDetailKeys,
            Set<Long> retainedIds,
            boolean[] configMutated) {
    }

    boolean isDetailSysButton(SysButton button) {
        if (button == null) {
            return false;
        }
        String storedIdentity = LowCodeAccessService.extractDetailIdentityFromRemark(button.getRemark());
        return button.getDetailTableIndex() != null
                || LowCodeAccessService.BUTTON_DETAIL.equals(button.getButtonType())
                || StringUtils.hasText(storedIdentity);
    }

    void registerNonDetailButton(Map<NonDetailButtonKey, List<SysButton>> map,
                                         NonDetailButtonKey key,
                                         SysButton button) {
        if (key == null || button == null || button.getId() == null) {
            return;
        }
        List<SysButton> list = map.computeIfAbsent(key, ignored -> new ArrayList<>());
        for (SysButton existing : list) {
            if (Objects.equals(existing.getId(), button.getId())) {
                return;
            }
        }
        list.add(button);
    }

    void registerDetailIdentityButton(Map<DetailIdentityKey, List<SysButton>> map,
                                              DetailIdentityKey key,
                                              SysButton button) {
        if (key == null || button == null || button.getId() == null) {
            return;
        }
        List<SysButton> list = map.computeIfAbsent(key, ignored -> new ArrayList<>());
        for (SysButton existing : list) {
            if (Objects.equals(existing.getId(), button.getId())) {
                return;
            }
        }
        list.add(button);
    }

    record ReconciledDetailScope(
            Map<Integer, String> legacyTableIdentityByNewIdx,
            Map<Integer, DetailTableConfigDO> matchedOldDetailByNewIdx) {
    }

    void collectExistingConfigDetailKeys(MenuConfigDO config, Set<String> out) {
        if (config == null) {
            return;
        }
        collectButtonListDetailKeys(config.getButtonList(), out);
        collectDetailTableListKeys(config.getDetailTables(), out);
    }

    private void collectDetailTableListKeys(List<DetailTableConfigDO> detailTables, Set<String> out) {
        if (detailTables == null || detailTables.isEmpty()) {
            return;
        }
        for (DetailTableConfigDO detail : detailTables) {
            if (detail == null) {
                continue;
            }
            String k = trimToNull(detail.getDetailKey());
            if (k != null) {
                out.add(k);
            }
            collectButtonListDetailKeys(detail.getButtonList(), out);
        }
    }

    private void collectButtonListDetailKeys(List<ButtonConfigDO> buttons, Set<String> out) {
        if (buttons == null || buttons.isEmpty()) {
            return;
        }
        for (ButtonConfigDO button : buttons) {
            if (button == null || button.getPageConfig() == null) {
                continue;
            }
            ButtonPageConfigDO page = button.getPageConfig();
            collectButtonListDetailKeys(page.getButtonList(), out);
            collectDetailTableListKeys(page.getDetailTables(), out);
        }
    }

    private List<SysButton> filterUnretained(List<SysButton> buttons, Set<Long> retainedIds) {
        if (buttons == null || buttons.isEmpty()) {
            return List.of();
        }
        List<SysButton> result = new ArrayList<>();
        for (SysButton b : buttons) {
            if (b != null && b.getId() != null && !retainedIds.contains(b.getId())) {
                result.add(b);
            }
        }
        return result;
    }

    private String generateUniqueDetailKey(Set<String> scopeUsedKeys, Set<String> globalUsedDetailKeys) {
        String generated;
        do {
            generated = UUID.randomUUID().toString();
        } while (scopeUsedKeys.contains(generated) || globalUsedDetailKeys.contains(generated));
        scopeUsedKeys.add(generated);
        globalUsedDetailKeys.add(generated);
        return generated;
    }

    private void assignFreshDetailKeysWithoutHistory(List<DetailTableConfigDO> safeNew, DetailSyncPools pools) {
        Set<String> scopeUsedKeys = new HashSet<>();
        for (DetailTableConfigDO detail : safeNew) {
            if (detail == null) {
                continue;
            }
            String rawKey = detail.getDetailKey();
            String trimmed = trimToNull(rawKey);
            if (trimmed != null && scopeUsedKeys.add(trimmed)) {
                pools.globalUsedDetailKeys().add(trimmed);
                if (!trimmed.equals(rawKey)) {
                    detail.setDetailKey(trimmed);
                    pools.configMutated()[0] = true;
                }
            } else {
                detail.setDetailKey(generateUniqueDetailKey(scopeUsedKeys, pools.globalUsedDetailKeys()));
                pools.configMutated()[0] = true;
            }
        }
    }

    ReconciledDetailScope reconcileAndPrepareDetailScope(
            String buttonType, Long parentButtonId,
            List<DetailTableConfigDO> newDetailTables,
            List<DetailTableConfigDO> oldDetailTables,
            DetailSyncPools pools) {
        List<DetailTableConfigDO> safeNew = newDetailTables == null ? List.of() : newDetailTables;
        if (safeNew.isEmpty()) {
            return new ReconciledDetailScope(Map.of(), Map.of());
        }

        DetailScopeOwnerKey scopeKey = new DetailScopeOwnerKey(buttonType, parentButtonId);
        List<SysButton> keyScopedButtons = filterUnretained(pools.existingKeyScopedDetailByScope().get(scopeKey), pools.retainedIds());
        List<SysButton> tableScopedButtons = filterUnretained(pools.legacyTableScopedDetailByScope().get(scopeKey), pools.retainedIds());
        List<SysButton> indexedUnscopedButtons = filterUnretained(pools.legacyUnscopedDetailByScope().get(scopeKey), pools.retainedIds());
        List<SysButton> nullIndexUnscopedButtons = filterUnretained(pools.legacyNullIndexDetailByScope().get(scopeKey), pools.retainedIds());
        boolean hasAnyExisting = !keyScopedButtons.isEmpty() || !tableScopedButtons.isEmpty()
                || !indexedUnscopedButtons.isEmpty() || !nullIndexUnscopedButtons.isEmpty();

        if (!hasAnyExisting && (oldDetailTables == null || oldDetailTables.isEmpty())) {
            assignFreshDetailKeysWithoutHistory(safeNew, pools);
            return new ReconciledDetailScope(Map.of(), Map.of());
        }

        if (oldDetailTables != null) {
            return reconcileWithPreviousConfig(
                    buttonType, parentButtonId, safeNew, oldDetailTables,
                    keyScopedButtons, tableScopedButtons, indexedUnscopedButtons, nullIndexUnscopedButtons, pools);
        }

        return reconcileWithoutPreviousConfig(
                buttonType, parentButtonId, safeNew,
                keyScopedButtons, tableScopedButtons, indexedUnscopedButtons, nullIndexUnscopedButtons, pools);
    }

    private ReconciledDetailScope reconcileWithPreviousConfig(
            String buttonType, Long parentButtonId,
            List<DetailTableConfigDO> safeNew,
            List<DetailTableConfigDO> oldDetails,
            List<SysButton> keyScopedButtons,
            List<SysButton> tableScopedButtons,
            List<SysButton> indexedUnscopedButtons,
            List<SysButton> nullIndexUnscopedButtons,
            DetailSyncPools pools) {
        Map<Integer, List<SysButton>> oldButtonsByOldIdx = new LinkedHashMap<>();
        Map<Integer, String> persistedKeyByOldIdx = new LinkedHashMap<>();
        Map<Long, Integer> buttonIdToOldIdx = new HashMap<>();
        List<SysButton> orphanKeyScoped = new ArrayList<>();
        List<SysButton> orphanTableScoped = new ArrayList<>();

        // 1. 将现存所有从表按钮归属到旧配置从表（含 key:K、table:T、有下标无备注、以及 detail_table_index==null 真实历史基线）
        for (SysButton btn : keyScopedButtons) {
            String stored = LowCodeAccessService.extractDetailIdentityFromRemark(btn.getRemark());
            String k = stored == null ? null : trimToNull(stored.substring("key:".length()));
            if (k == null) {
                orphanKeyScoped.add(btn);
                continue;
            }
            List<Integer> matches = findIndicesByDetailKey(oldDetails, k);
            if (matches.size() == 1) {
                int oi = matches.get(0);
                bindPersistedKeyToOldIdx(persistedKeyByOldIdx, oi, k);
                oldButtonsByOldIdx.computeIfAbsent(oi, ignored -> new ArrayList<>()).add(btn);
                buttonIdToOldIdx.put(btn.getId(), oi);
            } else if (matches.size() > 1) {
                throw new BusinessException("旧配置中存在多个相同 detailKey(" + k + ") 的从表，无法自动迁移按钮权限");
            } else {
                List<Integer> idMatches = findDetailIndicesByButtonId(oldDetails, btn.getId(), btn.getButtonCode());
                if (idMatches.size() == 1) {
                    int oi = idMatches.get(0);
                    bindPersistedKeyToOldIdx(persistedKeyByOldIdx, oi, k);
                    oldButtonsByOldIdx.computeIfAbsent(oi, ignored -> new ArrayList<>()).add(btn);
                    buttonIdToOldIdx.put(btn.getId(), oi);
                } else {
                    orphanKeyScoped.add(btn);
                }
            }
        }

        for (SysButton btn : tableScopedButtons) {
            String stored = LowCodeAccessService.extractDetailIdentityFromRemark(btn.getRemark());
            String tbl = stored == null ? null : trimToNull(stored.substring("table:".length()));
            if (tbl == null) {
                orphanTableScoped.add(btn);
                continue;
            }
            List<Integer> matches = findIndicesByField(oldDetails, DetailTableConfigDO::getTableName, tbl);
            if (matches.size() == 1) {
                int oi = matches.get(0);
                oldButtonsByOldIdx.computeIfAbsent(oi, ignored -> new ArrayList<>()).add(btn);
                buttonIdToOldIdx.put(btn.getId(), oi);
            } else if (matches.size() > 1) {
                List<Integer> idMatches = findDetailIndicesByButtonId(oldDetails, btn.getId(), btn.getButtonCode());
                idMatches.retainAll(matches);
                if (idMatches.size() == 1) {
                    int oi = idMatches.get(0);
                    oldButtonsByOldIdx.computeIfAbsent(oi, ignored -> new ArrayList<>()).add(btn);
                    buttonIdToOldIdx.put(btn.getId(), oi);
                } else {
                    throw new BusinessException("存在多个同名从表(" + tbl + ")，历史从表按钮权限无法无歧义迁移，请先补齐唯一 detailKey 或人工迁移");
                }
            } else {
                orphanTableScoped.add(btn);
            }
        }

        for (SysButton btn : indexedUnscopedButtons) {
            Integer oi = btn.getDetailTableIndex();
            if (oi == null || oi < 0 || oi >= oldDetails.size()) {
                throw new BusinessException("历史从表按钮索引超出旧配置范围，无法自动迁移，请先人工迁移按钮权限");
            }
            oldButtonsByOldIdx.computeIfAbsent(oi, ignored -> new ArrayList<>()).add(btn);
            buttonIdToOldIdx.put(btn.getId(), oi);
        }

        // P1 #1: 真实基线 detail_table_index == null 的历史从表按钮，必须结合 oldConfig 与 id/buttonCode 验证唯一归属
        for (SysButton btn : nullIndexUnscopedButtons) {
            List<Integer> idMatches = findDetailIndicesByButtonId(oldDetails, btn.getId(), btn.getButtonCode());
            if (idMatches.size() == 1) {
                int oi = idMatches.get(0);
                oldButtonsByOldIdx.computeIfAbsent(oi, ignored -> new ArrayList<>()).add(btn);
                buttonIdToOldIdx.put(btn.getId(), oi);
            } else if (idMatches.size() > 1) {
                throw new BusinessException("历史从表按钮 ID 在旧配置中归属不唯一，无法自动迁移，请先人工迁移按钮权限");
            } else {
                List<Integer> codeMatches = findDetailIndicesByButtonCode(oldDetails, btn.getButtonCode());
                if (codeMatches.size() == 1) {
                    int oi = codeMatches.get(0);
                    oldButtonsByOldIdx.computeIfAbsent(oi, ignored -> new ArrayList<>()).add(btn);
                    buttonIdToOldIdx.put(btn.getId(), oi);
                } else if (codeMatches.size() > 1) {
                    throw new BusinessException("历史从表按钮(" + btn.getButtonCode() + ")在旧配置中匹配多个从表，无法唯一判定归属，请先人工迁移按钮权限");
                } else {
                    throw new BusinessException("无法在旧配置中确定历史从表按钮(" + btn.getButtonCode() + ")的归属，无法自动迁移，请先人工迁移按钮权限");
                }
            }
        }

        // 2. 提取旧从表有效 detailKey，并在生成任何新 UUID 前校验新配置中的重复 detailKey
        String[] effectiveOldKeys = new String[oldDetails.size()];
        Map<String, Integer> oldKeyCounts = new HashMap<>();
        for (int oi = 0; oi < oldDetails.size(); oi++) {
            String ok = persistedKeyByOldIdx.get(oi);
            if (ok == null && oldDetails.get(oi) != null) {
                ok = trimToNull(oldDetails.get(oi).getDetailKey());
            }
            effectiveOldKeys[oi] = ok;
            if (ok != null) {
                oldKeyCounts.merge(ok, 1, Integer::sum);
            }
        }

        String[] effectiveNewKeys = new String[safeNew.size()];
        Map<String, List<Integer>> newIndicesByKey = new LinkedHashMap<>();
        for (int ni = 0; ni < safeNew.size(); ni++) {
            DetailTableConfigDO nd = safeNew.get(ni);
            String nk = nd == null ? null : trimToNull(nd.getDetailKey());
            effectiveNewKeys[ni] = nk;
            if (nk != null) {
                newIndicesByKey.computeIfAbsent(nk, ignored -> new ArrayList<>()).add(ni);
            }
        }

        for (Map.Entry<String, List<Integer>> entry : newIndicesByKey.entrySet()) {
            String dupKey = entry.getKey();
            List<Integer> dupIndices = entry.getValue();
            if (dupIndices.size() <= 1) {
                continue;
            }
            Integer ownerOldIdx = findUniqueOldIdxByKey(effectiveOldKeys, oldKeyCounts, dupKey);
            if (ownerOldIdx != null) {
                boolean hasPersisted = !oldButtonsByOldIdx.getOrDefault(ownerOldIdx, List.of()).isEmpty();
                int winnerNi = disambiguateDuplicateKeyOwner(
                        ownerOldIdx, oldDetails.get(ownerOldIdx), dupIndices, safeNew,
                        buttonIdToOldIdx, buttonType, parentButtonId, pools);
                if (winnerNi >= 0) {
                    for (int ni : dupIndices) {
                        if (ni != winnerNi) {
                            effectiveNewKeys[ni] = null;
                        }
                    }
                } else if (hasPersisted) {
                    throw new BusinessException("存在重复的从表 detailKey(" + dupKey + ")，无法无歧义确定原从表归属，请先修正为唯一 detailKey");
                } else {
                    for (int idx = 1; idx < dupIndices.size(); idx++) {
                        effectiveNewKeys[dupIndices.get(idx)] = null;
                    }
                }
            } else {
                List<SysButton> orphanForKey = filterByKeyIdentity(orphanKeyScoped, dupKey);
                if (!orphanForKey.isEmpty()) {
                    int winnerNi = disambiguateDuplicateKeyByButtons(orphanForKey, dupIndices, safeNew);
                    if (winnerNi >= 0) {
                        for (int ni : dupIndices) {
                            if (ni != winnerNi) {
                                effectiveNewKeys[ni] = null;
                            }
                        }
                    } else {
                        throw new BusinessException("存在重复的从表 detailKey(" + dupKey + ")，已有从表按钮权限无法确定归属，请先修正为唯一 detailKey");
                    }
                } else {
                    for (int idx = 1; idx < dupIndices.size(); idx++) {
                        effectiveNewKeys[dupIndices.get(idx)] = null;
                    }
                }
            }
        }

        // 3. 建立旧→新 1-to-1 映射（Pass 1: 唯一 detailKey；Pass 2: 唯一归属旧从表的按钮 ID；Pass 3: 严格可验证实体特征；绝不做单从表 0->0 特判）
        Map<Integer, Integer> oldToNew = new LinkedHashMap<>();
        Map<Integer, Integer> newToOld = new LinkedHashMap<>();

        for (int oi = 0; oi < oldDetails.size(); oi++) {
            String ok = effectiveOldKeys[oi];
            if (ok == null || !Integer.valueOf(1).equals(oldKeyCounts.get(ok))) {
                continue;
            }
            List<Integer> matches = new ArrayList<>();
            for (int ni = 0; ni < safeNew.size(); ni++) {
                if (ok.equals(effectiveNewKeys[ni])) {
                    matches.add(ni);
                }
            }
            if (matches.size() == 1) {
                int ni = matches.get(0);
                oldToNew.put(oi, ni);
                newToOld.put(ni, oi);
            }
        }

        for (int ni = 0; ni < safeNew.size(); ni++) {
            DetailTableConfigDO nd = safeNew.get(ni);
            if (nd == null || nd.getButtonList() == null) {
                continue;
            }
            String explicitNewKey = trimToNull(nd.getDetailKey());
            for (ButtonConfigDO bc : nd.getButtonList()) {
                if (bc == null || bc.getId() == null) {
                    continue;
                }
                SysButton existing = pools.existingById().get(bc.getId());
                if (existing == null) {
                    continue;
                }
                if (pools.retainedIds().contains(existing.getId())) {
                    throw new BusinessException("按钮 ID(" + existing.getId() + ")被多个配置按钮重复引用，无法安全同步按钮权限");
                }
                if (!Objects.equals(buttonType, existing.getButtonType())
                        || !Objects.equals(parentButtonId, existing.getParentButtonId())
                        || !Objects.equals(resolveButtonCode(bc), existing.getButtonCode())
                        || !isDetailSysButton(existing)) {
                    throw new BusinessException("从表按钮 ID(" + existing.getId() + ")与既有按钮类型、父级、作用域或编码冲突，无法安全同步按钮权限");
                }
                String storedIdentity = LowCodeAccessService.extractDetailIdentityFromRemark(existing.getRemark());
                String storedKey = storedIdentity != null && storedIdentity.startsWith("key:")
                        ? trimToNull(storedIdentity.substring("key:".length())) : null;
                String storedTable = storedIdentity != null && storedIdentity.startsWith("table:")
                        ? trimToNull(storedIdentity.substring("table:".length())) : null;

                Integer ownerOldIdx = buttonIdToOldIdx.get(existing.getId());
                if (ownerOldIdx == null) {
                    if (storedKey != null && explicitNewKey != null && !storedKey.equals(explicitNewKey)) {
                        throw new BusinessException("新从表显式 detailKey(" + explicitNewKey + ")与携带的既有按钮 ID("
                                + existing.getId() + ")所属 detailKey(" + storedKey + ")冲突，禁止跨表继承按钮权限");
                    }
                    if (storedTable != null && tableIdentityContradicts(storedTable, nd)) {
                        throw new BusinessException("新从表与携带的既有按钮 ID(" + existing.getId() + ")所属历史表("
                                + storedTable + ")实体特征矛盾，禁止跨表继承按钮权限");
                    }
                    continue;
                }

                String oldKey = effectiveOldKeys[ownerOldIdx] != null ? effectiveOldKeys[ownerOldIdx] : storedKey;
                if (oldKey != null && explicitNewKey != null && !oldKey.equals(explicitNewKey)) {
                    throw new BusinessException("新从表显式 detailKey(" + explicitNewKey + ")与携带的既有按钮 ID("
                            + existing.getId() + ")所属旧从表 detailKey(" + oldKey + ")冲突，禁止跨表继承按钮权限");
                }
                boolean matchedByExplicitSameKey = oldKey != null && oldKey.equals(explicitNewKey);
                if (!matchedByExplicitSameKey) {
                    if (!detailEntitiesPositivelySame(oldDetails.get(ownerOldIdx), nd)) {
                        throw new BusinessException("新从表与携带的既有按钮 ID(" + existing.getId()
                                + ")所属旧从表无法证明为同一实体，禁止跨表继承按钮权限");
                    }
                    if (storedTable != null && tableIdentityContradicts(storedTable, nd)) {
                        throw new BusinessException("新从表与携带的既有按钮 ID(" + existing.getId() + ")所属历史表("
                                + storedTable + ")实体特征矛盾，禁止跨表继承按钮权限");
                    }
                }
                if (oldToNew.containsKey(ownerOldIdx) && !oldToNew.get(ownerOldIdx).equals(ni)) {
                    throw new BusinessException("历史从表按钮 ID 跨越多个新从表，无法自动迁移，请先人工迁移按钮权限");
                }
                if (newToOld.containsKey(ni) && !newToOld.get(ni).equals(ownerOldIdx)) {
                    throw new BusinessException("存在多个历史从表映射到同一目标从表，无法自动迁移，请先补齐唯一 detailKey 或人工迁移");
                }
                oldToNew.put(ownerOldIdx, ni);
                newToOld.put(ni, ownerOldIdx);
            }
        }

        for (int oi = 0; oi < oldDetails.size(); oi++) {
            if (oldToNew.containsKey(oi)) {
                continue;
            }
            boolean hasPersisted = !oldButtonsByOldIdx.getOrDefault(oi, List.of()).isEmpty();
            int matchedNi = resolveStrictEntityFeatureMatch(
                    oldDetails.get(oi), oldDetails, safeNew, hasPersisted, effectiveOldKeys[oi]);
            if (matchedNi >= 0) {
                if (newToOld.containsKey(matchedNi)) {
                    if (hasPersisted) {
                        throw new BusinessException("存在多个历史从表映射到同一目标从表，无法自动迁移，请先补齐唯一 detailKey 或人工迁移");
                    }
                    continue;
                }
                oldToNew.put(oi, matchedNi);
                newToOld.put(matchedNi, oi);
            }
        }

        // 4. 校验所有未映射的已落库从表按钮与孤儿按钮：存在未覆盖的新从表时无法区分编辑与替换，必须显式拒绝并回滚
        Set<Integer> accountedNew = new HashSet<>(newToOld.keySet());
        Map<Integer, String> orphanPreservedKeyByNewIdx = new HashMap<>();
        Map<Integer, List<SysButton>> orphanTableMatchesByNewIdx = new HashMap<>();

        List<SysButton> unmatchedOrphanKey = new ArrayList<>();
        for (SysButton btn : orphanKeyScoped) {
            String stored = LowCodeAccessService.extractDetailIdentityFromRemark(btn.getRemark());
            String k = stored == null ? null : trimToNull(stored.substring("key:".length()));
            int matchedNi = -1;
            if (k != null) {
                for (int ni = 0; ni < safeNew.size(); ni++) {
                    if (k.equals(effectiveNewKeys[ni])) {
                        matchedNi = ni;
                        break;
                    }
                }
            }
            if (matchedNi < 0) {
                List<Integer> idMatches = findDetailIndicesByButtonId(safeNew, btn.getId(), btn.getButtonCode());
                if (idMatches.size() == 1) {
                    matchedNi = idMatches.get(0);
                    DetailTableConfigDO targetDetail = safeNew.get(matchedNi);
                    String explicitNewKey = targetDetail == null ? null : trimToNull(targetDetail.getDetailKey());
                    if (k != null && explicitNewKey != null && !k.equals(explicitNewKey)) {
                        throw new BusinessException("新从表显式 detailKey(" + explicitNewKey + ")与携带的既有按钮 ID("
                                + btn.getId() + ")所属 detailKey(" + k + ")冲突，禁止跨表继承按钮权限");
                    }
                    if (k != null && explicitNewKey == null) {
                        DetailTableConfigDO oldDetail = findDetailByKey(oldDetails, k);
                        if (oldDetail == null || !detailEntitiesPositivelySame(oldDetail, targetDetail)) {
                            throw new BusinessException("新从表与携带的既有按钮 ID(" + btn.getId()
                                    + ")所属旧从表无法证明为同一实体，禁止跨表继承按钮权限");
                        }
                    }
                    if (newToOld.containsKey(matchedNi)) {
                        throw new BusinessException("存在多个历史从表映射到同一目标从表，无法自动迁移，请先补齐唯一 detailKey 或人工迁移");
                    }
                    if (k != null) {
                        String existingPreserved = orphanPreservedKeyByNewIdx.get(matchedNi);
                        if (existingPreserved != null && !existingPreserved.equals(k)) {
                            throw new BusinessException("存在多个历史从表映射到同一目标从表，无法自动迁移，请先补齐唯一 detailKey 或人工迁移");
                        }
                        orphanPreservedKeyByNewIdx.put(matchedNi, k);
                    }
                } else if (idMatches.size() > 1) {
                    throw new BusinessException("历史从表按钮 ID 跨越多个新从表，无法自动迁移，请先人工迁移按钮权限");
                }
            }
            if (matchedNi >= 0) {
                accountedNew.add(matchedNi);
            } else {
                unmatchedOrphanKey.add(btn);
            }
        }

        List<SysButton> unmatchedOrphanTable = new ArrayList<>();
        for (SysButton btn : orphanTableScoped) {
            String stored = LowCodeAccessService.extractDetailIdentityFromRemark(btn.getRemark());
            String tbl = stored == null ? null : trimToNull(stored.substring("table:".length()));
            List<Integer> idMatches = findDetailIndicesByButtonId(safeNew, btn.getId(), btn.getButtonCode());
            if (idMatches.size() == 1) {
                int ni = idMatches.get(0);
                if (tbl != null && historicalTableContradicts(tbl, safeNew.get(ni))) {
                    throw new BusinessException("新从表与携带的既有按钮 ID(" + btn.getId() + ")所属历史表("
                            + tbl + ")实体特征矛盾，禁止跨表继承按钮权限");
                }
                accountedNew.add(ni);
                orphanTableMatchesByNewIdx.computeIfAbsent(ni, ignored -> new ArrayList<>()).add(btn);
                continue;
            }
            if (idMatches.size() > 1) {
                throw new BusinessException("历史从表按钮 ID 在配置中归属不唯一，无法自动迁移，请先人工迁移按钮权限");
            }
            List<Integer> matches = tbl == null ? List.of() : findIndicesByField(safeNew, DetailTableConfigDO::getTableName, tbl);
            if (matches.size() == 1) {
                int ni = matches.get(0);
                if (historicalTableContradicts(tbl, safeNew.get(ni))) {
                    throw new BusinessException("新从表与历史表(" + tbl + ")实体特征矛盾，禁止仅凭表名迁移按钮权限");
                }
                accountedNew.add(ni);
                orphanTableMatchesByNewIdx.computeIfAbsent(ni, ignored -> new ArrayList<>()).add(btn);
            } else if (matches.size() > 1) {
                throw new BusinessException("存在多个同名从表(" + tbl + ")，历史从表按钮权限无法无歧义迁移，请先补齐唯一 detailKey 或人工迁移");
            } else {
                unmatchedOrphanTable.add(btn);
            }
        }

        List<Integer> unmatchedPersistedOldIndices = new ArrayList<>();
        for (int oi = 0; oi < oldDetails.size(); oi++) {
            if (!oldToNew.containsKey(oi) && !oldButtonsByOldIdx.getOrDefault(oi, List.of()).isEmpty()) {
                unmatchedPersistedOldIndices.add(oi);
            }
        }

        if ((!unmatchedPersistedOldIndices.isEmpty() || !unmatchedOrphanKey.isEmpty() || !unmatchedOrphanTable.isEmpty())
                && accountedNew.size() < safeNew.size()) {
            throw new BusinessException("旧从表存在已落库的按钮权限，变更后无法可靠区分编辑同一从表还是替换为新从表，请先保留原 detailKey 或人工迁移按钮权限");
        }

        // 5. 在分配新 UUID 前优先保留原从表 detailKey（含回滚旧归档、覆盖导入、缺键/改键更新场景）
        Set<String> scopeUsedKeys = new HashSet<>();
        for (Map.Entry<Integer, Integer> entry : oldToNew.entrySet()) {
            int oi = entry.getKey();
            int ni = entry.getValue();
            DetailTableConfigDO nd = safeNew.get(ni);
            if (nd == null) {
                continue;
            }
            String preservedKey = persistedKeyByOldIdx.get(oi);
            if (preservedKey == null && oldDetails.get(oi) != null) {
                preservedKey = trimToNull(oldDetails.get(oi).getDetailKey());
            }
            if (preservedKey == null) {
                preservedKey = effectiveNewKeys[ni];
            }
            if (preservedKey != null && scopeUsedKeys.add(preservedKey)) {
                pools.globalUsedDetailKeys().add(preservedKey);
                if (!preservedKey.equals(nd.getDetailKey())) {
                    nd.setDetailKey(preservedKey);
                    pools.configMutated()[0] = true;
                }
            } else {
                nd.setDetailKey(generateUniqueDetailKey(scopeUsedKeys, pools.globalUsedDetailKeys()));
                pools.configMutated()[0] = true;
            }
        }

        for (int ni = 0; ni < safeNew.size(); ni++) {
            if (newToOld.containsKey(ni)) {
                continue;
            }
            DetailTableConfigDO nd = safeNew.get(ni);
            if (nd == null) {
                continue;
            }
            String candidate = orphanPreservedKeyByNewIdx.getOrDefault(ni, effectiveNewKeys[ni]);
            if (candidate != null && scopeUsedKeys.add(candidate)) {
                pools.globalUsedDetailKeys().add(candidate);
                if (!candidate.equals(nd.getDetailKey())) {
                    nd.setDetailKey(candidate);
                    pools.configMutated()[0] = true;
                }
            } else {
                nd.setDetailKey(generateUniqueDetailKey(scopeUsedKeys, pools.globalUsedDetailKeys()));
                pools.configMutated()[0] = true;
            }
        }

        // 6. 将映射后的历史从表按钮绑定到目标从表的 key:<detailKey> 身份，实现原位更新保留 ID、状态与授权
        Map<Integer, String> legacyTableIdentityByNewIdx = new HashMap<>();
        Map<Integer, DetailTableConfigDO> matchedOldDetailByNewIdx = new HashMap<>();
        for (Map.Entry<Integer, Integer> entry : oldToNew.entrySet()) {
            int oi = entry.getKey();
            int ni = entry.getValue();
            DetailTableConfigDO target = safeNew.get(ni);
            if (target == null) {
                continue;
            }
            matchedOldDetailByNewIdx.put(ni, oldDetails.get(oi));
            String newIdentity = "key:" + target.getDetailKey();
            for (SysButton btn : oldButtonsByOldIdx.getOrDefault(oi, List.of())) {
                String stored = LowCodeAccessService.extractDetailIdentityFromRemark(btn.getRemark());
                if (stored != null && stored.startsWith("table:")) {
                    legacyTableIdentityByNewIdx.putIfAbsent(ni, stored);
                }
                registerDetailIdentityButton(
                        pools.detailIdentityMap(),
                        new DetailIdentityKey(buttonType, parentButtonId, newIdentity, btn.getButtonCode()),
                        btn);
            }
        }

        for (Map.Entry<Integer, List<SysButton>> entry : orphanTableMatchesByNewIdx.entrySet()) {
            DetailTableConfigDO target = safeNew.get(entry.getKey());
            if (target == null) {
                continue;
            }
            String newIdentity = "key:" + target.getDetailKey();
            for (SysButton btn : entry.getValue()) {
                String stored = LowCodeAccessService.extractDetailIdentityFromRemark(btn.getRemark());
                if (stored != null && stored.startsWith("table:")) {
                    legacyTableIdentityByNewIdx.putIfAbsent(entry.getKey(), stored);
                }
                registerDetailIdentityButton(
                        pools.detailIdentityMap(),
                        new DetailIdentityKey(buttonType, parentButtonId, newIdentity, btn.getButtonCode()),
                        btn);
            }
        }

        return new ReconciledDetailScope(legacyTableIdentityByNewIdx, matchedOldDetailByNewIdx);
    }

    private ReconciledDetailScope reconcileWithoutPreviousConfig(
            String buttonType, Long parentButtonId,
            List<DetailTableConfigDO> safeNew,
            List<SysButton> keyScopedButtons,
            List<SysButton> tableScopedButtons,
            List<SysButton> indexedUnscopedButtons,
            List<SysButton> nullIndexUnscopedButtons,
            DetailSyncPools pools) {
        // 0. 预检新从表携带的既有按钮 ID，严禁跨作用域碰撞、覆盖显式 detailKey 冲突或矛盾表身份
        validateNewDetailButtonIdsWithoutPreviousConfig(buttonType, parentButtonId, safeNew, pools);

        Map<String, List<SysButton>> existingByKey = new LinkedHashMap<>();
        for (SysButton btn : keyScopedButtons) {
            String stored = LowCodeAccessService.extractDetailIdentityFromRemark(btn.getRemark());
            String k = stored == null ? null : trimToNull(stored.substring("key:".length()));
            if (k != null) {
                existingByKey.computeIfAbsent(k, ignored -> new ArrayList<>()).add(btn);
            }
        }

        String[] effectiveNewKeys = new String[safeNew.size()];
        Map<String, List<Integer>> newIndicesByKey = new LinkedHashMap<>();
        for (int ni = 0; ni < safeNew.size(); ni++) {
            DetailTableConfigDO nd = safeNew.get(ni);
            String nk = nd == null ? null : trimToNull(nd.getDetailKey());
            effectiveNewKeys[ni] = nk;
            if (nk != null) {
                newIndicesByKey.computeIfAbsent(nk, ignored -> new ArrayList<>()).add(ni);
            }
        }

        // 1. 校验重复 detailKey（若命中已落库 key:K 且无法凭按钮 ID 唯一消歧，直接拒绝）
        for (Map.Entry<String, List<Integer>> entry : newIndicesByKey.entrySet()) {
            String dupKey = entry.getKey();
            List<Integer> dupIndices = entry.getValue();
            if (dupIndices.size() <= 1) {
                continue;
            }
            List<SysButton> persistedForKey = existingByKey.get(dupKey);
            if (persistedForKey != null && !persistedForKey.isEmpty()) {
                int winnerNi = disambiguateDuplicateKeyByButtons(persistedForKey, dupIndices, safeNew);
                if (winnerNi >= 0) {
                    for (int ni : dupIndices) {
                        if (ni != winnerNi) {
                            effectiveNewKeys[ni] = null;
                        }
                    }
                } else {
                    throw new BusinessException("存在重复的从表 detailKey(" + dupKey + ")，已有从表按钮权限无法确定归属，请先修正为唯一 detailKey");
                }
            } else {
                for (int idx = 1; idx < dupIndices.size(); idx++) {
                    effectiveNewKeys[dupIndices.get(idx)] = null;
                }
            }
        }

        // 2. 匹配已落库的 key:K 按钮，防止缺键/改键静默生成新 UUID 导致丢权
        Set<Integer> accountedNew = new HashSet<>();
        Map<Integer, String> preservedKeyByNewIdx = new HashMap<>();
        List<String> unmatchedExistingKeys = new ArrayList<>();
        for (Map.Entry<String, List<SysButton>> entry : existingByKey.entrySet()) {
            String k = entry.getKey();
            List<SysButton> btns = entry.getValue();
            int matchedNi = -1;
            for (int ni = 0; ni < safeNew.size(); ni++) {
                if (k.equals(effectiveNewKeys[ni])) {
                    matchedNi = ni;
                    break;
                }
            }
            if (matchedNi < 0) {
                Set<Integer> idTargets = new LinkedHashSet<>();
                for (SysButton btn : btns) {
                    List<Integer> idMatches = findDetailIndicesByButtonId(safeNew, btn.getId(), btn.getButtonCode());
                    if (idMatches.size() > 1) {
                        throw new BusinessException("历史从表按钮 ID 跨越多个新从表或重复出现，无法自动迁移，请先人工迁移按钮权限");
                    }
                    idTargets.addAll(idMatches);
                }
                if (idTargets.size() == 1) {
                    matchedNi = idTargets.iterator().next();
                    DetailTableConfigDO targetDetail = safeNew.get(matchedNi);
                    String explicitNewKey = targetDetail == null ? null : trimToNull(targetDetail.getDetailKey());
                    if (explicitNewKey != null && !k.equals(explicitNewKey)) {
                        throw new BusinessException("新从表显式 detailKey(" + explicitNewKey + ")与携带的既有按钮所属 detailKey("
                                + k + ")冲突，禁止跨表继承按钮权限");
                    }
                } else if (idTargets.size() > 1) {
                    throw new BusinessException("历史从表按钮 ID 跨越多个新从表，无法自动迁移，请先人工迁移按钮权限");
                }
            }
            if (matchedNi >= 0) {
                if (preservedKeyByNewIdx.containsKey(matchedNi) && !preservedKeyByNewIdx.get(matchedNi).equals(k)) {
                    throw new BusinessException("存在多个历史从表映射到同一目标从表，无法自动迁移，请先补齐唯一 detailKey 或人工迁移");
                }
                preservedKeyByNewIdx.put(matchedNi, k);
                accountedNew.add(matchedNi);
            } else {
                unmatchedExistingKeys.add(k);
            }
        }

        // 3. 匹配历史 table:T、有下标无备注及 detail_table_index==null 按钮
        Map<Integer, List<SysButton>> migratedButtonsByNewIdx = new LinkedHashMap<>();
        List<SysButton> unmatchedTableScoped = new ArrayList<>();
        for (SysButton btn : tableScopedButtons) {
            String stored = LowCodeAccessService.extractDetailIdentityFromRemark(btn.getRemark());
            String tbl = stored == null ? null : trimToNull(stored.substring("table:".length()));
            List<Integer> idMatches = findDetailIndicesByButtonId(safeNew, btn.getId(), btn.getButtonCode());
            if (idMatches.size() == 1) {
                int ni = idMatches.get(0);
                if (tbl != null && historicalTableContradicts(tbl, safeNew.get(ni))) {
                    throw new BusinessException("新从表与携带的既有按钮 ID(" + btn.getId() + ")所属历史表("
                            + tbl + ")实体特征矛盾，禁止跨表继承按钮权限");
                }
                migratedButtonsByNewIdx.computeIfAbsent(ni, ignored -> new ArrayList<>()).add(btn);
                accountedNew.add(ni);
                continue;
            }
            if (idMatches.size() > 1) {
                throw new BusinessException("历史从表按钮 ID 在配置中归属不唯一，无法自动迁移，请先人工迁移按钮权限");
            }
            List<Integer> matches = tbl == null ? List.of() : findIndicesByField(safeNew, DetailTableConfigDO::getTableName, tbl);
            if (matches.size() == 1) {
                int ni = matches.get(0);
                if (historicalTableContradicts(tbl, safeNew.get(ni))) {
                    throw new BusinessException("新从表与历史表(" + tbl + ")实体特征矛盾，禁止仅凭表名迁移按钮权限");
                }
                migratedButtonsByNewIdx.computeIfAbsent(ni, ignored -> new ArrayList<>()).add(btn);
                accountedNew.add(ni);
            } else if (matches.size() > 1) {
                throw new BusinessException("存在多个同名从表(" + tbl + ")，历史从表按钮权限无法无歧义迁移，请先补齐唯一 detailKey 或人工迁移");
            } else {
                unmatchedTableScoped.add(btn);
            }
        }

        // 3.1 无旧配置快照时的 indexedUnscopedButtons：
        // 严禁按 oldIndex 直接选择 currentDetails.get(oldIndex) 迁移；仅允许当前配置按钮显式携带无冲突的匹配 button.id 且目标唯一
        Map<Integer, Set<Integer>> anchorOldToNew = new LinkedHashMap<>();
        Set<Integer> claimedByIndexed = new HashSet<>();
        for (SysButton btn : indexedUnscopedButtons) {
            List<Integer> idMatches = findDetailIndicesByButtonId(safeNew, btn.getId(), btn.getButtonCode());
            if (idMatches.size() == 1) {
                int targetNi = idMatches.get(0);
                anchorOldToNew.computeIfAbsent(btn.getDetailTableIndex(), ignored -> new LinkedHashSet<>()).add(targetNi);
                migratedButtonsByNewIdx.computeIfAbsent(targetNi, ignored -> new ArrayList<>()).add(btn);
                accountedNew.add(targetNi);
            } else if (idMatches.size() > 1) {
                throw new BusinessException("历史从表按钮 ID 跨越多个新从表或重复出现，无法自动迁移，请先人工迁移按钮权限");
            } else {
                throw new BusinessException("无旧配置快照时存在缺少稳定标识且无配置按钮 ID 匹配的历史从表按钮("
                        + btn.getButtonCode() + ")，无法安全确认归属，已拒绝迁移并回滚");
            }
        }
        for (Map.Entry<Integer, Set<Integer>> entry : anchorOldToNew.entrySet()) {
            if (entry.getValue().size() > 1) {
                throw new BusinessException("历史从表按钮 ID 跨越多个新从表，无法自动迁移，请先人工迁移按钮权限");
            }
            int targetNi = entry.getValue().iterator().next();
            if (!claimedByIndexed.add(targetNi)) {
                throw new BusinessException("存在多个历史从表映射到同一目标从表，无法自动迁移，请先补齐唯一 detailKey 或人工迁移");
            }
        }

        // 3.2 无旧配置快照时的 detail_table_index == null 历史从表按钮：
        // 仅允许当前配置按钮显式携带无冲突的匹配 button.id 且目标唯一，严禁无旧快照时仅凭编码猜测归属
        for (SysButton btn : nullIndexUnscopedButtons) {
            List<Integer> idMatches = findDetailIndicesByButtonId(safeNew, btn.getId(), btn.getButtonCode());
            if (idMatches.size() == 1) {
                int ni = idMatches.get(0);
                migratedButtonsByNewIdx.computeIfAbsent(ni, ignored -> new ArrayList<>()).add(btn);
                accountedNew.add(ni);
            } else if (idMatches.size() > 1) {
                throw new BusinessException("历史从表按钮 ID 在配置中归属不唯一，无法自动迁移，请先人工迁移按钮权限");
            } else {
                throw new BusinessException("无旧配置快照时存在缺少稳定标识且无配置按钮 ID 匹配的历史从表按钮("
                        + btn.getButtonCode() + ")，无法安全确认归属，已拒绝迁移并回滚");
            }
        }

        if ((!unmatchedExistingKeys.isEmpty() || !unmatchedTableScoped.isEmpty())
                && accountedNew.size() < safeNew.size()) {
            throw new BusinessException("存在已落库从表按钮的稳定标识在当前配置中缺失或被修改，无法无歧义匹配从表，请先恢复原 detailKey 或人工迁移按钮权限");
        }

        // 4. 写回/生成 detailKey（先保留既有 key:K，再仅对真正全新的从表分配新 UUID）
        Set<String> scopeUsedKeys = new HashSet<>();
        for (Map.Entry<Integer, String> entry : preservedKeyByNewIdx.entrySet()) {
            DetailTableConfigDO nd = safeNew.get(entry.getKey());
            String k = entry.getValue();
            if (nd != null && scopeUsedKeys.add(k)) {
                pools.globalUsedDetailKeys().add(k);
                if (!k.equals(nd.getDetailKey())) {
                    nd.setDetailKey(k);
                    pools.configMutated()[0] = true;
                }
            }
        }
        for (int ni = 0; ni < safeNew.size(); ni++) {
            if (preservedKeyByNewIdx.containsKey(ni)) {
                continue;
            }
            DetailTableConfigDO nd = safeNew.get(ni);
            if (nd == null) {
                continue;
            }
            String candidate = effectiveNewKeys[ni];
            if (candidate != null && scopeUsedKeys.add(candidate)) {
                pools.globalUsedDetailKeys().add(candidate);
                if (!candidate.equals(nd.getDetailKey())) {
                    nd.setDetailKey(candidate);
                    pools.configMutated()[0] = true;
                }
            } else {
                nd.setDetailKey(generateUniqueDetailKey(scopeUsedKeys, pools.globalUsedDetailKeys()));
                pools.configMutated()[0] = true;
            }
        }

        Map<Integer, String> legacyTableIdentityByNewIdx = new HashMap<>();
        for (Map.Entry<Integer, List<SysButton>> entry : migratedButtonsByNewIdx.entrySet()) {
            DetailTableConfigDO target = safeNew.get(entry.getKey());
            if (target == null) {
                continue;
            }
            String newIdentity = "key:" + target.getDetailKey();
            for (SysButton btn : entry.getValue()) {
                String stored = LowCodeAccessService.extractDetailIdentityFromRemark(btn.getRemark());
                if (stored != null && stored.startsWith("table:")) {
                    legacyTableIdentityByNewIdx.putIfAbsent(entry.getKey(), stored);
                }
                registerDetailIdentityButton(
                        pools.detailIdentityMap(),
                        new DetailIdentityKey(buttonType, parentButtonId, newIdentity, btn.getButtonCode()),
                        btn);
            }
        }

        return new ReconciledDetailScope(legacyTableIdentityByNewIdx, Map.of());
    }

    private void validateNewDetailButtonIdsWithoutPreviousConfig(String buttonType,
                                                                 Long parentButtonId,
                                                                 List<DetailTableConfigDO> safeNew,
                                                                 DetailSyncPools pools) {
        for (DetailTableConfigDO nd : safeNew) {
            if (nd == null || nd.getButtonList() == null) {
                continue;
            }
            String explicitNewKey = trimToNull(nd.getDetailKey());
            for (ButtonConfigDO bc : nd.getButtonList()) {
                if (bc == null || bc.getId() == null) {
                    continue;
                }
                SysButton existing = pools.existingById().get(bc.getId());
                if (existing == null) {
                    continue;
                }
                if (pools.retainedIds().contains(existing.getId())) {
                    throw new BusinessException("按钮 ID(" + existing.getId() + ")被多个配置按钮重复引用，无法安全同步按钮权限");
                }
                if (!Objects.equals(buttonType, existing.getButtonType())
                        || !Objects.equals(parentButtonId, existing.getParentButtonId())
                        || !Objects.equals(resolveButtonCode(bc), existing.getButtonCode())
                        || !isDetailSysButton(existing)) {
                    throw new BusinessException("从表按钮 ID(" + existing.getId() + ")与既有按钮类型、父级、作用域或编码冲突，无法安全同步按钮权限");
                }
                String storedIdentity = LowCodeAccessService.extractDetailIdentityFromRemark(existing.getRemark());
                if (storedIdentity != null && storedIdentity.startsWith("key:")) {
                    String storedKey = trimToNull(storedIdentity.substring("key:".length()));
                    if (storedKey != null && explicitNewKey != null && !storedKey.equals(explicitNewKey)) {
                        throw new BusinessException("新从表显式 detailKey(" + explicitNewKey + ")与携带的既有按钮 ID("
                                + existing.getId() + ")所属 detailKey(" + storedKey + ")冲突，禁止跨表继承按钮权限");
                    }
                } else if (storedIdentity != null && storedIdentity.startsWith("table:")) {
                    String storedTable = trimToNull(storedIdentity.substring("table:".length()));
                    if (storedTable != null && tableIdentityContradicts(storedTable, nd)) {
                        throw new BusinessException("新从表与携带的既有按钮 ID(" + existing.getId() + ")所属历史表("
                                + storedTable + ")实体特征矛盾，禁止跨表继承按钮权限");
                    }
                }
            }
        }
    }

    private void bindPersistedKeyToOldIdx(Map<Integer, String> persistedKeyByOldIdx, int oi, String key) {
        String existing = persistedKeyByOldIdx.get(oi);
        if (existing != null && !existing.equals(key)) {
            throw new BusinessException("同一旧从表关联了多个不同的历史 detailKey(" + existing + ", " + key + ")，无法自动迁移，请先人工迁移按钮权限");
        }
        persistedKeyByOldIdx.put(oi, key);
    }

    private Integer findUniqueOldIdxByKey(String[] effectiveOldKeys, Map<String, Integer> oldKeyCounts, String key) {
        if (key == null || !Integer.valueOf(1).equals(oldKeyCounts.get(key))) {
            return null;
        }
        for (int oi = 0; oi < effectiveOldKeys.length; oi++) {
            if (key.equals(effectiveOldKeys[oi])) {
                return oi;
            }
        }
        return null;
    }

    private List<SysButton> filterByKeyIdentity(List<SysButton> buttons, String key) {
        List<SysButton> out = new ArrayList<>();
        String target = "key:" + key;
        for (SysButton b : buttons) {
            if (target.equals(LowCodeAccessService.extractDetailIdentityFromRemark(b.getRemark()))) {
                out.add(b);
            }
        }
        return out;
    }

    private int disambiguateDuplicateKeyByButtons(List<SysButton> persistedButtons,
                                                  List<Integer> dupIndices,
                                                  List<DetailTableConfigDO> safeNew) {
        Set<Integer> matched = new LinkedHashSet<>();
        for (SysButton btn : persistedButtons) {
            for (int ni : dupIndices) {
                if (detailHasButtonId(safeNew.get(ni), btn.getId(), btn.getButtonCode())) {
                    matched.add(ni);
                }
            }
        }
        return matched.size() == 1 ? matched.iterator().next() : -1;
    }

    private int disambiguateDuplicateKeyOwner(int ownerOldIdx,
                                              DetailTableConfigDO oldDetail,
                                              List<Integer> dupIndices,
                                              List<DetailTableConfigDO> safeNew,
                                              Map<Long, Integer> buttonIdToOldIdx,
                                              String buttonType,
                                              Long parentButtonId,
                                              DetailSyncPools pools) {
        Set<Integer> idWinners = new LinkedHashSet<>();
        for (int ni : dupIndices) {
            DetailTableConfigDO nd = safeNew.get(ni);
            if (nd == null || nd.getButtonList() == null) {
                continue;
            }
            for (ButtonConfigDO bc : nd.getButtonList()) {
                if (bc == null || bc.getId() == null) {
                    continue;
                }
                SysButton existing = pools.existingById().get(bc.getId());
                if (existing != null
                        && Objects.equals(buttonType, existing.getButtonType())
                        && Objects.equals(parentButtonId, existing.getParentButtonId())
                        && Objects.equals(resolveButtonCode(bc), existing.getButtonCode())
                        && Integer.valueOf(ownerOldIdx).equals(buttonIdToOldIdx.get(existing.getId()))) {
                    if (detailEntityContradicts(oldDetail, nd)) {
                        throw new BusinessException("重复 detailKey 的新从表与携带的既有按钮 ID(" + existing.getId()
                                + ")所属旧从表实体特征矛盾，禁止跨表继承按钮权限");
                    }
                    idWinners.add(ni);
                }
            }
        }
        if (idWinners.size() == 1) {
            return idWinners.iterator().next();
        }
        if (idWinners.size() > 1 || oldDetail == null || !hasVerifiableEntityFeature(oldDetail)) {
            return -1;
        }

        // 按可验证实体特征从强到弱在重复项中唯一消歧
        String fullSig = detailFeatureSignature(oldDetail);
        List<Integer> matches = new ArrayList<>();
        for (int ni : dupIndices) {
            DetailTableConfigDO nd = safeNew.get(ni);
            if (nd != null && !tableNameContradicts(oldDetail, nd) && fullSig.equals(detailFeatureSignature(nd))) {
                matches.add(ni);
            }
        }
        if (!matches.isEmpty()) {
            return matches.size() == 1 ? matches.get(0) : -1;
        }

        String oldLabel = trimToNull(oldDetail.getTableLabel());
        String oldSql = normalizeSqlForMatch(oldDetail.getSqlText());
        if (oldLabel != null && oldSql != null) {
            for (int ni : dupIndices) {
                DetailTableConfigDO nd = safeNew.get(ni);
                if (nd != null && !tableNameContradicts(oldDetail, nd)
                        && oldLabel.equals(trimToNull(nd.getTableLabel()))
                        && oldSql.equals(normalizeSqlForMatch(nd.getSqlText()))) {
                    matches.add(ni);
                }
            }
            if (!matches.isEmpty()) {
                return matches.size() == 1 ? matches.get(0) : -1;
            }
        }

        String oldTable = trimToNull(oldDetail.getTableName());
        if (oldTable != null) {
            for (int ni : dupIndices) {
                DetailTableConfigDO nd = safeNew.get(ni);
                if (nd != null && sameTableName(oldTable, nd.getTableName())) {
                    matches.add(ni);
                }
            }
            if (!matches.isEmpty()) {
                return matches.size() == 1 ? matches.get(0) : -1;
            }
        }

        String oldMapping = normalizeDataMappingSignature(oldDetail);
        if (oldLabel != null && oldMapping != null) {
            for (int ni : dupIndices) {
                DetailTableConfigDO nd = safeNew.get(ni);
                if (nd != null && !tableNameContradicts(oldDetail, nd)
                        && oldLabel.equals(trimToNull(nd.getTableLabel()))
                        && oldMapping.equals(normalizeDataMappingSignature(nd))) {
                    matches.add(ni);
                }
            }
            if (!matches.isEmpty()) {
                return matches.size() == 1 ? matches.get(0) : -1;
            }
        }

        if (oldSql != null) {
            for (int ni : dupIndices) {
                DetailTableConfigDO nd = safeNew.get(ni);
                if (nd != null && !tableNameContradicts(oldDetail, nd)
                        && oldSql.equals(normalizeSqlForMatch(nd.getSqlText()))) {
                    matches.add(ni);
                }
            }
            if (!matches.isEmpty()) {
                return matches.size() == 1 ? matches.get(0) : -1;
            }
        }

        return -1;
    }

    private int resolveStrictEntityFeatureMatch(DetailTableConfigDO oldDetail,
                                                List<DetailTableConfigDO> oldDetailTables,
                                                List<DetailTableConfigDO> newDetailTables,
                                                boolean throwOnAmbiguity,
                                                String effectiveOldKey) {
        if (oldDetail == null || !hasVerifiableEntityFeature(oldDetail)) {
            return -1;
        }

        // 1. 完整可验证实体签名匹配（tableName + tableLabel + 规范化 sqlText + dataMapping）
        if (hasUniqueVerifiableDetailFeature(oldDetail, oldDetailTables)) {
            String fullSig = detailFeatureSignature(oldDetail);
            List<Integer> fullMatches = new ArrayList<>();
            for (int i = 0; i < newDetailTables.size(); i++) {
                DetailTableConfigDO nd = newDetailTables.get(i);
                if (nd != null && !tableNameContradicts(oldDetail, nd) && fullSig.equals(detailFeatureSignature(nd))) {
                    fullMatches.add(i);
                }
            }
            if (fullMatches.size() == 1) {
                return inheritByVerifiedEntity(oldDetail, newDetailTables.get(fullMatches.get(0)), fullMatches.get(0), effectiveOldKey);
            }
            if (fullMatches.size() > 1) {
                if (throwOnAmbiguity) {
                    throw new BusinessException("存在多个相同特征的目标从表，无法无歧义迁移历史从表按钮权限，请先补齐唯一 detailKey 或人工迁移");
                }
                return -1;
            }
        }

        // 2. 唯一 title + 规范化 sqlText
        String oldLabel = trimToNull(oldDetail.getTableLabel());
        String oldSql = normalizeSqlForMatch(oldDetail.getSqlText());
        if (oldLabel != null && oldSql != null && countByLabelAndSql(oldDetailTables, oldLabel, oldSql) == 1) {
            List<Integer> matches = new ArrayList<>();
            for (int i = 0; i < newDetailTables.size(); i++) {
                DetailTableConfigDO nd = newDetailTables.get(i);
                if (nd != null && !tableNameContradicts(oldDetail, nd)
                        && oldLabel.equals(trimToNull(nd.getTableLabel()))
                        && oldSql.equals(normalizeSqlForMatch(nd.getSqlText()))) {
                    matches.add(i);
                }
            }
            if (matches.size() == 1) {
                return inheritByVerifiedEntity(oldDetail, newDetailTables.get(matches.get(0)), matches.get(0), effectiveOldKey);
            }
            if (matches.size() > 1) {
                if (throwOnAmbiguity) {
                    throw new BusinessException("存在多个相同标题与 SQL 的目标从表，无法无歧义迁移历史从表按钮权限");
                }
                return -1;
            }
        }

        // 3. 唯一非空 tableName
        String oldTable = trimToNull(oldDetail.getTableName());
        if (oldTable != null && countByField(oldDetailTables, DetailTableConfigDO::getTableName, oldTable) == 1) {
            List<Integer> matches = findIndicesByField(newDetailTables, DetailTableConfigDO::getTableName, oldTable);
            if (matches.size() == 1) {
                return inheritByVerifiedEntity(oldDetail, newDetailTables.get(matches.get(0)), matches.get(0), effectiveOldKey);
            }
            if (matches.size() > 1) {
                if (throwOnAmbiguity) {
                    throw new BusinessException("存在多个同名目标从表(" + oldTable + ")，无法无歧义迁移历史从表按钮权限");
                }
                return -1;
            }
        }

        // 4. 唯一 title + dataMapping（要求表名不冲突）
        String oldMapping = normalizeDataMappingSignature(oldDetail);
        if (oldLabel != null && oldMapping != null && countByLabelAndMapping(oldDetailTables, oldLabel, oldMapping) == 1) {
            List<Integer> matches = new ArrayList<>();
            for (int i = 0; i < newDetailTables.size(); i++) {
                DetailTableConfigDO nd = newDetailTables.get(i);
                if (nd != null && !tableNameContradicts(oldDetail, nd)
                        && oldLabel.equals(trimToNull(nd.getTableLabel()))
                        && oldMapping.equals(normalizeDataMappingSignature(nd))) {
                    matches.add(i);
                }
            }
            if (matches.size() == 1) {
                return inheritByVerifiedEntity(oldDetail, newDetailTables.get(matches.get(0)), matches.get(0), effectiveOldKey);
            }
            if (matches.size() > 1) {
                if (throwOnAmbiguity) {
                    throw new BusinessException("存在多个相同标题与关联映射的目标从表，无法无歧义迁移历史从表按钮权限");
                }
                return -1;
            }
        }

        // 5. 唯一规范化 sqlText + dataMapping（要求表名不冲突）
        if (oldSql != null && oldMapping != null && countBySqlAndMapping(oldDetailTables, oldSql, oldMapping) == 1) {
            List<Integer> matches = new ArrayList<>();
            for (int i = 0; i < newDetailTables.size(); i++) {
                DetailTableConfigDO nd = newDetailTables.get(i);
                if (nd != null && !tableNameContradicts(oldDetail, nd)
                        && oldSql.equals(normalizeSqlForMatch(nd.getSqlText()))
                        && oldMapping.equals(normalizeDataMappingSignature(nd))) {
                    matches.add(i);
                }
            }
            if (matches.size() == 1) {
                return inheritByVerifiedEntity(oldDetail, newDetailTables.get(matches.get(0)), matches.get(0), effectiveOldKey);
            }
            if (matches.size() > 1) {
                if (throwOnAmbiguity) {
                    throw new BusinessException("存在多个相同 SQL 与关联映射的目标从表，无法无歧义迁移历史从表按钮权限");
                }
                return -1;
            }
        }

        // 6. 唯一规范化 sqlText（要求表名不冲突）
        if (oldSql != null && countByNormalizedSql(oldDetailTables, oldSql) == 1) {
            List<Integer> matches = new ArrayList<>();
            for (int i = 0; i < newDetailTables.size(); i++) {
                DetailTableConfigDO nd = newDetailTables.get(i);
                if (nd != null && !tableNameContradicts(oldDetail, nd)
                        && oldSql.equals(normalizeSqlForMatch(nd.getSqlText()))) {
                    matches.add(i);
                }
            }
            if (matches.size() == 1) {
                return inheritByVerifiedEntity(oldDetail, newDetailTables.get(matches.get(0)), matches.get(0), effectiveOldKey);
            }
            if (matches.size() > 1) {
                if (throwOnAmbiguity) {
                    throw new BusinessException("存在多个相同 SQL 的目标从表，无法无歧义迁移历史从表按钮权限");
                }
                return -1;
            }
        }

        return -1;
    }

    private boolean hasVerifiableEntityFeature(DetailTableConfigDO detail) {
        if (detail == null) {
            return false;
        }
        if (trimToNull(detail.getTableName()) != null) {
            return true;
        }
        if (normalizeSqlForMatch(detail.getSqlText()) != null) {
            return true;
        }
        return trimToNull(detail.getTableLabel()) != null
                && normalizeDataMappingSignature(detail) != null;
    }

    private boolean hasUniqueVerifiableDetailFeature(DetailTableConfigDO detail, List<DetailTableConfigDO> list) {
        if (!hasVerifiableEntityFeature(detail) || list == null || list.isEmpty()) {
            return false;
        }
        String sig = detailFeatureSignature(detail);
        int count = 0;
        for (DetailTableConfigDO item : list) {
            if (item != null && sig.equals(detailFeatureSignature(item))) {
                count++;
            }
        }
        return count == 1;
    }

    private boolean tableNameContradicts(DetailTableConfigDO a, DetailTableConfigDO b) {
        SqlTableIdentifier ta = a == null ? null : SqlTableIdentifier.parse(a.getTableName());
        SqlTableIdentifier tb = b == null ? null : SqlTableIdentifier.parse(b.getTableName());
        return ta != null && tb != null && !ta.equals(tb);
    }

    /**
     * 按表名或特征把旧从表绑到新从表之前调用。
     * effectiveOldKey 已合并旧配置 detailKey 与持久化备注 key:。
     * 仅当双方有效键都非空且相等时免除实体证明；双方都非空但不相等立即拒绝；
     * 任一侧为空则必须经 detailEntitiesPositivelySame 正面证明，不能因新键非空跳过。
     */
    private int inheritByVerifiedEntity(DetailTableConfigDO oldDetail, DetailTableConfigDO newDetail,
                                        int index, String effectiveOldKey) {
        String oldKey = trimToNull(effectiveOldKey);
        if (oldKey == null && oldDetail != null) {
            oldKey = trimToNull(oldDetail.getDetailKey());
        }
        String newKey = newDetail == null ? null : trimToNull(newDetail.getDetailKey());
        if (oldKey != null && newKey != null) {
            if (!oldKey.equals(newKey)) {
                throw new BusinessException("新从表显式 detailKey(" + newKey + ")与旧从表有效 detailKey(" + oldKey
                        + ")冲突，禁止按表名或特征继承按钮权限");
            }
            return index;
        }
        if (!detailEntitiesPositivelySame(oldDetail, newDetail)) {
            throw new BusinessException("新从表与旧从表无法证明为同一实体，禁止仅凭表名或特征迁移按钮权限");
        }
        return index;
    }

    private DetailTableConfigDO findDetailByKey(List<DetailTableConfigDO> details, String key) {
        if (details == null || key == null) {
            return null;
        }
        DetailTableConfigDO found = null;
        for (DetailTableConfigDO detail : details) {
            if (detail != null && key.equals(trimToNull(detail.getDetailKey()))) {
                if (found != null) {
                    return null;
                }
                found = detail;
            }
        }
        return found;
    }

    /**
     * 双方都能给出相同的非空基础表集合，显式 tableName 与按钮 SQL 目标表都不矛盾。
     * 解析失败、空结果或任一侧给不出身份时返回 false。
     */
    private boolean detailEntitiesPositivelySame(DetailTableConfigDO oldDetail, DetailTableConfigDO newDetail) {
        Set<SqlTableIdentifier> oldTables = resolveDetailBaseTables(oldDetail);
        Set<SqlTableIdentifier> newTables = resolveDetailBaseTables(newDetail);
        if (oldTables == null || newTables == null || !baseTableSetsEquivalent(oldTables, newTables)) {
            return false;
        }
        if (explicitTableNameContradicts(oldDetail, oldTables) || explicitTableNameContradicts(newDetail, newTables)) {
            return false;
        }
        return buttonTargetsMatch(oldDetail, oldTables) && buttonTargetsMatch(newDetail, newTables);
    }

    private boolean detailEntityContradicts(DetailTableConfigDO oldDetail, DetailTableConfigDO newDetail) {
        if (oldDetail == null || newDetail == null) {
            return false;
        }
        if (tableNameContradicts(oldDetail, newDetail)) {
            return true;
        }
        Set<SqlTableIdentifier> oldTables = sqlTextBaseTables(oldDetail.getSqlText());
        Set<SqlTableIdentifier> newTables = sqlTextBaseTables(newDetail.getSqlText());
        if (oldTables != null && explicitTableNameContradicts(oldDetail, oldTables)) {
            return true;
        }
        if (newTables != null && explicitTableNameContradicts(newDetail, newTables)) {
            return true;
        }
        return oldTables != null && newTables != null && !baseTableSetsEquivalent(oldTables, newTables);
    }

    /**
     * 历史 table: 身份（有旧快照的孤儿分支与无旧快照的公开同步共用）。
     * 不能因从表查询 SQL 为空就视为不矛盾；必须以历史表名为基准正面证明目标仍是该表。
     */
    private boolean historicalTableContradicts(String storedTableName, DetailTableConfigDO newDetail) {
        SqlTableIdentifier expected = SqlTableIdentifier.parse(storedTableName);
        if (expected == null || newDetail == null) {
            return false;
        }
        SqlTableIdentifier newRawTable = SqlTableIdentifier.parse(newDetail.getTableName());
        if (newRawTable != null && !expected.equals(newRawTable)) {
            return true;
        }
        Set<SqlTableIdentifier> expectedTables = Set.of(expected);
        boolean detailSqlProvesTarget = false;
        String detailSql = trimToNull(newDetail.getSqlText());
        if (detailSql != null) {
            Set<SqlTableIdentifier> baseTables = parseBaseTables(detailSql);
            if (baseTables == null
                    || !baseTableSetsEquivalent(expectedTables, baseTables)
                    || explicitTableNameContradicts(newDetail, baseTables)) {
                return true;
            }
            detailSqlProvesTarget = true;
        }
        boolean anyButtonSqlProvesTarget = false;
        if (newDetail.getButtonList() != null) {
            for (ButtonConfigDO button : newDetail.getButtonList()) {
                if (button == null) {
                    continue;
                }
                if (isStoredProcedureButton(button)) {
                    return true;
                }
                String buttonSql = trimToNull(button.getSqlText());
                if (buttonSql == null) {
                    continue;
                }
                Set<SqlTableIdentifier> targets = parseBaseTables(buttonSql);
                if (targets == null || !baseTableSetsEquivalent(expectedTables, targets)) {
                    return true;
                }
                anyButtonSqlProvesTarget = true;
            }
        }
        return !detailSqlProvesTarget && !anyButtonSqlProvesTarget;
    }

    private boolean tableIdentityContradicts(String storedTableName, DetailTableConfigDO newDetail) {
        return historicalTableContradicts(storedTableName, newDetail);
    }

    private boolean isStoredProcedureButton(ButtonConfigDO button) {
        if (button == null) {
            return false;
        }
        if (trimToNull(button.getProcedureName()) != null) {
            return true;
        }
        return "procedure".equalsIgnoreCase(trimToNull(button.getButtonConfigType()));
    }

    private Set<SqlTableIdentifier> resolveDetailBaseTables(DetailTableConfigDO detail) {
        if (detail == null) {
            return null;
        }
        String sql = trimToNull(detail.getSqlText());
        if (sql != null) {
            return parseBaseTables(sql);
        }
        SqlTableIdentifier rawTable = SqlTableIdentifier.parse(detail.getTableName());
        if (rawTable == null) {
            return null;
        }
        return Set.of(rawTable);
    }

    private Set<SqlTableIdentifier> sqlTextBaseTables(String sql) {
        String trimmed = trimToNull(sql);
        return trimmed == null ? null : parseBaseTables(trimmed);
    }

    private boolean explicitTableNameContradicts(DetailTableConfigDO detail, Set<SqlTableIdentifier> baseTables) {
        if (detail == null) {
            return true;
        }
        SqlTableIdentifier rawTable = SqlTableIdentifier.parse(detail.getTableName());
        if (rawTable == null) {
            return false;
        }
        if (baseTables == null || baseTables.isEmpty()) {
            return true;
        }
        return !baseTableSetsEquivalent(Set.of(rawTable), baseTables);
    }

    private boolean buttonTargetsMatch(DetailTableConfigDO detail, Set<SqlTableIdentifier> expected) {
        if (detail == null || detail.getButtonList() == null || expected == null || expected.isEmpty()) {
            return detail != null && expected != null && !expected.isEmpty();
        }
        for (ButtonConfigDO button : detail.getButtonList()) {
            if (button == null) {
                continue;
            }
            String sql = trimToNull(button.getSqlText());
            if (sql == null) {
                continue;
            }
            Set<SqlTableIdentifier> targets = parseBaseTables(sql);
            if (targets == null || !baseTableSetsEquivalent(expected, targets)) {
                return false;
            }
        }
        return true;
    }

    /**
     * 解析基础物理表。CTE、子查询和派生表别名不算。
     * 语法失败或空结果返回 null；分段有歧义时由 SqlTableIdentifier 抛 BusinessException。
     */
    private Set<SqlTableIdentifier> parseBaseTables(String sql) {
        String trimmed = trimToNull(sql);
        if (trimmed == null) {
            return null;
        }
        return SqlTableIdentifier.baseTablesOf(trimmed);
    }

    private boolean baseTableSetsEquivalent(Set<SqlTableIdentifier> left, Set<SqlTableIdentifier> right) {
        return left != null && right != null && !left.isEmpty() && left.equals(right);
    }

    /**
     * 分段数量相同且每一段精确区分大小写才是同一张表。
     * 限定名与非限定名、引号内含点的单段名与跨库双段名一律不相等。
     */
    private boolean sameTableName(String a, String b) {
        SqlTableIdentifier left = SqlTableIdentifier.parse(a);
        SqlTableIdentifier right = SqlTableIdentifier.parse(b);
        return left != null && left.equals(right);
    }

    private String detailFeatureSignature(DetailTableConfigDO detail) {
        if (detail == null) {
            return "";
        }
        return Objects.toString(trimToNull(detail.getTableName()), "") + "\u0000"
                + Objects.toString(trimToNull(detail.getTableLabel()), "") + "\u0000"
                + Objects.toString(normalizeSqlForMatch(detail.getSqlText()), "") + "\u0000"
                + Objects.toString(normalizeDataMappingSignature(detail), "");
    }

    private String normalizeSqlForMatch(String sql) {
        String trimmed = trimToNull(sql);
        if (trimmed == null) {
            return null;
        }
        String collapsed = trimmed.replaceAll("\\s+", " ").trim();
        while (collapsed.endsWith(";")) {
            collapsed = collapsed.substring(0, collapsed.length() - 1).trim();
        }
        return collapsed.isEmpty() ? null : collapsed.toLowerCase(Locale.ROOT);
    }

    private String normalizeDataMappingSignature(DetailTableConfigDO detail) {
        if (detail == null) {
            return null;
        }
        if (detail.getDataMapping() != null && !detail.getDataMapping().isEmpty()) {
            List<String> pairs = new ArrayList<>();
            for (DetailTableConfigDO.DataMappingDO dm : detail.getDataMapping()) {
                if (dm == null) {
                    continue;
                }
                String src = trimToNull(dm.getSourceField());
                String tgt = trimToNull(dm.getTargetField());
                if (src != null || tgt != null) {
                    pairs.add((src == null ? "" : src.toLowerCase(Locale.ROOT))
                            + "->" + (tgt == null ? "" : tgt.toLowerCase(Locale.ROOT)));
                }
            }
            if (!pairs.isEmpty()) {
                Collections.sort(pairs);
                return String.join(",", pairs);
            }
        }
        String mk = trimToNull(detail.getMasterKey());
        String fk = trimToNull(detail.getForeignKey());
        if (mk != null || fk != null) {
            return (mk == null ? "" : mk.toLowerCase(Locale.ROOT))
                    + "->" + (fk == null ? "" : fk.toLowerCase(Locale.ROOT));
        }
        return null;
    }

    private List<Integer> findIndicesByDetailKey(List<DetailTableConfigDO> list, String key) {
        List<Integer> indices = new ArrayList<>();
        if (list == null || key == null) {
            return indices;
        }
        for (int i = 0; i < list.size(); i++) {
            DetailTableConfigDO d = list.get(i);
            if (d != null && key.equals(trimToNull(d.getDetailKey()))) {
                indices.add(i);
            }
        }
        return indices;
    }

    private List<Integer> findDetailIndicesByButtonId(List<DetailTableConfigDO> list, Long buttonId, String buttonCode) {
        List<Integer> indices = new ArrayList<>();
        if (list == null || buttonId == null) {
            return indices;
        }
        for (int i = 0; i < list.size(); i++) {
            DetailTableConfigDO detail = list.get(i);
            if (detail == null || detail.getButtonList() == null) {
                continue;
            }
            for (ButtonConfigDO bc : detail.getButtonList()) {
                if (bc != null && Objects.equals(buttonId, bc.getId())
                        && Objects.equals(buttonCode, resolveButtonCode(bc))) {
                    indices.add(i);
                }
            }
        }
        return indices;
    }

    private boolean detailHasButtonId(DetailTableConfigDO detail, Long buttonId, String buttonCode) {
        if (detail == null || detail.getButtonList() == null || buttonId == null) {
            return false;
        }
        for (ButtonConfigDO bc : detail.getButtonList()) {
            if (bc != null && Objects.equals(buttonId, bc.getId())
                    && Objects.equals(buttonCode, resolveButtonCode(bc))) {
                return true;
            }
        }
        return false;
    }

    private List<Integer> findDetailIndicesByButtonCode(List<DetailTableConfigDO> list, String buttonCode) {
        List<Integer> indices = new ArrayList<>();
        if (list == null || !StringUtils.hasText(buttonCode)) {
            return indices;
        }
        for (int i = 0; i < list.size(); i++) {
            DetailTableConfigDO detail = list.get(i);
            if (detail == null || detail.getButtonList() == null) {
                continue;
            }
            for (ButtonConfigDO bc : detail.getButtonList()) {
                if (bc != null && buttonCode.equals(resolveButtonCode(bc))) {
                    indices.add(i);
                }
            }
        }
        return indices;
    }

    private int countByLabelAndSql(List<DetailTableConfigDO> list, String label, String normalizedSql) {
        int c = 0;
        for (DetailTableConfigDO d : list) {
            if (d != null && label.equals(trimToNull(d.getTableLabel()))
                    && normalizedSql.equals(normalizeSqlForMatch(d.getSqlText()))) {
                c++;
            }
        }
        return c;
    }

    private int countByLabelAndMapping(List<DetailTableConfigDO> list, String label, String mappingSig) {
        int c = 0;
        for (DetailTableConfigDO d : list) {
            if (d != null && label.equals(trimToNull(d.getTableLabel()))
                    && mappingSig.equals(normalizeDataMappingSignature(d))) {
                c++;
            }
        }
        return c;
    }

    private int countBySqlAndMapping(List<DetailTableConfigDO> list, String normalizedSql, String mappingSig) {
        int c = 0;
        for (DetailTableConfigDO d : list) {
            if (d != null && normalizedSql.equals(normalizeSqlForMatch(d.getSqlText()))
                    && mappingSig.equals(normalizeDataMappingSignature(d))) {
                c++;
            }
        }
        return c;
    }

    private int countByNormalizedSql(List<DetailTableConfigDO> list, String normalizedSql) {
        int c = 0;
        for (DetailTableConfigDO d : list) {
            if (d != null && normalizedSql.equals(normalizeSqlForMatch(d.getSqlText()))) {
                c++;
            }
        }
        return c;
    }

    private int countByField(List<DetailTableConfigDO> list,
                             java.util.function.Function<DetailTableConfigDO, String> getter,
                             String value) {
        int c = 0;
        for (DetailTableConfigDO d : list) {
            if (d != null && sameTableName(value, getter.apply(d))) {
                c++;
            }
        }
        return c;
    }

    private List<Integer> findIndicesByField(List<DetailTableConfigDO> list,
                                             java.util.function.Function<DetailTableConfigDO, String> getter,
                                             String value) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            DetailTableConfigDO d = list.get(i);
            if (d != null && sameTableName(value, getter.apply(d))) {
                indices.add(i);
            }
        }
        return indices;
    }

    ButtonConfigDO findPreviousMatchingButton(ButtonConfigDO current, List<ButtonConfigDO> previousButtons) {
        if (current == null || previousButtons == null || previousButtons.isEmpty()) {
            return null;
        }
        if (current.getId() != null) {
            for (ButtonConfigDO prev : previousButtons) {
                if (prev != null && Objects.equals(current.getId(), prev.getId())) {
                    return prev;
                }
            }
        }
        String code = resolveButtonCode(current);
        if (!StringUtils.hasText(code)) {
            return null;
        }
        ButtonConfigDO matched = null;
        for (ButtonConfigDO prev : previousButtons) {
            if (prev != null && code.equals(resolveButtonCode(prev))) {
                if (matched != null) {
                    return null;
                }
                matched = prev;
            }
        }
        return matched;
    }

    String resolveButtonCode(ButtonConfigDO buttonConfig) {
        if (buttonConfig == null) {
            return null;
        }
        return StringUtils.hasText(buttonConfig.getButtonCode())
                ? buttonConfig.getButtonCode()
                : buttonConfig.getTypeCode();
    }

    String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }
}
