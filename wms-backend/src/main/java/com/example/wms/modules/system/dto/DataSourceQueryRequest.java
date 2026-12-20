package com.example.wms.modules.system.dto;

import lombok.Data;

/**
 * 数据源查询请求。
 * 运行时使用 menuId + columnField；设计预览使用 sql + preview=true。
 * sql 不再必填，避免和运行时定位契约冲突。
 */
@Data
public class DataSourceQueryRequest {

    private Long menuId;

    private String columnField;

    private String buttonCode;

    private Integer detailTableIndex;

    private String parentButtonCode;

    private String sql;

    private Boolean preview;

}
