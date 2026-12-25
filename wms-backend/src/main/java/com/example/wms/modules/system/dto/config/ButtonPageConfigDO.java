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

    /**
     * 弹窗打开前置条件字段（从父页面选中行读取）
     */
    private String openConditionField;

    /**
     * 弹窗打开前置条件允许值（多个值以英文逗号分隔）
     */
    private String openConditionValues;

    /**
     * 不满足弹窗打开条件时的提示文案
     */
    private String openConditionMessage;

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

    // ========== 主从表/树表关联配置 ==========

    /**
     * 弹窗布局类型: "simple" | "master_detail" | "tree_table"
     * simple - 简单页面（只有主表）
     * master_detail - 主从表页面（主表 + 从表）
     * tree_table - 树表关联页面（左侧树 + 右侧表）
     */
    private String pageType;

    /**
     * 从表配置列表（主从表和树表关联页面使用）
     * 主从表页面：可以有多个从表
     * 树表关联页面：detailTables[0] 是左侧数据树，detailTables[1] 是右侧数据列表
     */
    private List<DetailTableConfigDO> detailTables;

    /**
     * 树配置（树表关联页面使用）
     * 配置左侧树的父子关系或分组规则
     */
    private TreeTableConfigDO treeConfig;

    // ========== 按钮SQL字段映射配置 ==========

    /**
     * 按钮SQL字段映射配置列表
     * 用于将父页面字段值或固定常量传递到按钮SQL的占位符中
     *
     * 使用场景：
     * 1. 当弹窗内按钮执行SQL时，需要使用父页面的字段值
     * 2. 当SQL中需要使用固定常量值时
     *
     * 示例配置：
     * [
     *   {
     *     "sourceField": "PROJECT_ID",
     *     "targetParam": "PROJECT_ID",
     *     "valueType": "field",
     *     "constantValue": null
     *   },
     *   {
     *     "sourceField": null,
     *     "targetParam": "DEPARTMENT_ID",
     *     "valueType": "constant",
     *     "constantValue": "demo-dept-001"
     *   }
     * ]
     */
    private List<ButtonFieldMappingDO> buttonFieldMapping;

    /**
     * 按钮字段映射配置项
     */
    @Data
    public static class ButtonFieldMappingDO {

        /**
         * 源字段名（从父页面获取的字段名）
         * valueType=field 时使用
         */
        private String sourceField;

        /**
         * 目标参数名（SQL中的占位符名称，如 #{TARGET_PARAM}）
         */
        private String targetParam;

        /**
         * 值类型：field-从父页面字段获取, constant-固定常量
         */
        private String valueType;

        /**
         * 固定常量值
         * valueType=constant 时使用
         */
        private String constantValue;
    }
}
