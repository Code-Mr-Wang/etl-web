package com.etl.core.registry;

import com.etl.core.meta.PluginManifest;
import com.etl.spi.enums.Role;
import com.google.gson.Gson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;

/**
 * 插件注册中心 — 从 plugins/ 目录和 classpath 扫描并管理所有插件。
 * 单例模式，提供统一的插件查询 API。
 */
public class PluginRegistry {
    private static final Logger logger = LoggerFactory.getLogger(PluginRegistry.class);

    private static volatile PluginRegistry INSTANCE;

    private final Map<String, PluginManifest> plugins = new ConcurrentHashMap<>();
    private final Gson gson = new Gson();

    private PluginRegistry() {}

    /** 获取单例（首次调用时自动加载） */
    public static PluginRegistry getInstance() {
        if (INSTANCE == null) {
            synchronized (PluginRegistry.class) {
                if (INSTANCE == null) {
                    INSTANCE = new PluginRegistry();
                    INSTANCE.loadAll();
                }
            }
        }
        return INSTANCE;
    }

    /** 从 JAR 文件和 classpath 加载所有插件 */
    public synchronized void loadAll() {
        plugins.clear();
        // 1) 扫描 plugins/ 目录下的 JAR
        File pluginsDir = new File("plugins");
        if (pluginsDir.exists() && pluginsDir.isDirectory()) {
            loadFromJars(pluginsDir);
        }
        // 2) classpath 回退
        if (plugins.isEmpty()) {
            loadFromClasspath();
        }
        logger.info("插件注册中心初始化完成，共加载 {} 个插件", plugins.size());
    }

    private void loadFromJars(File pluginsDir) {
        File[] jarFiles = pluginsDir.listFiles((dir, name) -> name.endsWith(".jar"));
        if (jarFiles == null) return;
        for (File jarFile : jarFiles) {
            try (JarFile jar = new JarFile(jarFile)) {
                ZipEntry entry = jar.getEntry("META-INF/plugin-manifest.json");
                if (entry == null) continue;
                try (InputStreamReader reader = new InputStreamReader(jar.getInputStream(entry), StandardCharsets.UTF_8)) {
                    PluginManifest manifest = gson.fromJson(reader, PluginManifest.class);
                    if (manifest != null && manifest.getId() != null) {
                        plugins.put(manifest.getId(), manifest);
                        logger.info("已加载插件: {} v{}", manifest.getId(), manifest.getVersion());
                    }
                }
            } catch (Exception e) {
                logger.error("加载插件失败: {} - {}", jarFile.getName(), e.getMessage());
            }
        }
    }

    private void loadFromClasspath() {
        boolean found = false;
        try {
            // 策略1：扫描 file: 协议的 classpath 目录（IDE/Maven 直接运行）
            java.util.Enumeration<URL> dirResources =
                    getClass().getClassLoader().getResources("META-INF/");
            while (dirResources.hasMoreElements()) {
                URL dirUrl = dirResources.nextElement();
                if (!"file".equals(dirUrl.getProtocol())) continue;
                java.io.File metaInfDir = new java.io.File(dirUrl.toURI());
                java.io.File[] manifestFiles = metaInfDir.listFiles(
                        (dir, name) -> name.startsWith("plugin-manifest-") && name.endsWith(".json"));
                if (manifestFiles == null) continue;
                for (java.io.File mf : manifestFiles) {
                    try (InputStream is = new java.io.FileInputStream(mf)) {
                        PluginManifest manifest = gson.fromJson(
                                new InputStreamReader(is, StandardCharsets.UTF_8), PluginManifest.class);
                        if (manifest != null && manifest.getId() != null) {
                            plugins.put(manifest.getId(), manifest);
                            found = true;
                        }
                    }
                }
            }

            // ★ 策略1.5：通过 ClassLoader.getResources 直接查找 manifest JSON 文件
            //    Spring Boot fat JAR 的 LaunchedURLClassLoader 能解析嵌套 JAR 中的资源
            if (!found) {
                found = loadFromClasspathResources();
            }
        } catch (Exception e) {
            logger.debug("file: 协议扫描异常: {}", e.getMessage());
        }

        // 策略2：扫描自身 JAR（fat JAR 运行时）
        if (!found) {
            found = loadFromOwnJar();
        }

        if (!found) {
            logger.debug("classpath 回退加载未找到 META-INF/plugin-manifest-*.json");
        }
    }

    /** 通过 ClassLoader.getResources 查找所有 plugin-manifest-*.json */
    private boolean loadFromClasspathResources() {
        boolean found = false;
        try {
            java.util.Enumeration<URL> resources =
                    getClass().getClassLoader().getResources("META-INF/plugin-manifest-jdbc-source.json");
            if (!resources.hasMoreElements()) {
                // 无精确命中时，换通配扫描所有 META-INF 中的文件
                resources = getClass().getClassLoader().getResources("META-INF/");
            }
            while (resources.hasMoreElements()) {
                URL url = resources.nextElement();
                // Spring Boot 嵌套 JAR URL 格式: jar:file:...!/BOOT-INF/lib/etl-core.jar!/META-INF/
                if ("jar".equals(url.getProtocol()) || url.toString().contains(".jar!")) {
                    found |= loadFromJarUrl(url);
                }
            }
        } catch (Exception e) {
            logger.debug("classpath 资源扫描异常: {}", e.getMessage());
        }
        return found;
    }

    /** 从 jar: URL 中扫描 manifest JSON */
    private boolean loadFromJarUrl(URL url) {
        boolean found = false;
        String urlStr = url.toExternalForm();
        // 提取 JAR 文件路径（在第一个 ! 前）
        int jarEnd = urlStr.indexOf("!");
        if (jarEnd < 0) return false;
        String jarPath = urlStr.substring(0, jarEnd);
        // 去掉 "jar:" 前缀
        if (jarPath.startsWith("jar:")) jarPath = jarPath.substring(4);
        try {
            java.io.File jarFile;
            try {
                jarFile = new java.io.File(new java.net.URI(jarPath));
            } catch (Exception e) {
                // file:// 或直接路径
                if (jarPath.startsWith("file:")) jarPath = jarPath.substring(5);
                jarFile = new java.io.File(jarPath);
            }
            if (jarFile.isFile() && jarFile.getName().endsWith(".jar")) {
                found |= scanJarForManifests(jarFile);
            }
        } catch (Exception e) {
            logger.debug("解析 JAR URL 失败: {} - {}", urlStr, e.getMessage());
        }
        return found;
    }

    /** 扫描指定 JAR 文件中的 plugin-manifest-*.json */
    private boolean scanJarForManifests(java.io.File jarFile) {
        boolean found = false;
        try (JarFile jar = new JarFile(jarFile)) {
            java.util.Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String name = entry.getName();
                if (name.startsWith("META-INF/plugin-manifest-") && name.endsWith(".json")) {
                    try (InputStreamReader reader = new InputStreamReader(
                            jar.getInputStream(entry), StandardCharsets.UTF_8)) {
                        PluginManifest manifest = gson.fromJson(reader, PluginManifest.class);
                        if (manifest != null && manifest.getId() != null) {
                            plugins.put(manifest.getId(), manifest);
                            found = true;
                        }
                    }
                }
            }
        } catch (Exception e) {
            logger.debug("扫描 JAR 失败: {} - {}", jarFile.getName(), e.getMessage());
        }
        if (found) logger.info("从 JAR {} 加载了 {} 个内置插件", jarFile.getName(),
                plugins.size());
        return found;
    }

    /** 从包含当前类的 JAR 中扫描 plugin-manifest-*.json */
    private boolean loadFromOwnJar() {
        try {
            URL codeLocation = getClass().getProtectionDomain().getCodeSource().getLocation();
            if (codeLocation == null) return false;
            java.io.File jarFile = new java.io.File(codeLocation.toURI());
            if (!jarFile.isFile() || !jarFile.getName().endsWith(".jar")) return false;

            boolean found = false;
            try (JarFile jar = new JarFile(jarFile)) {
                java.util.Enumeration<JarEntry> entries = jar.entries();
                while (entries.hasMoreElements()) {
                    JarEntry entry = entries.nextElement();
                    String name = entry.getName();
                    if (name.startsWith("META-INF/plugin-manifest-") && name.endsWith(".json")) {
                        try (InputStreamReader reader = new InputStreamReader(
                                jar.getInputStream(entry), StandardCharsets.UTF_8)) {
                            PluginManifest manifest = gson.fromJson(reader, PluginManifest.class);
                            if (manifest != null && manifest.getId() != null) {
                                plugins.put(manifest.getId(), manifest);
                                found = true;
                            }
                        }
                    }
                }
            }
            if (found) {
                logger.info("从 JAR 加载了 {} 个内置插件", plugins.size());
            }
            return found;
        } catch (Exception e) {
            logger.debug("自身 JAR 扫描失败: {}", e.getMessage());
            return false;
        }
    }

    // ── 查询方法（主 API） ──

    public List<PluginManifest> getAllManifests() {
        return List.copyOf(plugins.values());
    }

    public List<PluginManifest> getManifestsByRole(Role role) {
        return plugins.values().stream()
                .filter(m -> hasRole(m, role.name()))
                .collect(Collectors.toList());
    }

    /** 检查插件是否支持指定角色（单角色 role 字段 + 多角色 roles 列表） */
    private boolean hasRole(PluginManifest m, String roleName) {
        // 1) 检查单角色字段
        if (roleName.equalsIgnoreCase(m.getRole())) return true;
        // 2) 检查多角色列表（如 dm-plugin 的 "roles": ["SOURCE","SINK"]）
        if (m.getRoles() != null) {
            for (String r : m.getRoles()) {
                if (roleName.equalsIgnoreCase(r)) return true;
            }
        }
        return false;
    }

    public Optional<PluginManifest> getManifest(String id) {
        return Optional.ofNullable(plugins.get(id));
    }

    // ── 便捷别名 ──

    public List<PluginManifest> getAllPlugins() { return getAllManifests(); }
    public List<PluginManifest> getByRole(Role role) { return getManifestsByRole(role); }
    public PluginManifest getById(String id) { return plugins.get(id); }
    public int size() { return plugins.size(); }
    public Role getRoleOf(String pluginId) {
        PluginManifest m = plugins.get(pluginId);
        return m != null ? m.getRoleEnum() : null;
    }

    /** 程序化注册 */
    public void register(PluginManifest manifest) {
        if (manifest.getId() != null) {
            plugins.put(manifest.getId(), manifest);
        }
    }

    /** 重新扫描 */
    public synchronized void rescan() {
        loadAll();
    }
}
