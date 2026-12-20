package com.example.wms.modules.system.dto;

import java.util.List;
import java.util.Map;

public record DocumentSaveRequest(Long menuId, Change header, List<Change> changes) {
    public record Change(Integer detailTableIndex, String action, String buttonCode, Map<String, Object> values) {}
}
