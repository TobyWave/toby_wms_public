package com.example.wms.modules.system.dto.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * 从表配置对象
 * 对应config_json中的detailTables数组元素
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DetailTableConfigDO {

    /**
     * 数据映射配置（多字段关联）
     * 支持从父页面/主表的多个字段映射到从表SQL的WHERE条件
     *
     * 示例：[
     *   { sourceField: "id", targetField: "project_id", description: "项目ID关联" },
     *   { sourceField: "departmentId", targetField: "department_id", description: "部门ID关联" }
     * ]
     *
     * 生成的SQL：WHERE project_id = 'xxx' AND department_id = 'yyy'
     */
    private List<DataMappingDO> dataMapping;

    /**
     * 数据映射项
     * 用于配置父页面字段到子页面SQL条件的映射关系
     */
    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DataMappingDO {
        /**
         * 父页面字段名
         * 从父页面/主表的行数据中获取此字段的值
         */
        private String sourceField;

        /**
         * 子页面目标字段名（SQL条件参数名）
         * 作为WHERE条件中的字段名
         */
        private String targetField;

        /**
         * 说明（可选）
         * 用于描述此映射的用途
         */
        private String description;
    }

    /**
     * 稳定从表标识（可选，存储在 config_json 中，用于在从表重排序/插入时稳定关联按钮权限）
     */
    private String detailKey;

    /**
     * 从表名称（显示用）
     */
    private String tableLabel;

    /**
     * 数据库表名
     */
    private String tableName;

    /**
     * 主表主键字段名
     */
    private String masterKey;

    /**
     * 从表外键字段名
     */
    private String foreignKey;

    /**
     * SQL查询语句
     */
    private String sqlText;

    /**
     * 列配置列表
     */
    private List<ColumnConfigDO> columnList;

    /**
     * 按钮配置列表
     */
    private List<ButtonConfigDO> buttonList;

    /**
     * 列表多选: 0=不启用, 1=启用
     * 替代原菜单级别的 enableCheckbox，从表独立配置
     */
    private Integer enableCheckbox;

    /**
     * 分页启用: 0=不启用, 1=启用
     * 控制从表是否显示分页控件
     */
    private Integer enablePagination;

    /**
     * 默认排序字段
     */
    private String sortField;

    /**
     * 默认排序规则: ASC/DESC
     */
    private String sortOrder;

    /**
     * 默认每页条数
     */
    private Integer defaultPageSize;

    /**
     * 树配置（仅用于树表关联页面的第一个从表/左侧树）
     * 当 pageType="tree_table" 时，第一个从表作为左侧数据树
     */
    private TreeTableConfigDO treeConfig;

    /**
     * 关联树节点的字段（用于树表关联页面的第二个从表/右侧列表）
     * 点击树的节点时，使用该字段值作为查询条件
     *
     * 示例：如果树的 valueField="id"，则 linkField 应配置为 "category_id"
     * 查询时：WHERE category_id = {选中的树节点id}
     */
    private String linkField;

    /**
     * 激活的标签页
     * 用于多标签页场景，指定默认激活的标签页
     */
    private String activeTab;

}
