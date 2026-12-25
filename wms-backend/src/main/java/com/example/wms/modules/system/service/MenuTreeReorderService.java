package com.example.wms.modules.system.service;

import com.example.wms.entity.SysMenu;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.MenuTreeMoveRequest;
import com.example.wms.modules.system.mapper.MenuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 菜单树拖拽移动与同级重排服务。
 */
@Service
@RequiredArgsConstructor
public class MenuTreeReorderService {

    private final MenuMapper menuMapper;
    private final LowCodeAccessService lowCodeAccessService;

    @Transactional(rollbackFor = Exception.class)
    public void reorder(MenuTreeMoveRequest request) {
        lowCodeAccessService.requireMenuDesigner();
        if (request == null || request.getMenuId() == null) {
            throw new BusinessException("菜单ID不能为空");
        }
        Long targetParentId = request.getTargetParentId() != null && request.getTargetParentId() > 0
                ? request.getTargetParentId() : 0L;

        List<SysMenu> allMenus = menuMapper.selectAllMenus();
        Map<Long, SysMenu> byId = allMenus.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(SysMenu::getId, Function.identity(), (a, b) -> a));

        SysMenu moving = byId.get(request.getMenuId());
        if (moving == null) {
            throw new BusinessException("菜单不存在");
        }

        if (targetParentId > 0) {
            if (targetParentId.equals(moving.getId())) {
                throw new BusinessException("不能将菜单移动到自身下方");
            }
            SysMenu targetParent = byId.get(targetParentId);
            if (targetParent == null) {
                throw new BusinessException("目标父菜单不存在");
            }
            if (isDescendant(moving.getId(), targetParentId, byId)) {
                throw new BusinessException("不能将菜单移动到其子菜单下方");
            }
        }

        Set<Long> ordered = new LinkedHashSet<>();
        if (request.getOrderedSiblingIds() != null) {
            for (Long id : request.getOrderedSiblingIds()) {
                if (id != null && byId.containsKey(id)) {
                    ordered.add(id);
                }
            }
        }
        ordered.add(moving.getId());

        // 确保原目标父级下的其余同级节点保持相对顺序，不丢失排序号。
        for (SysMenu existing : allMenus) {
            Long existingParent = existing.getParentId() == null ? 0L : existing.getParentId();
            if (targetParentId.equals(existingParent) && !ordered.contains(existing.getId())) {
                ordered.add(existing.getId());
            }
        }

        int sort = 1;
        for (Long id : ordered) {
            SysMenu item = byId.get(id);
            if (item == null) continue;
            boolean changed = false;
            SysMenu patch = new SysMenu();
            patch.setId(id);
            if (id.equals(moving.getId()) && !Objects.equals(item.getParentId(), targetParentId)) {
                patch.setParentId(targetParentId);
                changed = true;
            }
            if (!Objects.equals(item.getSortNumber(), sort)) {
                patch.setSortNumber(sort);
                changed = true;
            }
            if (changed) {
                menuMapper.updateById(patch);
            }
            sort++;
        }
    }

    private boolean isDescendant(Long ancestorId, Long candidateId, Map<Long, SysMenu> byId) {
        Set<Long> visited = new LinkedHashSet<>();
        Long cursor = candidateId;
        while (cursor != null && cursor > 0 && visited.add(cursor)) {
            SysMenu current = byId.get(cursor);
            if (current == null) return false;
            if (ancestorId.equals(current.getParentId())) return true;
            cursor = current.getParentId();
        }
        return false;
    }
}
