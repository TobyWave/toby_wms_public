package com.example.wms.modules.system.dto.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

/** 树表流程图使用首个从表的字段名。 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FlowConfigDO {
    private String idField;
    private String labelField;
    private String orderField;
    private String nextField;
    // Jackson 默认将 getXField / getYField 推断为 xfield / yfield。
    @Getter(onMethod_ = @JsonProperty("xField"))
    @Setter(onMethod_ = @JsonProperty("xField"))
    private String xField;
    @Getter(onMethod_ = @JsonProperty("yField"))
    @Setter(onMethod_ = @JsonProperty("yField"))
    private String yField;
    private String bypassField;
    private String saveButtonCode;
}
