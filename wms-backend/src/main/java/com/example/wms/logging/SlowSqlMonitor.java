package com.example.wms.logging;

import net.ttddyy.dsproxy.support.ProxyDataSourceBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.Locale;

@Component
public class SlowSqlMonitor implements BeanPostProcessor {
    private static final Logger LOG = LoggerFactory.getLogger("wms.slowSql");
    private final long threshold;

    public SlowSqlMonitor(@Value("${wms.slow-sql-ms:1000}") long threshold) {
        this.threshold = threshold;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String name) {
        if (!(bean instanceof DataSource source) || threshold <= 0 || !"dataSource".equals(name)) return bean;
        return ProxyDataSourceBuilder.create(source).afterQuery((execution, queries) -> {
            long ms = execution.getElapsedTime();
            if (ms < threshold && execution.isSuccess()) return;
            String sql = queries.isEmpty() ? null : queries.getFirst().getQuery();
            String operation = sql == null ? "" : sql.stripLeading().split("\\s+", 2)[0].toUpperCase(Locale.ROOT);
            if (!operation.matches("SELECT|UPDATE|INSERT|DELETE|CALL|WITH|REPLACE")) operation = "OTHER";
            // 仅记录语句指纹，避免泄露绑定参数或 SQL 中的字面量。
            var event = !execution.isSuccess() ? LOG.atError() : ms >= 3000 ? LOG.atWarn() : LOG.atInfo();
            event.log("JDBC operation={} sqlHash={} durationMs={} success={} critical={}",
                    operation, Integer.toHexString(java.util.Objects.hashCode(sql)), ms, execution.isSuccess(), ms >= 10000);
        }).build();
    }
}
