package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wms.entity.SysConfig;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.SysConfigResponse;
import com.example.wms.modules.system.dto.SysConfigUpdateRequest;
import com.example.wms.modules.system.mapper.SysConfigMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 系统配置Service
 */
@Service
public class SysConfigService {

    @Autowired
    private SysConfigMapper sysConfigMapper;

    /**
     * 获取所有配置（管理员）
     */
    public List<SysConfigResponse> getAllConfigs() {
        LambdaQueryWrapper<SysConfig> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysConfig::getStatus, 1)
                .orderByAsc(SysConfig::getSortNumber);

        return sysConfigMapper.selectList(queryWrapper).stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    /**
     * 获取公开配置（所有用户可访问）
     */
    public Map<String, String> getPublicConfigs() {
        LambdaQueryWrapper<SysConfig> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysConfig::getIsPublic, 1)
                .eq(SysConfig::getStatus, 1);

        return sysConfigMapper.selectList(queryWrapper).stream()
                .collect(Collectors.toMap(
                        SysConfig::getConfigKey,
                        config -> config.getConfigValue() != null ? config.getConfigValue() : "",
                        (v1, v2) -> v1
                ));
    }

    /**
     * 根据配置键获取配置值
     */
    public String getConfigValue(String configKey) {
        LambdaQueryWrapper<SysConfig> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysConfig::getConfigKey, configKey)
                .eq(SysConfig::getStatus, 1);

        SysConfig config = sysConfigMapper.selectOne(queryWrapper);
        return config != null ? config.getConfigValue() : null;
    }

    /**
     * 根据配置键获取配置对象
     */
    public SysConfigResponse getConfigByKey(String configKey) {
        LambdaQueryWrapper<SysConfig> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysConfig::getConfigKey, configKey)
                .eq(SysConfig::getStatus, 1);

        SysConfig config = sysConfigMapper.selectOne(queryWrapper);
        if (config == null) {
            throw new BusinessException("配置不存在: " + configKey);
        }

        return convertToResponse(config);
    }

    /**
     * 更新配置
     */
    @Transactional
    public SysConfigResponse updateConfig(SysConfigUpdateRequest request) {
        return updateConfigs(List.of(request)).get(0);
    }

    /**
     * 同一事务保存多项配置。
     */
    @Transactional
    public List<SysConfigResponse> updateConfigs(List<SysConfigUpdateRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new BusinessException("请至少提交一项配置");
        }
        Set<Long> ids = new HashSet<>();
        List<SysConfig> rows = new ArrayList<>();
        for (SysConfigUpdateRequest request : requests) {
            if (request == null || request.getId() == null || !ids.add(request.getId())) {
                throw new BusinessException("配置更新请求无效");
            }
            SysConfig config = sysConfigMapper.selectById(request.getId());
            if (config == null) {
                throw new BusinessException("配置不存在");
            }
            rows.add(config);
        }

        List<SysConfigResponse> saved = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            SysConfig config = rows.get(i);
            config.setConfigValue(requests.get(i).getConfigValue());
            sysConfigMapper.updateById(config);
            saved.add(convertToResponse(config));
        }
        return saved;
    }

    /**
     * 转换为响应DTO
     */
    private SysConfigResponse convertToResponse(SysConfig config) {
        SysConfigResponse response = new SysConfigResponse();
        BeanUtils.copyProperties(config, response);
        return response;
    }
}
