package com.example.wms.modules.dashboard.dto;

import java.util.List;
import java.util.Map;

public record BiDataResponse(List<Field> fields, List<Map<String, Object>> rows,
                             int refreshInterval, boolean truncated) {
    public record Field(String name, String type, boolean numeric) {}
}
