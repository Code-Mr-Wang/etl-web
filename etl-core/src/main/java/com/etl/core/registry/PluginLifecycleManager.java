package com.etl.core.registry;

import com.etl.core.meta.PluginManifest;
import com.etl.core.validator.ManifestValidator;
import com.etl.core.validator.PermissionValidator;
import com.etl.spi.lifecycle.PluginLifecycle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * 插件生命周期管理器。
 *
 * <p>管理每个插件从 INSTALLED → LOADED → RESOLVED → STARTED → STOPPED 的状态流转，
 * 并在各阶段执行对应的校验和回调。</p>
 */
public class PluginLifecycleManager {

    private static final Logger log = LoggerFactory.getLogger(PluginLifecycleManager.class);

    /** 插件生命周期状态 */
    public enum State {
        INSTALLED,
        LOADED,
        RESOLVED,
        STARTED,
        STOPPED
    }

    private final PluginRegistry registry;
    private final ManifestValidator manifestValidator;
    private final PermissionValidator permissionValidator;

    /** pluginId → 当前状态 */
    private final Map<String, State> states = new LinkedHashMap<>();

    /** pluginId → 插件实例（可选，用于生命周期回调） */
    private final Map<String, Object> instances = new LinkedHashMap<>();

    public PluginLifecycleManager(PluginRegistry registry) {
        this(registry, new ManifestValidator(), new PermissionValidator());
    }

    public PluginLifecycleManager(PluginRegistry registry,
                                  ManifestValidator manifestValidator,
                                  PermissionValidator permissionValidator) {
        this.registry = Objects.requireNonNull(registry, "PluginRegistry 不能为 null");
        this.manifestValidator = Objects.requireNonNull(manifestValidator, "ManifestValidator 不能为 null");
        this.permissionValidator = Objects.requireNonNull(permissionValidator, "PermissionValidator 不能为 null");
    }

    // ── 批量操作 ──

    /**
     * 加载所有已注册插件：INSTALLED → LOADED（校验 Manifest + 调用 onLoad）。
     */
    public void loadAll() {
        for (PluginManifest manifest : registry.getAllPlugins()) {
            try {
                load(manifest);
            } catch (Exception e) {
                log.error("加载插件失败: {}", manifest.getId(), e);
            }
        }
    }

    /**
     * 解析所有已加载插件：LOADED → RESOLVED（检查依赖 + 调用 onResolve）。
     */
    public void resolveAll() {
        for (PluginManifest manifest : registry.getAllPlugins()) {
            try {
                resolve(manifest);
            } catch (Exception e) {
                log.error("解析插件失败: {}", manifest.getId(), e);
            }
        }
    }

    /**
     * 启动所有已解析插件：RESOLVED → STARTED（校验权限 + 调用 onStart）。
     */
    public void startAll() {
        for (PluginManifest manifest : registry.getAllPlugins()) {
            try {
                start(manifest);
            } catch (Exception e) {
                log.error("启动插件失败: {}", manifest.getId(), e);
            }
        }
    }

    /**
     * 停止已启动的指定插件：STARTED → STOPPED（调用 onStop）。
     */
    public void stop(String pluginId) {
        State current = states.get(pluginId);
        if (current != State.STARTED) {
            log.warn("插件 {} 当前状态为 {}，无法停止", pluginId, current);
            return;
        }
        log.info("停止插件: {}", pluginId);
        invokeLifecycle(pluginId, PluginLifecycle::onStop);
        states.put(pluginId, State.STOPPED);
    }

    /**
     * 完整生命周期：扫描后的插件走 INSTALLED → STARTED 全流程。
     */
    public void fullStart() {
        loadAll();
        resolveAll();
        startAll();
    }

    // ── 单步操作 ──

    /**
     * LOAD 阶段：Manifest 格式校验 + 调用 onLoad。
     */
    private void load(PluginManifest manifest) {
        String id = manifest.getId();
        State current = states.getOrDefault(id, State.INSTALLED);
        if (current != State.INSTALLED) {
            log.debug("插件 {} 已处于 {} 状态，跳过 LOAD", id, current);
            return;
        }

        log.info("加载插件: {} v{}", id, manifest.getVersion());

        // 1. Manifest 格式校验
        ManifestValidator.ValidationResult result = manifestValidator.validate(manifest);
        if (!result.isValid()) {
            throw new IllegalStateException("插件 " + id + " Manifest 校验失败: " + result.getErrors());
        }

        // 2. 生命周期回调
        invokeLifecycle(id, PluginLifecycle::onLoad);

        states.put(id, State.LOADED);
        log.info("插件 {} 已加载", id);
    }

    /**
     * RESOLVE 阶段：依赖检查 + 调用 onResolve。
     */
    private void resolve(PluginManifest manifest) {
        String id = manifest.getId();
        State current = states.get(id);
        if (current == null || current == State.INSTALLED) {
            log.warn("插件 {} 尚未 LOAD，跳过 RESOLVE", id);
            return;
        }
        if (current != State.LOADED) {
            log.debug("插件 {} 已处于 {} 状态，跳过 RESOLVE", id, current);
            return;
        }

        log.info("解析插件: {}", id);

        // 1. 依赖检查
        List<String> dependencies = manifest.getDependencies();
        if (dependencies != null) {
            for (String depId : dependencies) {
                if (registry.getById(depId) == null) {
                    throw new IllegalStateException(
                            "插件 " + id + " 依赖的插件 " + depId + " 未在注册中心中找到");
                }
                // 依赖的插件至少需要是 LOADED 状态
                State depState = states.get(depId);
                if (depState == null || depState == State.INSTALLED) {
                    throw new IllegalStateException(
                            "插件 " + id + " 依赖的插件 " + depId + " 尚未加载 (当前状态: " + depState + ")");
                }
            }
        }

        // 2. 生命周期回调
        invokeLifecycle(id, PluginLifecycle::onResolve);

        states.put(id, State.RESOLVED);
        log.info("插件 {} 已解析", id);
    }

    /**
     * START 阶段：权限校验 + 调用 onStart。
     */
    private void start(PluginManifest manifest) {
        String id = manifest.getId();
        State current = states.get(id);
        if (current == null || current == State.INSTALLED || current == State.LOADED) {
            log.warn("插件 {} 尚未 RESOLVE，跳过 START", id);
            return;
        }
        if (current != State.RESOLVED) {
            log.debug("插件 {} 已处于 {} 状态，跳过 START", id, current);
            return;
        }

        log.info("启动插件: {}", id);

        // 1. 权限校验
        boolean permOk = permissionValidator.validate(manifest.getPermissions(), id);
        if (!permOk) {
            throw new SecurityException("插件 " + id + " 权限校验失败");
        }

        // 2. 生命周期回调
        invokeLifecycle(id, PluginLifecycle::onStart);

        states.put(id, State.STARTED);
        log.info("插件 {} 已启动", id);
    }

    // ── 辅助方法 ──

    /**
     * 调用插件实例的生命周期回调（如果实例实现了 PluginLifecycle）。
     */
    private void invokeLifecycle(String pluginId, LifecycleCallback callback) {
        Object instance = instances.get(pluginId);
        if (instance instanceof PluginLifecycle lifecycle) {
            try {
                callback.invoke(lifecycle);
            } catch (Exception e) {
                log.error("插件 {} 生命周期回调异常", pluginId, e);
            }
        }
    }

    // ── 实例管理 ──

    /**
     * 注册插件实例（用于生命周期回调）。
     */
    public void registerInstance(String pluginId, Object instance) {
        instances.put(pluginId, instance);
        log.debug("已注册插件实例: {}", pluginId);
    }

    /**
     * 获取插件当前状态。
     */
    public State getState(String pluginId) {
        return states.getOrDefault(pluginId, State.INSTALLED);
    }

    /**
     * 获取所有插件状态（只读）。
     */
    public Map<String, State> getAllStates() {
        return Collections.unmodifiableMap(states);
    }

    // ── 函数式接口 ──

    @FunctionalInterface
    private interface LifecycleCallback {
        void invoke(PluginLifecycle lifecycle) throws Exception;
    }
}
