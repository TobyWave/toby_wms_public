package com.example.wms.modules.system.dto.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * 菜单配置对象
 * 对应config_json的完整结构
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MenuConfigDO {

    /**
     * 列配置列表
     */
    private List<ColumnConfigDO> columnList;

    /**
     * 按钮配置列表
     */
    private List<ButtonConfigDO> buttonList;

    /**
     * 从表配置列表（主从表页面使用）
     */
    private List<DetailTableConfigDO> detailTables;

    /**
     * 树配置（树表关联页面使用，配置主表的树形数据）
     */
    private TreeTableConfigDO treeConfig;

    private FlowConfigDO flowConfig;
    private PageLayoutDO layout;

    @Data
    public static class PageLayoutDO {
        private String direction;
        private Integer splitRatio;
        private String idField;
        private String parentField;
        private Boolean expandAll;
        private List<String> tabCodes;
        private Integer columns;
    }

    /**
     * 国际化配置（JSON格式）
     */
    private String i18nJson;

    /**
     * 列表多选: 0=不启用, 1=启用
     * 替代原菜单表字段，主表独立配置
     */
    private Integer enableCheckbox;

    /**
     * 分页启用: 0=不启用, 1=启用
     * 控制主表是否显示分页控件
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

}
