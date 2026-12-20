package com.example.wms.modules.system.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 语言配置响应 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "语言配置响应")
public class LanguageResponse {

    @Schema(description = "语言ID")
    private Long id;

    @Schema(description = "语言代码，如: zh-CN, en-US, th-TH")
    private String code;

    @Schema(description = "语言名称，如: 简体中文, English, 泰语")
    private String name;

    @Schema(description = "本地语言名称")
    private String nativeName;

    @Schema(description = "国旗图标emoji")
    private String icon;

    @Schema(description = "是否默认语言")
    private Boolean isDefault;

    @Schema(description = "排序号")
    private Integer sortNumber;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "备注")
    private String remark;
}
