package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record HelpVersionRequest(@NotNull Long menuId, @NotBlank String locale,
                                 @PositiveOrZero Integer version, @PositiveOrZero Integer targetVersion) {}
