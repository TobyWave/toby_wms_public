package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.wms.entity.SysApiLog;
import com.example.wms.modules.system.mapper.ApiLogMapper;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 接口日志服务
 *
 * @author WMS System
 * @since 2026-01-29
 */
@Service
public class ApiLogService extends ServiceImpl<ApiLogMapper, SysApiLog> {

    private static final Logger log = LoggerFactory.getLogger(ApiLogService.class);

    /**
     * 异步保存日志
     *
     * @param apiLog 接口日志
     */
    @Async("logTaskExecutor")
    public void saveAsync(SysApiLog apiLog) {
        try {
            save(apiLog);
        } catch (Exception e) {
            log.error("接口日志保存失败", e);
        }
    }

    /**
     * 分页查询日志
     *
     * @param page 分页对象
     * @param query 查询条件
     * @return 分页结果
     */
    public IPage<SysApiLog> selectLogPage(Page<SysApiLog> page, SysApiLog query) {
        LambdaQueryWrapper<SysApiLog> wrapper = new LambdaQueryWrapper<>();

        // API路径
        if (StringUtils.isNotBlank(query.getApiPath())) {
            wrapper.like(SysApiLog::getApiPath, query.getApiPath());
        }

        // 请求方式
        if (StringUtils.isNotBlank(query.getRequestMethod())) {
            wrapper.eq(SysApiLog::getRequestMethod, query.getRequestMethod());
        }

        // 用户名
        if (StringUtils.isNotBlank(query.getUsername())) {
            wrapper.like(SysApiLog::getUsername, query.getUsername());
        }

        // 状态
        if (query.getStatus() != null) {
            wrapper.eq(SysApiLog::getStatus, query.getStatus());
        }

        // 按请求时间倒序排列
        wrapper.orderByDesc(SysApiLog::getRequestTime);

        return page(page, wrapper);
    }

    /**
     * 清理过期日志
     *
     * @param monthsAgo 清理多少个月前的日志
     * @return 清理的日志数量
     */
    public int cleanExpiredLogs(int monthsAgo) {
        LocalDateTime expireTime = LocalDateTime.now().minusMonths(monthsAgo);

        LambdaQueryWrapper<SysApiLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.le(SysApiLog::getRequestTime, expireTime);

        int count = Math.toIntExact(count(wrapper));
        remove(wrapper);

        log.info("清理了 {} 条过期的接口日志", count);
        return count;
    }
}
