package com.example.wms.modules.dashboard.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * WMS统计数据响应
 */
@Data
@Schema(description = "WMS统计数据响应")
public class DashboardStatsResponse {

    @Schema(description = "库存总量")
    private Integer totalInventory;

    @Schema(description = "SKU种类数")
    private Integer skuCount;

    @Schema(description = "今日入库")
    private Integer todayInbound;

    @Schema(description = "今日入库订单数")
    private Integer todayInboundOrders;

    @Schema(description = "今日出库")
    private Integer todayOutbound;

    @Schema(description = "今日出库订单数")
    private Integer todayOutboundOrders;

    @Schema(description = "库存预警数")
    private Integer lowStockCount;

    @Schema(description = "待处理订单数")
    private Integer pendingOrders;
}
