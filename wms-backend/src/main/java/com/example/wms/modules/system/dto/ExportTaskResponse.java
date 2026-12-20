package com.example.wms.modules.system.dto;

import java.time.LocalDateTime;

public record ExportTaskResponse(String id, String taskName, String status, int exportedCount,
                                 int totalCount, String errorMessage, LocalDateTime createdTime) {}
