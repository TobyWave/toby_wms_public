package com.example.wms.modules.system.dto;

import lombok.Data;

/**
 * SQL执行结果记录类
 * 用于记录每条SQL的执行结果,用于日志和调试
 *
 * @author Claude Code
 * @since 2026-04-17
 */
@Data
public class SqlExecutionResult {

    /**
     * 执行顺序
     */
    private Integer order;

    /**
     * SQL语句
     */
    private String sql;

    /**
     * 是否成功
     */
    private Boolean success;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 执行耗时(毫秒)
     */
    private Long executionTime;

    /**
     * 影响行数
     */
    private Integer affectedRows;

    /**
     * 创建一个成功的结果
     *
     * @param order         执行顺序
     * @param sql           SQL语句
     * @param executionTime 执行耗时
     * @param affectedRows  影响行数
     * @return 执行结果
     */
    public static SqlExecutionResult success(Integer order, String sql, Long executionTime, Integer affectedRows) {
        SqlExecutionResult result = new SqlExecutionResult();
        result.setOrder(order);
        result.setSql(sql);
        result.setSuccess(true);
        result.setExecutionTime(executionTime);
        result.setAffectedRows(affectedRows);
        return result;
    }

    /**
     * 创建一个失败的结果
     *
     * @param order         执行顺序
     * @param sql           SQL语句
     * @param errorMessage  错误信息
     * @param executionTime 执行耗时
     * @return 执行结果
     */
    public static SqlExecutionResult failure(Integer order, String sql, String errorMessage, Long executionTime) {
        SqlExecutionResult result = new SqlExecutionResult();
        result.setOrder(order);
        result.setSql(sql);
        result.setSuccess(false);
        result.setErrorMessage(errorMessage);
        result.setExecutionTime(executionTime);
        return result;
    }

    /**
     * 获取结果描述
     *
     * @return 描述文本
     */
    public String getDescription() {
        if (success) {
            return String.format("第%d条SQL执行成功,影响%d行,耗时%dms",
                    order,
                    affectedRows != null ? affectedRows : 0,
                    executionTime != null ? executionTime : 0);
        } else {
            return String.format("第%d条SQL执行失败: %s",
                    order,
                    errorMessage != null ? errorMessage : "未知错误");
        }
    }
}
