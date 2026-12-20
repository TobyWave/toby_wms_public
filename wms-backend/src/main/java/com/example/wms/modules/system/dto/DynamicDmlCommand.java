package com.example.wms.modules.system.dto;

import com.example.wms.modules.system.dto.config.ColumnConfigDO;
import com.example.wms.modules.system.dto.config.DetailTableConfigDO;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 服务端组装的按钮脚本执行命令，不作为 Controller 入参。
 */
@Data
public class DynamicDmlCommand {

    private Long menuId;

    /**
     * 已通过校验的服务端模板，不是请求原文。
     */
    private List<String> statements;

    private Map<String, Object> params;

    /**
     * add / edit / delete / custom / export，由按钮 typeCode 推导。
     */
    private String action;

    private List<ColumnConfigDO> columns;

    /**
     * 仅主页面从表单条 INSERT 补外键时使用。
     */
    private List<DetailTableConfigDO.DataMappingDO> dataMappings;

    private Map<String, Object> parentData;

    private String currentUser;
    private final Map<String, String> auditLabels = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final java.util.Set<String> auditExcluded = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
}
