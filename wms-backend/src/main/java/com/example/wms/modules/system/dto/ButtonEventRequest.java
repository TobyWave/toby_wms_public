package com.example.wms.modules.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ButtonEventRequest(@NotNull Long menuId, @NotBlank String buttonCode,
                                 String parentButtonCode, Integer detailTableIndex) {}
