package com.example.wms.modules.system.service;

import com.example.wms.entity.SysMenu;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.MenuTreeMoveRequest;
import com.example.wms.modules.system.mapper.MenuMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MenuTreeReorderServiceTest {

    @Test
    void rejectsUnauthorizedUser() {
        MenuMapper mapper = mock(MenuMapper.class);
        LowCodeAccessService access = mock(LowCodeAccessService.class);
        doThrow(new BusinessException("无对应的系统管理菜单权限")).when(access).requireMenuDesigner();
        MenuTreeReorderService service = new MenuTreeReorderService(mapper, access);

        MenuTreeMoveRequest req = new MenuTreeMoveRequest();
        req.setMenuId(2L);
        req.setTargetParentId(0L);
        req.setOrderedSiblingIds(List.of(2L));

        assertThrows(BusinessException.class, () -> service.reorder(req));
        verify(mapper, never()).updateById(any(SysMenu.class));
    }

    @Test
    void rejectsMovingMenuUnderOwnDescendant() {
        MenuMapper mapper = mock(MenuMapper.class);
        LowCodeAccessService access = mock(LowCodeAccessService.class);
        when(mapper.selectAllMenus()).thenReturn(List.of(
                menu(1L, 0L, 1),
                menu(2L, 1L, 1),
                menu(3L, 2L, 1)
        ));
        MenuTreeReorderService service = new MenuTreeReorderService(mapper, access);

        MenuTreeMoveRequest req = new MenuTreeMoveRequest();
        req.setMenuId(1L);
        req.setTargetParentId(3L);
        req.setOrderedSiblingIds(List.of(1L));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.reorder(req));
        assertEquals("不能将菜单移动到其子菜单下方", ex.getMessage());
        verify(mapper, never()).updateById(any(SysMenu.class));
    }

    @Test
    void movesMenuAndReassignsSiblingSortNumbers() {
        MenuMapper mapper = mock(MenuMapper.class);
        LowCodeAccessService access = mock(LowCodeAccessService.class);
        when(mapper.selectAllMenus()).thenReturn(List.of(
                menu(10L, 0L, 1),
                menu(20L, 0L, 2),
                menu(30L, 10L, 1)
        ));
        MenuTreeReorderService service = new MenuTreeReorderService(mapper, access);

        MenuTreeMoveRequest req = new MenuTreeMoveRequest();
        req.setMenuId(30L);
        req.setTargetParentId(0L);
        req.setOrderedSiblingIds(List.of(20L, 30L, 10L));

        service.reorder(req);

        ArgumentCaptor<SysMenu> captor = ArgumentCaptor.forClass(SysMenu.class);
        verify(mapper, atLeastOnce()).updateById(captor.capture());
        List<SysMenu> updates = captor.getAllValues();
        SysMenu moved = updates.stream().filter(m -> Long.valueOf(30L).equals(m.getId())).findFirst().orElseThrow();
        assertEquals(0L, moved.getParentId());
        assertEquals(2, moved.getSortNumber());
    }

    private static SysMenu menu(Long id, Long parentId, int sort) {
        SysMenu m = new SysMenu();
        m.setId(id);
        m.setParentId(parentId);
        m.setSortNumber(sort);
        m.setPageName("Menu-" + id);
        return m;
    }
}
