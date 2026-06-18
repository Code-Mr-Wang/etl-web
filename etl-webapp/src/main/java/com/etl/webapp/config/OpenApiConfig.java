package com.etl.webapp.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI / Swagger 配置 — 提供 /swagger-ui/index.html 交互式文档。
 *
 * <p>访问入口（开发环境）：</p>
 * <ul>
 *   <li>Swagger UI: <a href="http://localhost:8080/swagger-ui/index.html">http://localhost:8080/swagger-ui/index.html</a></li>
 *   <li>OpenAPI JSON: <a href="http://localhost:8080/v3/api-docs">http://localhost:8080/v3/api-docs</a></li>
 * </ul>
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI etlWebOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("ETL Web Platform API")
                        .version("3.0.0")
                        .description("ETL 可视化编排平台后端 REST API。\n\n"
                                + "支持流程（Pipeline）的 CRUD、校验、执行，以及插件查询和执行状态监控。")
                        .contact(new Contact()
                                .name("ETL Web 团队")
                                .email("dev@etl-web.local"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .servers(List.of(
                        new Server()
                                .url("/")
                                .description("当前部署环境")));
    }
}
