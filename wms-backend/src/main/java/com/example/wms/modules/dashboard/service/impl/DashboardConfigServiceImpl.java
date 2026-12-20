package com.example.wms.modules.dashboard.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wms.entity.DashboardConfig;
import com.example.wms.exception.BusinessException;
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
        var where = new LambdaQueryWrapper<DashboardConfig>().eq(DashboardConfig::getId, request.getId());
        if (!Integer.valueOf(1).equals(request.getIsActive())) where.eq(DashboardConfig::getIsDefault, 0);
        if (dashboardConfigMapper.update(config, where) != 1) {
            throw new BusinessException("配置不存在或正在作为默认首页使用，无法停用");
        }
        return getConfigById(request.getId());
    }

    @Override
    @Transactional
    public void deleteConfig(Long id) {
        if (dashboardConfigMapper.delete(new LambdaQueryWrapper<DashboardConfig>()
                .eq(DashboardConfig::getId, id).eq(DashboardConfig::getIsDefault, 0)) != 1) {
            throw new BusinessException("配置不存在或正在作为默认首页使用，无法删除");
        }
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
        if (dashboardConfigMapper.update(config, new LambdaQueryWrapper<DashboardConfig>()
                .eq(DashboardConfig::getId, id).eq(DashboardConfig::getIsActive, 1)) != 1) {
            throw new BusinessException("只能将已启用的配置设为默认首页");
        }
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
