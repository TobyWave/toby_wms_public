package com.example.wms.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步执行器配置
 */
@Configuration
@EnableAsync
public class AsyncExecutorConfig {

    /**
     * 导出任务专用线程池
     */
    @Bean("exportExecutor")
    public Executor exportExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        // 核心线程数
        executor.setCorePoolSize(2);
        // 最大线程数
        executor.setMaxPoolSize(5);
        // 队列容量
        executor.setQueueCapacity(16);
        // 线程名前缀
        executor.setThreadNamePrefix("export-");
        // 队列满时拒绝提交，避免在 HTTP 线程生成文件
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        // 等待所有任务完成后再关闭线程池
        executor.setWaitForTasksToCompleteOnShutdown(true);
        // 最大等待时间
        executor.setAwaitTerminationSeconds(60);
        executor.setTaskDecorator(com.example.wms.logging.RequestTraceFilter::decorate);
        executor.initialize();
        return executor;
    }

    /**
     * 定时任务专用调度器
     */
    @Bean("taskScheduler")
    public ThreadPoolTaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        // 调度线程池大小
        scheduler.setPoolSize(5);
        // 线程名前缀
        scheduler.setThreadNamePrefix("scheduled-task-");
        // 等待所有任务完成后再关闭
        scheduler.setWaitForTasksToCompleteOnShutdown(true);
        // 最大等待时间
        scheduler.setAwaitTerminationSeconds(60);
        // 拒绝策略：由调用线程执行
        scheduler.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        scheduler.initialize();
        return scheduler;
    }

    /**
     * 通知推送专用线程池
     */
    @Bean("notificationExecutor")
    public Executor notificationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(20);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("notification-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.setTaskDecorator(com.example.wms.logging.RequestTraceFilter::decorate);
        executor.initialize();
        return executor;
    }

    /**
     * 通知异步任务专用线程池
     */
    @Bean("notificationTaskExecutor")
    public Executor notificationTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("notification-task-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.setTaskDecorator(com.example.wms.logging.RequestTraceFilter::decorate);
        executor.initialize();
        return executor;
    }
}
