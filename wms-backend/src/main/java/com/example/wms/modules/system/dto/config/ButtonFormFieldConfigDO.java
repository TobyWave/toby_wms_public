package com.example.wms.modules.system.dto.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import java.util.List;

/**
 * 按钮表单字段配置对象
 * 用于按钮级别的表单字段配置，支持每个按钮独立配置表单字段
 *
 * 使用场景：
 * 1. 同一表格有多个编辑按钮，每个按钮显示不同的字段
 * 2. 按钮需要特定的字段验证规则
 * 3. 按钮需要自定义控件类型或数据源
 *
 * 存储位置：ButtonConfigDO.formFields (JSON格式)
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ButtonFormFieldConfigDO {

    /**
     * 字段名（对应实体属性名）
     * 必填项，用于SQL参数绑定和表单提交
     */
    private String field;

    /**
     * 数据库列名
     * 可选，用于生成SQL语句时的列名引用
     * 如果不配置，默认使用field的大写形式
     */
    private String columnName;

    private String remark;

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
     * 数据源（SQL或JSON）
     * 用于下拉框、单选框等控件的选项数据
     * SQL示例: SELECT id AS value, name AS label FROM sys_status WHERE deleted = 0
     * JSON示例: [{"value":"1","label":"启用"},{"value":"0","label":"禁用"}]
     */
    private String dataSource;

    /** 树形下拉是否允许选择非叶子节点（默认 false，仅可选叶子节点）。 */
    private Boolean treeCheckStrictly;

    /** 树形下拉是否默认展开全部节点（默认 false，默认折叠）。 */
    private Boolean treeDefaultExpandAll;

    /**
     * 验证规则列表
     * 用于前端表单验证
     */
    private List<ColumnRuleDO> validationRules;

    /**
     * 是否在表单中隐藏
     * true=隐藏但存在（用于WHERE条件字段，不显示给用户但提交时带上）
     * false=正常显示
     */
    private Boolean isHidden;

    /**
     * 是否只读
     * true=字段显示但不可编辑
     * false=字段可正常编辑
     */
    private Boolean isReadonly;
    private Boolean prefillFromSelection;
    private Boolean submitAsCsv;
    /** 选中行中值为 1 时将文本字段显示为开关的标志列。 */
    private String switchFlagField;
}
