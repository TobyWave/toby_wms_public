package com.example.wms.modules.system.dto.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.util.StringUtils;

/**
 * 按钮配置对象
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ButtonConfigDO {

    /**
     * 按钮ID
     */
    private Long id;

    /**
     * 按钮编码
     */
    private String buttonCode;

    /**
     * 按钮名称
     */
    private String buttonName;

    /**
     * 图标
     */
    private String icon;

    /**
     * 类型编码
     */
    private String typeCode;

    /**
     * 菜单位置编码
     */
    private String menuPositionCode;

    /**
     * 排序号
     */
    private Integer sortNumber;

    /**
     * 页面类型：component（组件）或 url（页面路径）
     */
    private String pageType;

    /**
     * 组件名或路径值
     * pageType=component 时，存储组件名（如 RoleMenuDialog）
     * pageType=url 时，存储页面路径（如 /system/role-menu-permission）
     */
    private String pageValue;

    /**
     * SQL语句。
     * 历史 config_json 可能把语句写在 url 而不是 sqlText，反序列化时折进本字段。
     * 不另建 url 字段，通过 setSqlText / setLegacyUrl 保证无论 JSON 字段顺序如何，非空 sqlText 始终优先于 url。
     */
    private String sqlText;

    /**
     * API地址
     */
    private String apiUrl;

    /**
     * API请求方式 (GET, POST, PUT, DELETE)
     */
    private String apiMethod;

    /**
     * API请求参数 (JSON格式)
     */
    private String apiParams;

    /**
     * 配置类型：sql（SQL语句）、api（API接口）、page（页面配置）、procedure（存储过程）
     * 用于明确标识按钮使用的配置方式，避免通过推断判断
     */
    private String buttonConfigType;

    /**
     * 弹窗页面配置
     * 当 pageType 为 "configPage" 时使用
     * 与 pageType/pageValue 互斥
     */
    private ButtonPageConfigDO pageConfig;

    // ==================== 存储过程配置字段 ====================

    /**
     * 存储过程名称
     * 当 buttonConfigType 为 "procedure" 时使用
     * 例如: sp_update_user_status, sp_check_user_exists
     */
    private String procedureName;

    /**
     * 存储过程参数配置（JSON格式）
     * 当 buttonConfigType 为 "procedure" 时使用
     * 示例：[{"name":"p_id","type":"IN","dataType":"BIGINT","value":"#{id}"},{"name":"p_result","type":"OUT","dataType":"INT"}]
     */
    private String procedureParams;

    /**
     * 存储过程返回结果配置
     * 当 buttonConfigType 为 "procedure" 时使用
     * resultSet: 返回结果集（SELECT查询结果）
     * outParams: 返回OUT/INOUT参数的值
     * both: 同时返回结果集和OUT参数
     */
    private String procedureReturnType;

    /** 按选中主键逐条绑定到此参数，空值表示只调用一次。 */
    private String procedureBatchField;

    // ==================== 表单字段配置字段 ====================

    /**
     * 按钮表单字段配置（JSON格式）
     * 当按钮需要独立的表单字段配置时使用
     * 如果为空，则使用全局的列配置（columnList）
     *
     * 使用场景：
     * 1. 同一表格有多个编辑按钮，每个按钮显示不同的字段
     * 2. 按钮需要特定的字段验证规则
     * 3. 按钮需要自定义控件类型或数据源
     *
     * 示例：[{"field":"name","columnName":"NAME","controlTypeCode":"ControlType_String","isHidden":false,"isReadonly":false}]
     */
    private String formFields;

    // ==================== 按钮行为配置字段 ====================

    /**
     * 按钮颜色类型
     * 用于自定义操作按钮和自定义弹窗按钮的颜色配置
     * 可选值：primary（蓝色）、success（绿色）、warning（橙色）、danger（红色）、info（灰色）
     * 为空时使用默认颜色
     */
    @JsonProperty("colorType")
    private String colorType;

    /**
     * 是否显示表单
     * true=点击按钮显示表单，false=直接执行操作
     * 默认值：false
     */
    @JsonProperty("showForm")
    private Boolean showForm;

    /** 主表编辑按钮是否在当前行编辑，默认使用弹窗。 */
    private Boolean inlineEdit;

    /**
     * 是否需要选择表格数据
     * true=必须选择数据，false=不强制
     * 默认值：true
     */
    @JsonProperty("requireSelection")
    private Boolean requireSelection;

    /**
     * 选择模式
     * single=单选，multiple=多选，none=不需要选择
     * 默认值：multiple
     */
    @JsonProperty("selectionMode")
    private String selectionMode;

    /**
     * 表单对话框标题（可选）
     * 留空则使用默认标题："操作 - {按钮名称}"
     */
    @JsonProperty("formDialogTitle")
    private String formDialogTitle;

    /**
     * 表单提交按钮文本（可选）
     * 留空则使用默认文本："确定"
     */
    @JsonProperty("formSubmitText")
    private String formSubmitText;

    // ==================== 多条SQL配置字段 ====================

    /**
     * 是否允许执行多条SQL
     * true=允许在sqlText中配置多条用分号分隔的SQL语句
     * false=只能配置单条SQL语句
     * 默认值：true
     */
    @JsonProperty("allowMultipleSql")
    private Boolean allowMultipleSql;

    /**
     * 最大SQL数量限制
     * 当allowMultipleSql为true时,限制单次执行的SQL语句数量
     * 默认值：10
     * 最小值：1
     * 最大值：50
     */
    @JsonProperty("maxSqlCount")
    private Integer maxSqlCount;

    /**
     * 非空 sqlText 始终优先于历史 url；若先读到非空 url 后读到空 sqlText，保留 url。
     */
    @JsonProperty("sqlText")
    public void setSqlText(String sqlText) {
        if (StringUtils.hasText(sqlText) || !StringUtils.hasText(this.sqlText)) {
            this.sqlText = sqlText;
        }
    }

    /**
     * 仅当 sqlText 为空时，才接受历史键 url 上的语句。
     * sqlText 已有内容时保持不变，且仅反序列化写入，不序列化输出 url。
     */
    @JsonProperty(value = "url", access = JsonProperty.Access.WRITE_ONLY)
    public void setLegacyUrl(String url) {
        if (!StringUtils.hasText(this.sqlText) && StringUtils.hasText(url)) {
            this.sqlText = url;
        }
    }
}
