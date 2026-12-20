package com.example.wms.aspect;

import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.wms.common.WmsTables;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Intercepts(@Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class}))
public class SystemUpdateAudit implements Interceptor {
    private final JdbcTemplate jdbc;
    private static final Set<String> TABLES = Set.of(WmsTables.USER, WmsTables.ROLE, WmsTables.CONFIG,
            WmsTables.MENU, WmsTables.DICT_TYPE, WmsTables.DICT_ITEM, WmsTables.SCHEDULED_TASK);
    private static final Map<String, String> LABELS = Map.ofEntries(
            Map.entry("status", "状态"), Map.entry("name", "名称"), Map.entry("code", "编码"),
            Map.entry("username", "账号"), Map.entry("nickname", "昵称"), Map.entry("remark", "备注"),
            Map.entry("description", "描述"), Map.entry("permission_level", "权限等级"),
            Map.entry("config_key", "配置键"), Map.entry("config_value", "配置值"), Map.entry("config_name", "配置名"),
            Map.entry("is_public", "是否公开"), Map.entry("config_group", "配置组"), Map.entry("config_type", "配置类型"),
            Map.entry("dict_name", "字典名称"), Map.entry("dict_code", "字典编码"), Map.entry("item_name", "字典项"),
            Map.entry("item_code", "字典项编码"), Map.entry("item_value", "字典值"), Map.entry("sort_number", "排序"),
            Map.entry("page_name", "菜单名称"), Map.entry("menu_code", "菜单编码"), Map.entry("parent_id", "上级菜单"),
            Map.entry("page_type", "页面类型"), Map.entry("task_name", "任务名称"), Map.entry("cron_expression", "执行周期"));

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        var audit = OperationAudit.current();
        var statement = (MappedStatement) invocation.getArgs()[0];
        if (audit == null || !statement.getId().endsWith(".updateById")
                || !TransactionSynchronizationManager.isActualTransactionActive()) return invocation.proceed();
        Object parameter = invocation.getArgs()[1];
        Object entity = parameter instanceof Map<?, ?> map && map.containsKey("et") ? map.get("et") : parameter;
        var info = entity == null ? null : TableInfoHelper.getTableInfo(entity.getClass());
        if (info == null || !TABLES.contains(info.getTableName())) return invocation.proceed();
        Object id = info.getPropertyValue(entity, info.getKeyProperty());
        Runnable finish = audit.capture(jdbc, info.getTableName(), info.getKeyColumn(), id, LABELS);
        Object result = invocation.proceed();
        if (finish != null && Integer.valueOf(1).equals(result)) finish.run();
        return result;
    }
}
