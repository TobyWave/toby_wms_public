package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.wms.entity.SysOperLog;
import com.example.wms.modules.system.mapper.OperLogMapper;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 操作日志服务
 *
 * @author WMS System
 * @since 2026-01-29
 */
@Service
public class OperLogService extends ServiceImpl<OperLogMapper, SysOperLog> {

    private static final Logger log = LoggerFactory.getLogger(OperLogService.class);

    /**
     * 异步保存日志
     *
     * @param operLog 操作日志
     */
    @Async("logTaskExecutor")
    public void saveAsync(SysOperLog operLog) {
        try {
            save(operLog);
        } catch (Exception e) {
            log.error("操作日志保存失败", e);
        }
    }

    /**
     * 分页查询日志
     *
     * @param page 分页对象
     * @param query 查询条件
     * @return 分页结果
     */
    public IPage<SysOperLog> selectLogPage(Page<SysOperLog> page, SysOperLog query) {
        LambdaQueryWrapper<SysOperLog> wrapper = new LambdaQueryWrapper<>();

        // 模块名称
        if (StringUtils.isNotBlank(query.getModule())) {
            wrapper.like(SysOperLog::getModule, query.getModule());
        }

        if (StringUtils.isNotBlank(query.getOperationName())) {
            wrapper.like(SysOperLog::getOperationName, query.getOperationName());
        }
        if (StringUtils.isNotBlank(query.getOperationTarget())) {
            wrapper.like(SysOperLog::getOperationTarget, query.getOperationTarget());
        }

        // 业务类型
        if (StringUtils.isNotBlank(query.getBusinessType())) {
            wrapper.eq(SysOperLog::getBusinessType, query.getBusinessType());
        }

        // 操作用户名
        if (StringUtils.isNotBlank(query.getOperUsername())) {
            wrapper.like(SysOperLog::getOperUsername, query.getOperUsername());
        }

        // 状态
        if (query.getStatus() != null) {
            wrapper.eq(SysOperLog::getStatus, query.getStatus());
        }

        // 时间范围查询（如果前端传递了时间范围，可以在这里处理）
        // 例如：query.getOperStartTime() 和 query.getOperEndTime()

        // 按操作时间倒序排列
        wrapper.orderByDesc(SysOperLog::getOperTime);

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

        LambdaQueryWrapper<SysOperLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.le(SysOperLog::getOperTime, expireTime);

        int count = Math.toIntExact(count(wrapper));
        remove(wrapper);

        log.info("清理了 {} 条过期的操作日志", count);
        return count;
    }
}
