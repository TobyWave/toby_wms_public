package com.example.wms.modules.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 分配菜单权限请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "分配菜单权限请求")
public class AssignMenuRequest {

    @NotNull(message = "角色ID不能为空")
    @Schema(description = "角色ID", required = true)
    private Long roleId;

    @Schema(description = "选中的菜单ID列表（type=1 目录, type=2 菜单）")
    private List<Long> menuIds;

    @Schema(description = "选中的按钮ID列表（type=3 按钮）")
    private List<Long> buttonIds;
}
