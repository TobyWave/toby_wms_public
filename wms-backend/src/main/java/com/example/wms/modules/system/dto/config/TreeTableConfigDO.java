package com.example.wms.modules.system.dto.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * 树表配置类
 * 用于配置树表关联页面中左侧树的显示和行为
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class TreeTableConfigDO {

    /**
     * 父级字段名（用于构建树形结构）
     * 如: parent_id
     *
     * 当设置了 groupField 时，此字段将被忽略
     */
    private String parentField;

    /**
     * 分组字段名（用于状态分组模式）
     * 如: status
     *
     * 当设置此字段时，将按此字段的值进行分组，每个值创建一个根节点
     * 例如：groupField="status" 会创建 status=0 和 status=1 两个根节点
     *
     * groupField 和 parentField 二选一，优先使用 groupField
     */
    private String groupField;

    /**
     * 分组节点标签映射（可选）
     * 用于为分组值指定显示标签
     * JSON格式: {"0": "禁用", "1": "启用"}
     */
    private String groupLabels;

    /**
     * 节点显示字段（用于树节点显示）
     * 如: name, title
     */
    private String labelField;

    /**
     * 节点值字段（用于关联右侧列表）
     * 如: id, code
     */
    private String valueField;

    /**
     * 是否默认展开所有节点
     */
    private Boolean defaultExpandAll;

    /**
     * 是否高亮当前选中节点
     */
    private Boolean highlightCurrent;

    /**
     * 是否显示复选框（用于多选树节点）
     */
    private Boolean showCheckbox;

    /**
     * 是否严格模式下父子不关联（仅当showCheckbox=true时有效）
     */
    private Boolean checkStrictly;

    /**
     * 判断是否为分组模式
     */
    public boolean isGroupMode() {
        return org.springframework.util.StringUtils.hasText(groupField);
    }
}
