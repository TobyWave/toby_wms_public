package com.example.wms.modules.agent;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class AgentDisabledTest {
    @Configuration(proxyBeanMethods = false)
    @ComponentScan(basePackageClasses = AgentService.class)
    static class AgentScan {}

    @Test
    void disabledEvenWithConfiguredModels() {
        new ApplicationContextRunner().withUserConfiguration(AgentScan.class)
                .withPropertyValues("agent.copilot.users=*", "agent.copilot.model=test",
                        "agent.copilot.url=http://localhost/chat/completions")
                .run(context -> assertThat(context).hasNotFailed()
                        .doesNotHaveBean(AgentService.class).doesNotHaveBean(AgentActionService.class)
                        .doesNotHaveBean(AgentController.class).doesNotHaveBean(AgentActionController.class)
                        .doesNotHaveBean(AgentFilterController.class).doesNotHaveBean(ModelAdminController.class));
    }
}
