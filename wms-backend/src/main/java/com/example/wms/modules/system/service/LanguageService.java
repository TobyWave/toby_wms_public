package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wms.entity.SysLanguage;
import com.example.wms.modules.system.dto.LanguageResponse;
import com.example.wms.modules.system.mapper.LanguageMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 语言配置服务类
 */
@Slf4j
@Service
public class LanguageService {

    @Autowired
    private LanguageMapper languageMapper;

    /**
     * 获取所有启用的语言列表（缓存 24 小时）
     *
     * @return 语言列表
     */
    @Cacheable(value = "languageList", key = "'all'")
    public List<LanguageResponse> getAllEnabledLanguages() {
        log.info("从数据库加载所有启用的语言列表");
        LambdaQueryWrapper<SysLanguage> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysLanguage::getStatus, 1)
                .orderByAsc(SysLanguage::getSortNumber);

        return languageMapper.selectList(queryWrapper).stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    /**
     * 根据代码获取语言（缓存 1 小时）
     *
     * @param code 语言代码
     * @return 语言响应
     */
    @Cacheable(value = "languageList", key = "#code")
    public LanguageResponse getLanguageByCode(String code) {
        log.info("从数据库加载语言配置: {}", code);
        LambdaQueryWrapper<SysLanguage> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysLanguage::getCode, code)
                .eq(SysLanguage::getStatus, 1);

        SysLanguage language = languageMapper.selectOne(queryWrapper);
        return language != null ? convertToResponse(language) : null;
    }

    /**
     * 获取默认语言（缓存 1 小时）
     *
     * @return 默认语言
     */
    @Cacheable(value = "languageList", key = "'default'")
    public LanguageResponse getDefaultLanguage() {
        log.info("从数据库加载默认语言");
        LambdaQueryWrapper<SysLanguage> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysLanguage::getIsDefault, true)
                .eq(SysLanguage::getStatus, 1)
                .last("LIMIT 1");

        SysLanguage language = languageMapper.selectOne(queryWrapper);

        // 如果没有设置默认语言，返回第一个启用的语言
        if (language == null) {
            List<LanguageResponse> enabledLanguages = getAllEnabledLanguages();
            if (!enabledLanguages.isEmpty()) {
                return enabledLanguages.get(0);
            }
        }

        return language != null ? convertToResponse(language) : null;
    }

    /**
     * 检查语言代码是否有效
     *
     * @param code 语言代码
     * @return 是否有效
     */
    public boolean isValidLanguageCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            return false;
        }

        LambdaQueryWrapper<SysLanguage> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysLanguage::getCode, code)
                .eq(SysLanguage::getStatus, 1);

        return languageMapper.selectCount(queryWrapper) > 0;
    }

    /**
     * 清除语言缓存
     * 用于语言配置更新后清除缓存
     */
    @CacheEvict(value = "languageList", allEntries = true)
    public void clearLanguageCache() {
        log.info("清除语言列表缓存");
    }

    /**
     * 转换为响应对象
     *
     * @param language 语言实体
     * @return 语言响应
     */
    private LanguageResponse convertToResponse(SysLanguage language) {
        return LanguageResponse.builder()
                .id(language.getId())
                .code(language.getCode())
                .name(language.getName())
                .nativeName(language.getNativeName())
                .icon(language.getIcon())
                .isDefault(language.getIsDefault())
                .sortNumber(language.getSortNumber())
                .status(language.getStatus())
                .remark(language.getRemark())
                .build();
    }
}
