package com.etl.webapp.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

/**
 * Jasypt 加密配置 —— 用于加密配置文件中的敏感信息（数据库密码等）。
 *
 * <p>加密密钥通过环境变量 {@code JASYPT_ENCRYPTOR_PASSWORD} 传入，
 * 不硬编码在配置文件中，确保密钥安全。</p>
 *
 * <p>实际加密配置在 {@code application-dm.yml} 中：
 * <pre>{@code
 * jasypt:
 *   encryptor:
 *     password: ${JASYPT_ENCRYPTOR_PASSWORD}
 *     algorithm: PBEWithMD5AndTripleDES
 * }</pre>
 * </p>
 *
 * <h3>生成加密值</h3>
 * <pre>{@code
 * # 方式一：使用 Maven
 * cd etl-webapp
 * set JASYPT_ENCRYPTOR_PASSWORD=EtlWeb@2024Secret!
 * ..\mvnw compile exec:java -Dexec.mainClass=com.etl.webapp.util.JasyptEncryptionUtil
 *
 * # 方式二：直接运行工具类
 * java -cp ... com.etl.webapp.util.JasyptEncryptionUtil
 * }</pre>
 *
 * <h3>启动前必须设置环境变量</h3>
 * <pre>
 * set JASYPT_ENCRYPTOR_PASSWORD=EtlWeb@2024Secret!
 * java -jar etl-webapp.jar
 * </pre>
 */
@Configuration
public class JasyptConfig {
    // jasypt-spring-boot-starter 自动从 application-dm.yml 读取配置
    // 无需自定义 StringEncryptor Bean
}
