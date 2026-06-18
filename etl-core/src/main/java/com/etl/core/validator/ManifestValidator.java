package com.etl.core.validator;

import com.etl.core.meta.PluginManifest;
import com.etl.core.meta.PortDef;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Manifest 格式校验器 — 启动时校验 plugin-manifest.json 的合法性。
 */
public class ManifestValidator {
    private static final Logger logger = LoggerFactory.getLogger(ManifestValidator.class);
    private static final Pattern ID_PATTERN = Pattern.compile("^[a-z][a-z0-9-]+$");
    private static final Pattern SEMVER_PATTERN = Pattern.compile("^(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)$");

    public static class ValidationResult {
        private final boolean valid;
        private final List<String> errors;

        public ValidationResult(boolean valid, List<String> errors) {
            this.valid = valid;
            this.errors = errors;
        }

        public static ValidationResult ok() { return new ValidationResult(true, List.of()); }
        public static ValidationResult fail(List<String> errors) { return new ValidationResult(false, errors); }

        public boolean isValid() { return valid; }
        public List<String> getErrors() { return errors; }
    }

    public ValidationResult validate(PluginManifest manifest) {
        List<String> errors = new ArrayList<>();
        String id = manifest.getId();

        if (manifest.getId() == null || !ID_PATTERN.matcher(manifest.getId()).matches()) {
            errors.add("插件 ID 格式非法: " + manifest.getId() + " (需匹配 ^[a-z][a-z0-9-]+$)");
        }
        if (manifest.getVersion() == null || !SEMVER_PATTERN.matcher(manifest.getVersion()).matches()) {
            errors.add("插件版本格式非法: " + manifest.getVersion() + " (需遵循 semver)");
        }
        if (manifest.getRole() == null) {
            errors.add("插件 " + id + " 缺少 role 声明");
        } else {
            String role = manifest.getRole().toUpperCase();
            if (!List.of("SOURCE", "PROCESSOR", "SINK").contains(role)) {
                errors.add("插件 " + id + " 的 role 值非法: " + manifest.getRole());
            }

            PortDef ports = manifest.getPorts();
            // 多角色插件（如同时为 SOURCE 和 SINK）放宽端口约束
            boolean isMultiRole = manifest.getRoles() != null && manifest.getRoles().size() > 1;

            if (ports != null) {
                if ("SOURCE".equals(role) && !isMultiRole && ports.getMaxInputs() != 0) {
                    errors.add("SOURCE 插件 " + id + " 的 maxInputs 必须为 0");
                }
                if ("SINK".equals(role) && !isMultiRole && ports.getMaxOutputs() != 0) {
                    errors.add("SINK 插件 " + id + " 的 maxOutputs 必须为 0");
                }
                if ("PROCESSOR".equals(role) && ports.getMinInputs() < 1) {
                    errors.add("PROCESSOR 插件 " + id + " 的 minInputs 必须 >= 1");
                }
            }
        }

        if (errors.isEmpty()) {
            logger.info("插件 {} 校验通过", id);
            return ValidationResult.ok();
        } else {
            logger.warn("插件 {} 校验失败: {}", id, errors);
            return ValidationResult.fail(errors);
        }
    }
}
