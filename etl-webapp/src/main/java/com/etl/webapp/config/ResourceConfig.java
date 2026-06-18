package com.etl.webapp.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 静态资源配置 — 处理 favicon.ico 等常见浏览器请求。
 *
 * <p>将 /favicon.ico 重定向到 /favicon.svg，避免浏览器自动请求产生 404 日志。</p>
 */
@Configuration
public class ResourceConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        // /favicon.ico → /favicon.svg 重定向（避免依赖二进制 ico 格式）
        registry.addRedirectViewController("/favicon.ico", "/favicon.svg");
    }
}
