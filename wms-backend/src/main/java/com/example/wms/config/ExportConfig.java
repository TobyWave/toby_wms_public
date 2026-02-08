package com.example.wms.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 导出配置
 */
@Component
@ConfigurationProperties(prefix = "export")
public class ExportConfig {

    /**
     * 导出文件存储目录
     */
    private String fileDir = "./export";

    /**
     * 单次导出最大行数（超过此数量使用异步导出）
     */
    private int maxSyncRows = 10000;

    /**
     * 异步导出分批大小
     */
    private int asyncBatchSize = 5000;

    /**
     * 导出文件保留天数
     */
    private int fileRetentionDays = 7;

    public String getFileDir() {
        return fileDir;
    }

    public void setFileDir(String fileDir) {
        this.fileDir = fileDir;
    }

    public int getMaxSyncRows() {
        return maxSyncRows;
    }

    public void setMaxSyncRows(int maxSyncRows) {
        this.maxSyncRows = maxSyncRows;
    }

    public int getAsyncBatchSize() {
        return asyncBatchSize;
    }

    public void setAsyncBatchSize(int asyncBatchSize) {
        this.asyncBatchSize = asyncBatchSize;
    }

    public int getFileRetentionDays() {
        return fileRetentionDays;
    }

    public void setFileRetentionDays(int fileRetentionDays) {
        this.fileRetentionDays = fileRetentionDays;
    }
}
