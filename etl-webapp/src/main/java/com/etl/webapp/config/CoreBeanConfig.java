package com.etl.webapp.config;

import com.etl.core.registry.PluginLifecycleManager;
import com.etl.core.registry.PluginRegistry;
import com.etl.core.security.SecretManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 核心 Bean 配置 — 将单例对象注册为 Spring Bean，供 @Autowired 注入。
 */
@Configuration
public class CoreBeanConfig {

    @Bean
    public PluginRegistry pluginRegistry() {
        return PluginRegistry.getInstance();
    }

    @Bean
    public PluginLifecycleManager pluginLifecycleManager(PluginRegistry registry) {
        return new PluginLifecycleManager(registry);
    }

    @Bean
    public SecretManager secretManager() {
        return new SecretManager();
    }
}
