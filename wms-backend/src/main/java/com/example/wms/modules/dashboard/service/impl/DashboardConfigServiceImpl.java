package com.example.wms.modules.dashboard.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wms.entity.DashboardConfig;
import com.example.wms.modules.dashboard.dto.DashboardConfigQueryRequest;
import com.example.wms.modules.dashboard.dto.DashboardConfigRequest;
import com.example.wms.modules.dashboard.dto.DashboardConfigResponse;
import com.example.wms.modules.dashboard.dto.PageResponse;
import com.example.wms.modules.dashboard.mapper.DashboardConfigMapper;
import com.example.wms.modules.dashboard.service.DashboardConfigService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 首页配置Service实现
 */
@Service
public class DashboardConfigServiceImpl implements DashboardConfigService {

    @Autowired
    private DashboardConfigMapper dashboardConfigMapper;

    @Override
    public DashboardConfigResponse getDefaultConfig() {
        LambdaQueryWrapper<DashboardConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DashboardConfig::getIsDefault, 1)
                .eq(DashboardConfig::getIsActive, 1);
        DashboardConfig config = dashboardConfigMapper.selectOne(wrapper);
        return toResponse(config);
    }

    @Override
    public PageResponse<DashboardConfigResponse> getConfigList(DashboardConfigQueryRequest request) {
        LambdaQueryWrapper<DashboardConfig> wrapper = new LambdaQueryWrapper<>();

        if (request.getConfigType() != null) {
            wrapper.eq(DashboardConfig::getConfigType, request.getConfigType());
        }
        if (request.getIsActive() != null) {
            wrapper.eq(DashboardConfig::getIsActive, request.getIsActive());
        }

        wrapper.orderByDesc(DashboardConfig::getUpdateTime);

        Page<DashboardConfig> page = new Page<>(request.getPage(), request.getPageSize());
        Page<DashboardConfig> result = dashboardConfigMapper.selectPage(page, wrapper);

        PageResponse<DashboardConfigResponse> response = new PageResponse<>();
        response.setList(result.getRecords().stream()
                .map(this::toResponse)
                .toList());
        response.setTotal(result.getTotal());
        response.setPage(request.getPage());
        response.setPageSize(request.getPageSize());

        return response;
    }

    @Override
    public DashboardConfigResponse getConfigById(Long id) {
        DashboardConfig config = dashboardConfigMapper.selectById(id);
        return toResponse(config);
    }

    @Override
    @Transactional
    public DashboardConfigResponse createConfig(DashboardConfigRequest request) {
        DashboardConfig config = new DashboardConfig();
        BeanUtils.copyProperties(request, config);
        config.setIsDefault(0);
        dashboardConfigMapper.insert(config);
        return toResponse(config);
    }

    @Override
    @Transactional
    public DashboardConfigResponse updateConfig(DashboardConfigRequest request) {
        DashboardConfig config = new DashboardConfig();
        BeanUtils.copyProperties(request, config);
        dashboardConfigMapper.updateById(config);
        return toResponse(config);
    }

    @Override
    @Transactional
    public void deleteConfig(Long id) {
        dashboardConfigMapper.deleteById(id);
    }

    @Override
    @Transactional
    public void setDefaultConfig(Long id) {
        // 先取消所有默认配置
        dashboardConfigMapper.clearDefaultConfig();
        // 设置新的默认配置
        DashboardConfig config = new DashboardConfig();
        config.setId(id);
        config.setIsDefault(1);
        dashboardConfigMapper.updateById(config);
    }

    private DashboardConfigResponse toResponse(DashboardConfig config) {
        if (config == null) {
            return null;
        }
        DashboardConfigResponse response = new DashboardConfigResponse();
        BeanUtils.copyProperties(config, response);
        return response;
    }
}
