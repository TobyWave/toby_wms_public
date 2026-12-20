package com.example.wms;

import com.example.wms.modules.system.service.ScheduledTaskService;
import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@Slf4j
@SpringBootApplication
@MapperScan("com.example.wms.modules.**.mapper")
@EnableScheduling
public class WmsApplication implements ApplicationRunner {

    @Autowired(required = false)
    private ScheduledTaskService scheduledTaskService;

    public static void main(String[] args) {
        SpringApplication.run(WmsApplication.class, args);
    }

    @Override
    public void run(ApplicationArguments args) {
        // 恢复运行中的定时任务
        if (scheduledTaskService != null) {
            try {
                log.info("开始恢复运行中的定时任务...");
                scheduledTaskService.restoreRunningTasks();
                log.info("定时任务恢复完成");
            } catch (Exception e) {
                log.error("定时任务恢复失败", e);
            }
        }
    }
}