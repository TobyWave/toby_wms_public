package com.example.wms.modules.dashboard.dto;

import jakarta.validation.constraints.*;

public record BiSourceRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Pattern(regexp = "[a-zA-Z][a-zA-Z0-9_-]{0,63}") String sourceCode,
        @NotNull Long accessMenuId,
        @NotBlank @Size(max = 16000) String sqlText,
        @Min(5) @Max(86400) int refreshInterval,
        @NotNull Boolean enabled) {}
