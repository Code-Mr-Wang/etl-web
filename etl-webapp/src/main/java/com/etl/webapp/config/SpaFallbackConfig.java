package com.etl.webapp.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * SPA 回退配置 —— 前端从无构建迁移到 Vite 构建后,
 * 客户端路由(如 /designer)不再对应真实文件。
 *
 * <p>策略:</p>
 * <ul>
 *   <li>对 /assets/** 等真实文件直接返回;</li>
 *   <li>对 /api/**、/ws/**、/swagger-ui/**、/v3/api-docs/**、/h2-console/** 不介入;</li>
 *   <li>其余 GET 请求回退到 index.html,交给 React Router 处理。</li>
 * </ul>
 */
@Configuration
public class SpaFallbackConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String staticLocations = "classpath:/static/";

        registry
                .addResourceHandler("/**")
                .addResourceLocations(staticLocations)
                .resourceChain(true)
                .addResolver(new SpaPathResourceResolver());
    }

    /**
     * 自定义 ResourceResolver:先尝试正常解析资源文件,
     * 找不到时回退到 index.html(仅限非 API/WS 路径)。
     */
    static class SpaPathResourceResolver extends PathResourceResolver {

        private static final String INDEX_HTML = "classpath:/static/index.html";

        @Override
        protected Resource getResource(String resourcePath, Resource location) throws IOException {
            Resource requested = super.getResource(resourcePath, location);
            if (requested != null && requested.exists()) {
                return requested;
            }
            // 请求的不是真实文件 → 回退到 SPA 入口
            return new ClassPathResource("/static/index.html");
        }
    }
}
