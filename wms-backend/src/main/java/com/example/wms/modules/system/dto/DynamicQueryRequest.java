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
     * 自定义SQL（用于从表查询等场景）
     * 如果提供了此字段，则优先使用此SQL而不是菜单配置中的SQL
     * 注意：此字段需要通过安全验证，仅允许SELECT查询
     */
    private String sql;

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

}
