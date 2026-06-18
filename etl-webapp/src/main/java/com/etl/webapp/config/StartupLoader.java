package com.etl.webapp.config;

import com.etl.core.registry.PluginLifecycleManager;
import com.etl.core.registry.PluginRegistry;
import com.etl.webapp.service.PluginService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动加载器 — 执行插件生命周期 + 同步元数据到数据库。
 * PluginRegistry 和 SecretManager 由 CoreBeanConfig 注册为 Bean。
 */
@Component
public class StartupLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupLoader.class);

    @Autowired
    private PluginRegistry pluginRegistry;

    @Autowired
    private PluginLifecycleManager lifecycleManager;

    @Autowired
    private PluginService pluginService;

    @Value("${server.port:8080}")
    private int serverPort;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        log.info("══════════════════════════════════════════");
        log.info("  ETL Web 平台 v3.0 启动中...");
        log.info("  数据库: H2 (dev) / 达梦 DM8 (--spring.profiles.active=dm)");
        log.info("══════════════════════════════════════════");

        // 插件注册表已在 CoreBeanConfig 通过 getInstance() 初始化
        log.info("插件注册表已加载，共 {} 个插件", pluginRegistry.getAllManifests().size());

        // 执行插件生命周期
        try {
            lifecycleManager.loadAll();
            lifecycleManager.resolveAll();
            lifecycleManager.startAll();
            log.info("插件生命周期启动完成");
        } catch (Exception e) {
            log.warn("插件生命周期启动出现异常（非致命）: {}", e.getMessage());
        }

        // 同步插件元数据到数据库
        try {
            pluginService.syncToDatabase();
            log.info("插件元数据已同步到数据库");
        } catch (Exception e) {
            log.warn("插件元数据同步到数据库失败（非致命）: {}", e.getMessage());
        }

        log.info("══════════════════════════════════════════");
        log.info("  ETL Web 平台启动完成 ✓");
        log.info("  REST API:   http://localhost:{}/api/", serverPort);
        log.info("  Swagger UI: http://localhost:{}/swagger-ui.html", serverPort);
        log.info("  Web UI:     http://localhost:{}/", serverPort);
        log.info("  H2 Console: http://localhost:{}/h2-console", serverPort);
        log.info("──────────────────────────────────────────");
        log.info("  达梦模式: java -jar etl-webapp.jar --spring.profiles.active=dm");
        log.info("══════════════════════════════════════════");
    }
}
