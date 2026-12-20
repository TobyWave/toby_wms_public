package com.example.wms.modules.system.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 大数据量导出请求
 */
@Data
public class LargeDataExportRequest {
    /**
     * 菜单ID
     */
    private String menuId;

    /**
     * 导出模式: current-当前页, selected-选中行, all-全部数据
     */
    private String exportMode;

    /**
     * 选中的行ID列表（exportMode=selected时使用）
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
     * 动态参数
     */
    private Map<String, Object> params;

    /** 从表父行的关联字段，与搜索条件分开绑定。 */
    private java.util.Map<String, Object> parentData;

    /**
     * 排序字段
     */
    private String sortField;

    /**
     * 排序方向: ASC, DESC
     */
    private String sortOrder;
}
