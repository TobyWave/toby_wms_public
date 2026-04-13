package com.example.wms.modules.dashboard.service;

import com.example.wms.modules.dashboard.dto.DashboardStatsResponse;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 首页WebSocket推送服务
 */
@Service
public class DashboardWebSocketService {

    private final SimpMessagingTemplate messagingTemplate;
    private final DashboardStatsService dashboardStatsService;

    public DashboardWebSocketService(SimpMessagingTemplate messagingTemplate,
                                     DashboardStatsService dashboardStatsService) {
        this.messagingTemplate = messagingTemplate;
        this.dashboardStatsService = dashboardStatsService;
    }

    /**
     * 推送概览数据更新
     */
    public void pushOverviewUpdate(DashboardStatsResponse stats) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "overview");
        message.put("data", stats);
        message.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/dashboard/overview", message);
    }

    /**
     * 推送库存数据更新
     */
    public void pushInventoryUpdate(String data) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "inventory");
        message.put("data", data);
        message.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/dashboard/inventory", message);
    }

    /**
     * 推送入库数据更新
     */
    public void pushInboundUpdate(String data) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "inbound");
        message.put("data", data);
        message.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/dashboard/inbound", message);
    }

    /**
     * 推送出库数据更新
     */
    public void pushOutboundUpdate(String data) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "outbound");
        message.put("data", data);
        message.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/dashboard/outbound", message);
    }

    /**
     * 定时推送概览数据（每30秒）
     * 注意：这只是为了演示，实际生产环境应该在数据变化时才推送
     */
    @Scheduled(fixedRate = 30000)
    public void scheduledPushOverview() {
        try {
            DashboardStatsResponse stats = dashboardStatsService.getOverview();
            pushOverviewUpdate(stats);
        } catch (Exception e) {
            // 静默处理，避免定时任务异常影响其他功能
        }
    }

    /**
     * 手动触发所有数据推送（用于测试）
     */
    public void pushAllData() {
        try {
            // 推送概览数据
            DashboardStatsResponse stats = dashboardStatsService.getOverview();
            pushOverviewUpdate(stats);

            // 推送其他统计数据
            pushInventoryUpdate(dashboardStatsService.getInventoryStats(null, null));
            pushInboundUpdate(dashboardStatsService.getInboundStats(null, null));
            pushOutboundUpdate(dashboardStatsService.getOutboundStats(null, null));
        } catch (Exception e) {
            // 静默处理
        }
    }
}
