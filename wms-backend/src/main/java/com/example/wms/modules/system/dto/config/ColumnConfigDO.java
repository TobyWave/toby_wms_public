package com.example.wms.modules.system.dto.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

/**
 * 列配置对象
 * 对应config_json中的columnList
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class ColumnConfigDO {

    /**
     * 字段名
     */
    private String field;

    /** 行内新增时的初始值。 */
    private String inlineDefault;

    /**
     * 数据库列名
     */
    private String columnName;

    private String remark;

    /** 仅当本次导出采用按钮的独立列配置时，优先使用该报表的表头。 */
    @com.fasterxml.jackson.annotation.JsonIgnore
    private boolean exportOverride;

    /**
     * 列宽
     */
    private String width;

    /** 布尔列用启用、禁用展示，未配置时仍显示是、否。 */
    private Boolean useEnabledLabels;

    /**
     * 是否只读
     */
    private Boolean isReadonly;

    /**
     * 是否主键
     * 标记该字段是否为主键字段，用于雪花ID生成
     * 每个表只能有一个主键字段
     */
    private Boolean isPrimaryKey;

    /**
     * 是否隐藏
     */
    private Boolean isHidden;

    /**
     * 是否可查询
     */
    private Boolean isSearchable;

    /**
     * 是否可模糊查询
     */
    private Boolean isFuzzySearchable;

    /**
     * 是否高级查询
     * true=高级查询条件（显示在右侧展开面板）
     * false=普通查询条件（显示在主查询栏）
     */
    private Boolean isAdvancedSearch;

    /** 单选查询允许输入选项以外的原值，不影响编辑表单。 */
    private Boolean allowSearchInput;

    /**
     * 控件类型编码
     * ControlType_String=文本框
     * ControlType_Password=密码框
     * ControlType_Number=数字框
     * ControlType_Boolean=布尔值
     * ControlType_Date=日期选择器
     * ControlType_DateTime=日期时间选择器
     * ControlType_Select=下拉框
     * ControlType_MultiSelect=多选下拉框
     * ControlType_TreeSelect=树形下拉框
     * ControlType_MultiTreeSelect=树形多选框
     * ControlType_MultiLineText=多行文本框
     * ControlType_FileUpload=文件上传
     * ControlType_ImageUpload=图片上传
     * ControlType_Color=颜色选择器
     */
    private String controlTypeCode;

    /**
     * 数据源(SQL或JSON)
     */
    private String dataSource;

    /** 树形下拉是否允许选择非叶子节点（默认 false，仅可选叶子节点）。 */
    private Boolean treeCheckStrictly;

    /** 树形下拉是否默认展开全部节点（默认 false，默认折叠）。 */
    private Boolean treeDefaultExpandAll;

    /**
     * 验证规则列表
     */
    private List<ColumnRuleDO> rules;

    /**
     * 验证规则 (前端使用的字段名，可能是对象或数组格式)
     * 使用Object类型以兼容前端不同的存储格式
     */
    private Object validationRules;

    /**
     * 是否作为排序列
     * 配置后可在表格设置中选为默认排序列
     */
    private Boolean isSortable;

    /**
     * 排序规则: ASC=升序, DESC=降序
     * 当该字段被选为默认排序列时使用
     */
    private String sortOrder;

    /** 每列按顺序取首条命中规则。scope 为 row 时整行着色，column 或缺省时仅当前列。 */
    private List<CellColorRuleDO> colorRules;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CellColorRuleDO(String field, String operator, String valueType, String value,
                                  String color, String scope) {}

}
