package com.example.wms.modules.dashboard.service;

import com.example.wms.modules.dashboard.dto.DashboardStatsResponse;

/**
 * 首页统计数据Service接口
 */
public interface DashboardStatsService {

    /**
     * 获取首页概览数据
     */
    DashboardStatsResponse getOverview();

    /**
     * 获取库存统计数据
     */
    String getInventoryStats(String startDate, String endDate);

    /**
     * 获取入库统计数据
     */
    String getInboundStats(String startDate, String endDate);

    /**
     * 获取出库统计数据
     */
    String getOutboundStats(String startDate, String endDate);

    /**
     * 获取库位利用率
     */
    String getLocationUsage();

    /**
     * 获取订单完成率
     */
    String getOrderCompletion(String startDate, String endDate);

    /**
     * 获取作业效率统计
     */
    String getOperationEfficiency(String startDate, String endDate);
}
