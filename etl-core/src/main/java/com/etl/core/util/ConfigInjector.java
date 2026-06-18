package com.etl.core.util;

import com.etl.core.meta.ConditionalRule;
import com.etl.core.meta.FieldDef;
import com.etl.core.meta.PluginManifest;
import com.etl.core.security.SecretManager;
import com.etl.spi.annotations.ConfigField;

import java.lang.reflect.Field;
import java.util.Map;

/**
 * 通用配置注入器 — 通过反射将 config Map 的值注入到插件实例的 @ConfigField 字段。
 *
 * <p>这是元数据驱动架构的关键组件：插件开发者只需在字段上标注 @ConfigField，
 * 框架运行时根据注解元数据自动完成类型转换和注入，无需手写 applyConfig 方法。</p>
 *
 * <h3>支持的特性</h3>
 * <ul>
 *   <li>按字段类型自动转换（int/Integer/double/Double/boolean/Boolean/String）</li>
 *   <li>跳过条件联动不满足的字段（ConditionalRule，避免污染隐藏字段的旧值）</li>
 *   <li>敏感字段（secretKey）通过 SecretManager 解密</li>
 * </ul>
 */
public final class ConfigInjector {

    private final SecretManager secretManager;

    public ConfigInjector() {
        this(null);
    }

    public ConfigInjector(SecretManager secretManager) {
        this.secretManager = secretManager;
    }

    /**
     * 将 config Map 注入到插件实例的字段。
     *
     * @param instance    插件实例
     * @param config      用户配置值（key=字段名）
     * @param manifest    插件元数据（用于查询字段定义、条件规则、敏感标记）
     */
    public void inject(Object instance, Map<String, Object> config, PluginManifest manifest) {
        if (instance == null || config == null) return;

        Class<?> clazz = instance.getClass();
        for (Field field : getAllFields(clazz)) {
            ConfigField annotation = field.getAnnotation(ConfigField.class);
            // 注解保留策略是 SOURCE（编译期已生成 manifest），运行时拿不到注解；
            // 因此改从 manifest.configSchema.fields 查找字段定义。
            FieldDef fieldDef = findFieldDef(manifest, field.getName());
            if (fieldDef == null) continue;

            // 1. 条件联动：若字段被隐藏（条件不满足），跳过注入，保留默认值
            if (fieldDef.getConditional() != null && !evaluateConditional(fieldDef.getConditional(), config, manifest)) {
                continue;
            }

            // 2. config 中未提供该字段值，跳过（保留字段默认值）
            if (!config.containsKey(field.getName())) continue;

            Object rawValue = config.get(field.getName());
            Object value = resolveValue(field, fieldDef, rawValue);
            setFieldValue(instance, field, value);
        }
    }

    /** 解析字段值：处理敏感字段解密 + 类型转换 */
    private Object resolveValue(Field field, FieldDef fieldDef, Object rawValue) {
        Object value = rawValue;

        // 敏感字段解密
        if (fieldDef.isSecretKey() && secretManager != null && value instanceof String s && s.startsWith("kms://")) {
            value = secretManager.decrypt(null, field.getName(), s);
        }

        return convertType(value, field.getType(), fieldDef.getType());
    }

    /** 按目标字段类型转换 */
    private Object convertType(Object value, Class<?> targetType, String fieldType) {
        if (value == null) return null;
        String str = value instanceof String ? (String) value : String.valueOf(value);

        if (targetType == int.class || targetType == Integer.class) {
            return parseInt(str);
        }
        if (targetType == long.class || targetType == Long.class) {
            return parseLong(str);
        }
        if (targetType == double.class || targetType == Double.class) {
            return parseDouble(str);
        }
        if (targetType == boolean.class || targetType == Boolean.class) {
            return Boolean.parseBoolean(str.trim());
        }
        return value;
    }

    /** 评估条件联动规则 */
    private boolean evaluateConditional(ConditionalRule rule, Map<String, Object> config, PluginManifest manifest) {
        try {
            Object actualValue = config.get(rule.getField());
            return rule.evaluate(actualValue);
        } catch (Exception e) {
            return true; // 评估失败默认显示
        }
    }

    private FieldDef findFieldDef(PluginManifest manifest, String fieldName) {
        if (manifest == null || manifest.getConfigSchema() == null
                || manifest.getConfigSchema().getFields() == null) return null;
        return manifest.getConfigSchema().getFields().stream()
                .filter(f -> fieldName.equals(f.getName()))
                .findFirst()
                .orElse(null);
    }

    private void setFieldValue(Object instance, Field field, Object value) {
        try {
            field.setAccessible(true);
            field.set(instance, value);
        } catch (Exception e) {
            // 类型不匹配等异常，跳过该字段（保留默认值）
        }
    }

    /** 递归获取类及父类的所有字段 */
    private java.util.List<Field> getAllFields(Class<?> clazz) {
        java.util.List<Field> fields = new java.util.ArrayList<>();
        while (clazz != null && clazz != Object.class) {
            for (Field f : clazz.getDeclaredFields()) {
                fields.add(f);
            }
            clazz = clazz.getSuperclass();
        }
        return fields;
    }

    private static int parseInt(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; }
    }

    private static long parseLong(String s) {
        try { return Long.parseLong(s.trim()); } catch (Exception e) { return 0L; }
    }

    private static double parseDouble(String s) {
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return 0d; }
    }
}
