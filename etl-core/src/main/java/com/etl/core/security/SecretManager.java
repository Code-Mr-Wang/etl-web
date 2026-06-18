package com.etl.core.security;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 密钥管理器 — 敏感字段的加密存储与运行时解密。
 * 默认实现使用内存 Map，预留 KMS 集成接口。
 */
public class SecretManager {
    private final Map<String, String> encryptedStore = new ConcurrentHashMap<>();

    /** 加密字段并返回引用标识 */
    public String encrypt(String pluginId, String fieldName, String value) {
        String key = pluginId + ":" + fieldName;
        // 简化的加密（生产环境应使用 KMS）
        String ref = "kms://" + key + "/" + Integer.toHexString(value.hashCode());
        encryptedStore.put(ref, value);
        return ref;
    }

    /** 解密引用标识为原始值 */
    public String decrypt(String pluginId, String fieldName, String encryptedRef) {
        if (encryptedRef == null || !encryptedRef.startsWith("kms://")) {
            return encryptedRef; // 非 KMS 引用，原样返回
        }
        return encryptedStore.getOrDefault(encryptedRef, null);
    }

    /** 更新已存储的密钥 */
    public void update(String ref, String newValue) {
        if (encryptedStore.containsKey(ref)) {
            encryptedStore.put(ref, newValue);
        }
    }
}
