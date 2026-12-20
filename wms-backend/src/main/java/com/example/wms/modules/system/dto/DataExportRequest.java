package com.example.wms.modules.system.dto;

import lombok.Data;

import java.util.List;

/**
 * 数据导出请求DTO
 */
@Data
public class DataExportRequest {

    /**
     * 菜单ID
     */
    private Long menuId;
    private Integer pageNum;
    private Integer pageSize;

    /**
     * 导出模式: current(当前页), selected(选中行), all(全部)
     */
    private String exportMode;

    /**
     * 选中行的主键值列表（用于selected模式）
     */
    private List<String> selectedIds;

    /**
     * 是否包含从表数据
     */
    private Boolean includeDetailTables;

    /**
     * 已废弃。非空则拒绝执行，SQL 只来自菜单配置。
     */
    private String exportSql;

    /**
     * 按钮导出时的按钮编码
     */
    private String buttonCode;

    /**
     * 弹窗内按钮的父按钮编码
     */
    private String parentButtonCode;

    /**
     * 从表索引
     */
    private Integer detailTableIndex;

    /**
     * 查询参数（用于构建查询条件）
     */
    private java.util.Map<String, Object> params;

    /** 从表父行的关联字段，与搜索条件分开绑定。 */
    private java.util.Map<String, Object> parentData;

    /**
     * 排序字段
     */
    private String sortField;

    /**
     * 排序规则: ASC/DESC
     */
    private String sortOrder;
}
