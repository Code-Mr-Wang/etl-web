package com.etl.webapp.util;

import org.jasypt.encryption.pbe.PooledPBEStringEncryptor;
import org.jasypt.encryption.pbe.config.SimpleStringPBEConfig;

/**
 * Jasypt 加密工具 —— 用于生成 ENC(加密值) 放入配置文件。
 *
 * <p>使用方式：</p>
 * <pre>
 *   1. 设置环境变量 JASYPT_ENCRYPTOR_PASSWORD=your-secret-key
 *   2. 运行此类 main 方法
 *   3. 将输出的加密值放入 application-*.yml 的 ENC(...) 中
 * </pre>
 */
public class JasyptEncryptionUtil {

    public static void main(String[] args) {
        String masterKey = System.getenv("JASYPT_ENCRYPTOR_PASSWORD");
        if (masterKey == null || masterKey.isBlank()) {
            System.err.println("请先设置环境变量: JASYPT_ENCRYPTOR_PASSWORD=your-secret-key");
            System.exit(1);
        }

        // 要加密的明文密码
        String[] plainTexts = {
            "qinghua@123",   // 达梦数据库密码
        };

        PooledPBEStringEncryptor encryptor = new PooledPBEStringEncryptor();
        SimpleStringPBEConfig config = new SimpleStringPBEConfig();
        config.setPassword(masterKey);
        config.setAlgorithm("PBEWITHHMACSHA512ANDAES_256");
        config.setKeyObtentionIterations("1000");
        config.setPoolSize(4);
        config.setProviderName("SunJCE");
        config.setStringOutputType("base64");
        encryptor.setConfig(config);

        System.out.println("=" .repeat(60));
        System.out.println("Jasypt 加密工具");
        System.out.println("算法: PBEWITHHMACSHA512ANDAES_256");
        System.out.println("=" .repeat(60));

        for (String plain : plainTexts) {
            String encrypted = encryptor.encrypt(plain);
            System.out.println("\n明文: " + plain);
            System.out.println("ENC值: " + encrypted);
            System.out.println("配置: ENC(" + encrypted + ")");
        }
    }
}
