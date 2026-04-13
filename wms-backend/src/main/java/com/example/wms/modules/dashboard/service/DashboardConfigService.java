package com.example.wms.modules.dashboard.service;

import com.example.wms.modules.dashboard.dto.DashboardConfigQueryRequest;
import com.example.wms.modules.dashboard.dto.DashboardConfigRequest;
import com.example.wms.modules.dashboard.dto.DashboardConfigResponse;
import com.example.wms.modules.dashboard.dto.PageResponse;

/**
 * 首页配置Service接口
 */
public interface DashboardConfigService {

    /**
     * 获取默认首页配置
     */
    DashboardConfigResponse getDefaultConfig();

    /**
     * 获取配置列表（分页）
     */
    PageResponse<DashboardConfigResponse> getConfigList(DashboardConfigQueryRequest request);

    /**
     * 获取指定配置详情
     */
    DashboardConfigResponse getConfigById(Long id);

    /**
     * 创建新配置
     */
    DashboardConfigResponse createConfig(DashboardConfigRequest request);

    /**
     * 更新配置
     */
    DashboardConfigResponse updateConfig(DashboardConfigRequest request);

    /**
     * 删除配置
     */
    void deleteConfig(Long id);

    /**
     * 设为默认配置
     */
    void setDefaultConfig(Long id);
}
