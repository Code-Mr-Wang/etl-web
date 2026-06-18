package com.etl.processor;

import com.etl.spi.annotations.Plugin;
import com.etl.spi.annotations.ConfigField;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.tools.Diagnostic;
import javax.tools.FileObject;
import javax.tools.StandardLocation;
import java.io.IOException;
import java.io.Writer;
import java.util.*;

/**
 * 编译时注解处理器 — 从 @Plugin 和 @ConfigField 生成 plugin-manifest.json。
 * 根据文档 Schema 输出完整的 Manifest JSON，放入 META-INF/plugin-manifest.json。
 */
@SupportedAnnotationTypes({"com.etl.spi.annotations.Plugin", "com.etl.spi.annotations.ConfigField"})
@SupportedSourceVersion(SourceVersion.RELEASE_17)
public class PluginMetadataGenerator extends AbstractProcessor {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        for (Element element : roundEnv.getElementsAnnotatedWith(Plugin.class)) {
            if (element.getKind() != ElementKind.CLASS) continue;
            TypeElement typeElement = (TypeElement) element;
            Plugin plugin = typeElement.getAnnotation(Plugin.class);

            Map<String, Object> manifest = buildManifest(plugin, typeElement);
            String json = GSON.toJson(manifest);

            try {
                String fileName = "META-INF/plugin-manifest-" + plugin.id() + ".json";
                FileObject fileObject = processingEnv.getFiler().createResource(
                        StandardLocation.CLASS_OUTPUT, "",
                        fileName, typeElement);
                try (Writer writer = fileObject.openWriter()) {
                    writer.write(json);
                }
                processingEnv.getMessager().printMessage(
                        Diagnostic.Kind.NOTE,
                        "Generated " + fileName + " for " + plugin.id());
            } catch (IOException e) {
                processingEnv.getMessager().printMessage(
                        Diagnostic.Kind.ERROR,
                        "Failed to generate manifest for " + plugin.id() + ": " + e.getMessage());
            }
        }
        return true;
    }

    private Map<String, Object> buildManifest(Plugin plugin, TypeElement typeElement) {
        Map<String, Object> manifest = new LinkedHashMap<>();
        manifest.put("id", plugin.id());
        manifest.put("version", plugin.version());
        manifest.put("displayName", plugin.displayName().isEmpty() ? plugin.id() : plugin.displayName());
        manifest.put("description", plugin.description());
        // ★ 插件实现类全限定名（运行时反射实例化用）
        manifest.put("pluginClass", typeElement.getQualifiedName().toString());
        // ★ 多角色支持：roles 优先，fallback 到 role（向后兼容）
        String[] roles = plugin.roles();
        if (roles.length > 0) {
            manifest.put("roles", Arrays.asList(roles));
            // 同时保留 role 字段以兼容旧版消费者（取第一个角色）
            manifest.put("role", roles[0]);
        } else {
            manifest.put("role", plugin.role());
        }

        // UI 信息
        Map<String, Object> ui = new LinkedHashMap<>();
        ui.put("iconKey", plugin.iconKey());
        ui.put("category", plugin.category());
        ui.put("color", plugin.color());
        manifest.put("ui", ui);

        // 端口信息
        Map<String, Object> ports = new LinkedHashMap<>();
        ports.put("minInputs", plugin.minInputs());
        ports.put("maxInputs", plugin.maxInputs());
        ports.put("minOutputs", plugin.minOutputs());
        ports.put("maxOutputs", plugin.maxOutputs());
        manifest.put("ports", ports);

        // 权限
        List<String> perms = new ArrayList<>();
        for (String p : plugin.permissions()) {
            if (!p.isEmpty()) perms.add(p);
        }
        manifest.put("permissions", perms);

        // 依赖
        List<String> deps = new ArrayList<>();
        for (String d : plugin.dependencies()) {
            if (!d.isEmpty()) deps.add(d);
        }
        manifest.put("dependencies", deps);

        // 配置字段
        Map<String, Object> configSchema = new LinkedHashMap<>();
        List<Map<String, Object>> fields = new ArrayList<>();
        Map<String, Map<String, Object>> groups = new LinkedHashMap<>();

        for (Element enclosed : typeElement.getEnclosedElements()) {
            ConfigField cf = enclosed.getAnnotation(ConfigField.class);
            if (cf == null) continue;

            Map<String, Object> fieldDef = new LinkedHashMap<>();
            String fieldName = enclosed.getSimpleName().toString();
            fieldDef.put("name", fieldName);
            fieldDef.put("label", cf.label());
            fieldDef.put("type", cf.type());
            fieldDef.put("required", cf.required());
            if (!cf.defaultValue().isEmpty()) {
                fieldDef.put("defaultValue", parseValue(cf.type(), cf.defaultValue()));
            }
            if (!cf.placeholder().isEmpty()) {
                fieldDef.put("placeholder", cf.placeholder());
            }
            if (!cf.group().isEmpty()) {
                fieldDef.put("group", cf.group());
                groups.putIfAbsent(cf.group(), createGroupDef(cf.group(), cf.group()));
            }
            if (!Double.isNaN(cf.min()) || !Double.isNaN(cf.max())) {
                Map<String, Object> validation = new LinkedHashMap<>();
                if (!Double.isNaN(cf.min())) validation.put("min", cf.min());
                if (!Double.isNaN(cf.max())) validation.put("max", cf.max());
                fieldDef.put("validation", validation);
            }
            if (!cf.pattern().isEmpty()) {
                Map<String, Object> validation = (Map<String, Object>) fieldDef.computeIfAbsent("validation", k -> new LinkedHashMap<>());
                validation.put("pattern", cf.pattern());
            }
            if (!cf.options().isEmpty()) {
                fieldDef.put("options", parseOptions(cf.options()));
            }
            if (!cf.optionsProvider().isEmpty()) {
                fieldDef.put("optionsProvider", cf.optionsProvider());
            }
            if (!cf.dependsOn().isEmpty()) {
                Map<String, Object> conditional = new LinkedHashMap<>();
                conditional.put("field", cf.dependsOn());
                conditional.put("operator", cf.dependsOperator());
                // dependsValue 不按当前字段类型解析，保持原始字符串以确保条件匹配正确
                conditional.put("value", cf.dependsValue().isEmpty() ? null : cf.dependsValue());
                fieldDef.put("conditional", conditional);
            }
            if (cf.secret()) {
                fieldDef.put("secretKey", true);
            }

            fields.add(fieldDef);
        }

        configSchema.put("fields", fields);
        if (!groups.isEmpty()) {
            configSchema.put("groups", new ArrayList<>(groups.values()));
        }
        manifest.put("configSchema", configSchema);

        return manifest;
    }

    private static Object parseValue(String type, String value) {
        if (value == null || value.isEmpty()) return value;
        try {
            return switch (type) {
                case "INTEGER" -> Long.parseLong(value);
                case "NUMBER" -> Double.parseDouble(value);
                case "BOOLEAN" -> Boolean.parseBoolean(value);
                default -> value;
            };
        } catch (NumberFormatException e) {
            // 类型不匹配（如 dependsValue="true" 但字段类型为 INTEGER），返回原始字符串
            return value;
        }
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, String>> parseOptions(String json) {
        List<Map<String, String>> list = GSON.fromJson(json, List.class);
        return list;
    }

    private static Map<String, Object> createGroupDef(String name, String label) {
        Map<String, Object> group = new LinkedHashMap<>();
        group.put("name", name);
        group.put("label", label);
        group.put("collapsed", name.startsWith("advanced"));
        return group;
    }
}
