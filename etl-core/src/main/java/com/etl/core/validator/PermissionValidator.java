package com.etl.core.validator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 权限校验器 — 校验插件声明的 permissions 是否在系统允许的白名单内。
 */
public class PermissionValidator {
    private static final Logger logger = LoggerFactory.getLogger(PermissionValidator.class);

    private final Set<String> allowedPermissions;

    public PermissionValidator() {
        this.allowedPermissions = new HashSet<>();
        // 默认白名单
        allowedPermissions.add("FILE_READ");
        allowedPermissions.add("FILE_WRITE");
        allowedPermissions.add("NETWORK");
        allowedPermissions.add("JDBC");
        allowedPermissions.add("EXEC");
    }

    public PermissionValidator(Set<String> allowedPermissions) {
        this.allowedPermissions = allowedPermissions;
    }

    public boolean validate(List<String> permissions, String pluginId) {
        if (permissions == null || permissions.isEmpty()) return true;

        for (String perm : permissions) {
            if ("EXEC".equals(perm) && !allowedPermissions.contains("EXEC")) {
                logger.warn("插件 {} 声明了 EXEC 权限但系统不允许，拒绝加载", pluginId);
                return false;
            }
            if (!allowedPermissions.contains(perm)) {
                logger.warn("插件 {} 声明了未授权的权限: {}", pluginId, perm);
                return false;
            }
        }
        return true;
    }
}
