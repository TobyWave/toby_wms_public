package com.example.wms.modules.system.dto;

import lombok.Data;

import java.util.Map;

/**
 * 动态查询请求DTO
 * 用于动态SQL配置菜单的数据查询
 */
@Data
public class DynamicQueryRequest {

    /**
     * 菜单ID
     */
    private Long menuId;

    /** 单据保存后按主键定位页码 */
    private String locateKey;

    /**
     * 分页页码
     */
    private Integer pageNum;

    /**
     * 分页大小
     */
    private Integer pageSize;

    /**
     * 查询参数(动态键值对)
     */
    private Map<String, Object> params;

    /**
     * 已废弃。非空则拒绝执行，SQL 只来自菜单配置。
     */
    private String sql;

    /**
     * 要执行的按钮编码。有值时进入按钮执行，而不是列表查询。
     */
    private String buttonCode;

    /**
     * 弹窗页面所属按钮编码。列表、从表、树和弹窗内按钮都用它定位 pageConfig。
     */
    private String parentButtonCode;

    /**
     * 从表索引（用于主从表查询）
     * 当指定此参数时，后端会从菜单配置的detailTables中获取对应从表的SQL进行查询
     */
    private Integer detailTableIndex;

    /**
     * 主表主键值（用于主从表查询）
     * 用于拼接从表的外键条件
     * 支持字符串类型（如UUID）和数字类型
     * @deprecated 使用 parentData 替代，支持多字段关联
     */
    @Deprecated
    private String masterKeyValue;

    /**
     * 父页面数据（用于 dataMapping 多字段关联）
     * 当使用 dataMapping 配置时，前端需要传递父页面的行数据
     * 后端会根据 dataMapping 配置从 parentData 中提取对应字段的值
     *
     * 示例：如果 dataMapping 配置了 [{ sourceField: "id", targetField: "project_id" }]
     * 则会从 parentData 中获取 id 字段的值，作为 project_id 的查询条件
     */
    private Map<String, Object> parentData;

    /**
     * 排序字段
     */
    private String sortField;

    /**
     * 排序规则: ASC/DESC
     */
    private String sortOrder;

    /**
     * 语言代码（用于多语言）
     */
    private String locale;

    /**
     * 多语言配置 JSON（用于列名、按钮名等翻译）
     */
    private String i18nConfig;

    /**
     * 弹窗页面列配置 JSON（用于按钮 SQL 执行时获取密码字段、主键字段等配置）
     * <p>
     * 当此字段有值时，优先使用此配置而不是从菜单配置中查询。
     * </p>
     * <p>
     * 使用场景：弹窗动态页面内的按钮执行 SQL 时，需要使用弹窗页面的列配置
     * （如主键字段名、密码字段等），而不是主页面的列配置。
     * </p>
     * <p>
     * 前端通过 params 传递此参数，参数名为 "_pageColumnConfig"
     * </p>
     */
    private String pageColumnConfig;

}
