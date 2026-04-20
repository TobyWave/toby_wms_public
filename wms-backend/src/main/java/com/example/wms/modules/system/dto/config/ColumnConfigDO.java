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

    /**
     * 数据库列名
     */
    private String columnName;

    /**
     * 列宽
     */
    private String width;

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
     * ControlType_MultiLineText=多行文本框
     * ControlType_FileUpload=文件上传
     * ControlType_ImageUpload=图片上传
     */
    private String controlTypeCode;

    /**
     * 数据源(SQL或JSON)
     */
    private String dataSource;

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
     * 是否必填
     */
    private Boolean isRequired;

    /**
     * 新增时是否显示
     */
    private Boolean showInAdd;

    /**
     * 编辑时是否显示
     */
    private Boolean showInEdit;

    /**
     * 表单中是否隐藏
     * true=隐藏但存在（用于ID等WHERE条件字段，不显示给用户但提交时带上）
     * false=正常显示
     */
    private Boolean hiddenInForm;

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

}
