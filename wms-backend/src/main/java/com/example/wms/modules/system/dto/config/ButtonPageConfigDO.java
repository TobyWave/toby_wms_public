package com.example.wms.modules.system.dto.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * 按钮弹窗页面配置
 * 用于配置按钮点击后打开的弹窗页面
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ButtonPageConfigDO {

    // ========== 页面基本信息 ==========

    /**
     * 页面标题
     */
    private String pageTitle;

    /**
     * 宽度 (如 "50%", "800px")
     */
    private String pageWidth;

    /**
     * 高度 (如 "60vh", "600px")
     */
    private String pageHeight;

    /**
     * 对话框类型: "dialog" | "drawer"
     * 默认 "dialog"
     */
    private String dialogType;

    /**
     * 抽屉方向 (仅drawer有效): "rtl"(右) | "ltr"(左) | "ttb"(上) | "btt"(下)
     * 默认 "rtl"
     */
    private String drawerDirection;

    // ========== 数据源配置 ==========

    /**
     * 数据库表名
     */
    private String tableName;

    /**
     * SQL查询语句，支持 #{field} 占位符
     * 例: SELECT * FROM sub_table WHERE parent_id = #{id}
     */
    private String sqlText;

    /**
     * 过滤字段名 (用于接收父页面数据)
     * 当父页面传递数据时，此字段作为默认关联字段
     */
    private String filterField;

    // ========== 列配置 ==========

    /**
     * 列配置列表
     */
    private List<ColumnConfigDO> columnList;

    // ========== 按钮配置 ==========

    /**
     * 按钮配置列表
     */
    private List<ButtonConfigDO> buttonList;

    // ========== 表格配置 ==========

    /**
     * 是否启用复选框: 0-否, 1-是
     */
    private Integer enableCheckbox;

    /**
     * 是否启用分页: 0-否, 1-是
     */
    private Integer enablePagination;

    /**
     * 默认排序字段
     */
    private String sortField;

    /**
     * 排序方向: "asc" | "desc"
     */
    private String sortOrder;

    /**
     * 默认每页条数
     */
    private Integer defaultPageSize;

    // ========== 数据传递配置 ==========

    /**
     * 数据映射配置 JSON
     * 定义如何将父页面字段映射到子页面参数
     * 例: [{"sourceField":"id","targetField":"parentId"}]
     */
    private String dataMapping;
}
