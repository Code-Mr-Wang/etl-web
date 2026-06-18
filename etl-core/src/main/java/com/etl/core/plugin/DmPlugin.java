package com.etl.core.plugin;

import com.etl.spi.annotations.Plugin;
import com.etl.spi.annotations.ConfigField;
import com.etl.spi.lifecycle.PluginLifecycle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 达梦（DM）数据库插件 — 同时作为输入源（SOURCE）和输出目标（SINK）。
 *
 * <h3>双角色设计</h3>
 * 本插件实现了 {@link InputSource} 和 {@link OutputSink} 两个接口，
 * 通过 {@code mode} 配置字段切换运行模式：
 * <ul>
 *   <li><b>source</b>：从达梦数据库读取数据（作为 ETL 管道的数据源）</li>
 *   <li><b>sink</b>：将处理结果写入达梦数据库（作为 ETL 管道的输出目标）</li>
 * </ul>
 *
 * <h3>框架兼容性说明</h3>
 * 已使用 {@code @Plugin.roles = {"SOURCE", "SINK"}} 声明双角色（v2.1.0+）。
 * 注解处理器会同时输出 {@code role}（取值第一个角色 "SOURCE"）以兼容旧版消费者。
 *
 * <h3>使用方式</h3>
 * <pre>
 *   // 作为输入源：从达梦读取数据
 *   plugin.init(Map.of("mode", "source", "host", "192.168.1.79", "querySql", "SELECT * FROM T1"));
 *   List&lt;Map&lt;String,Object&gt;&gt; rows = plugin.fetchBatch(1000);
 *
 *   // 作为输出目标：写入达梦
 *   plugin.init(Map.of("mode", "sink", "host", "192.168.1.79", "targetTable", "T_RESULT"));
 *   plugin.writeBatch(rows);
 *   plugin.finish();
 * </pre>
 *
 * @author ETL Platform
 * @since 2.0.0
 */
@Plugin(
    id = "dm-plugin",
    displayName = "达梦数据库",
    description = "达梦（DM）数据库读写插件，支持作为 ETL 输入源读取数据和作为输出目标写入数据。连接驱动：dm.jdbc.driver.DmDriver",
    version = "2.0.0",
    roles = {"SOURCE", "SINK"},
    iconKey = "dm_db",
    category = "数据库",
    color = "#E65100",
    minInputs = 0,
    maxInputs = 1,
    minOutputs = 0,
    maxOutputs = 1,
    permissions = {"JDBC"}
)
public class DmPlugin implements InputSource, OutputSink, PluginLifecycle {

    private static final Logger log = LoggerFactory.getLogger(DmPlugin.class);

    // ═══════════════════════════════════════════════════════════
    // 配置字段 — 基本连接配置 (group: basic)
    // ═══════════════════════════════════════════════════════════

    @ConfigField(
        label = "运行模式",
        type = "ENUM",
        required = true,
        defaultValue = "source",
        options = "[{\"label\":\"数据源（读取）\",\"value\":\"source\"},{\"label\":\"输出目标（写入）\",\"value\":\"sink\"}]",
        group = "basic",
        placeholder = "选择作为数据源还是输出目标"
    )
    private String mode = "source";

    @ConfigField(
        label = "主机地址",
        type = "STRING",
        required = true,
        defaultValue = "127.0.0.1",
        placeholder = "达梦数据库服务器 IP 或主机名",
        group = "basic"
    )
    private String host = "127.0.0.1";

    @ConfigField(
        label = "端口号",
        type = "INTEGER",
        required = true,
        defaultValue = "5236",
        group = "basic"
    )
    private int port = 5236;

    @ConfigField(
        label = "数据库名",
        type = "STRING",
        placeholder = "达梦数据库实例名（可选，如未指定则使用默认库）",
        group = "basic"
    )
    private String database;

    @ConfigField(
        label = "用户名",
        type = "STRING",
        required = true,
        placeholder = "数据库登录用户名",
        group = "basic"
    )
    private String username;

    @ConfigField(
        label = "密码",
        type = "PASSWORD",
        required = true,
        placeholder = "数据库登录密码",
        secret = true,
        group = "basic"
    )
    private String password;

    @ConfigField(
        label = "JDBC驱动类",
        type = "STRING",
        required = true,
        defaultValue = "dm.jdbc.driver.DmDriver",
        placeholder = "达梦 JDBC 驱动全限定类名",
        group = "basic"
    )
    private String driverClass = "dm.jdbc.driver.DmDriver";

    @ConfigField(
        label = "驱动JAR路径",
        type = "STRING",
        placeholder = "达梦 JDBC 驱动 JAR 文件路径（如已加入 classpath 可留空）",
        group = "basic"
    )
    private String jarPath;

    // ═══════════════════════════════════════════════════════════
    // 配置字段 — 输入源模式 (group: source_query)
    // ═══════════════════════════════════════════════════════════

    @ConfigField(
        label = "查询SQL",
        type = "TEXT_AREA",
        required = true,
        placeholder = "SELECT * FROM SCHEMA.TABLE_NAME WHERE condition",
        dependsOn = "mode",
        dependsOperator = "eq",
        dependsValue = "source",
        group = "source_query"
    )
    private String querySql;

    @ConfigField(
        label = "查询超时(秒)",
        type = "INTEGER",
        defaultValue = "300",
        dependsOn = "mode",
        dependsOperator = "eq",
        dependsValue = "source",
        group = "source_query"
    )
    private int queryTimeout = 300;

    // ═══════════════════════════════════════════════════════════
    // 配置字段 — 输出目标模式 (group: sink_target)
    // ═══════════════════════════════════════════════════════════

    @ConfigField(
        label = "目标表名",
        type = "STRING",
        required = true,
        placeholder = "SCHEMA.TARGET_TABLE",
        dependsOn = "mode",
        dependsOperator = "eq",
        dependsValue = "sink",
        group = "sink_target"
    )
    private String targetTable;

    @ConfigField(
        label = "写入模式",
        type = "ENUM",
        defaultValue = "insert",
        options = "[{\"label\":\"INSERT（追加）\",\"value\":\"insert\"},{\"label\":\"MERGE（合并）\",\"value\":\"merge\"},{\"label\":\"TRUNCATE+INSERT（覆盖）\",\"value\":\"truncate_insert\"}]",
        dependsOn = "mode",
        dependsOperator = "eq",
        dependsValue = "sink",
        group = "sink_target"
    )
    private String writeMode = "insert";

    @ConfigField(
        label = "MERGE 匹配键",
        type = "STRING",
        placeholder = "逗号分隔的主键列名，如: ID,CODE（仅 MERGE 模式需要）",
        dependsOn = "writeMode",
        dependsOperator = "eq",
        dependsValue = "merge",
        group = "sink_target"
    )
    private String mergeKeys;

    @ConfigField(
        label = "写入前清空表",
        type = "BOOLEAN",
        defaultValue = "false",
        dependsOn = "mode",
        dependsOperator = "eq",
        dependsValue = "sink",
        group = "sink_target"
    )
    private boolean truncateBeforeWrite = false;

    // ═══════════════════════════════════════════════════════════
    // 配置字段 — 高级配置 (group: advanced)
    // ═══════════════════════════════════════════════════════════

    @ConfigField(
        label = "批次大小",
        type = "INTEGER",
        defaultValue = "1000",
        group = "advanced"
    )
    private int batchSize = 1000;

    @ConfigField(
        label = "连接超时(秒)",
        type = "INTEGER",
        defaultValue = "30",
        group = "advanced"
    )
    private int connectionTimeout = 30;

    @ConfigField(
        label = "JDBC Fetch Size",
        type = "INTEGER",
        defaultValue = "500",
        placeholder = "JDBC Statement fetchSize，影响读取性能",
        group = "advanced"
    )
    private int fetchSize = 500;

    @ConfigField(
        label = "最大重试次数",
        type = "INTEGER",
        defaultValue = "3",
        group = "advanced"
    )
    private int maxRetries = 3;

    @ConfigField(
        label = "启用连接池",
        type = "BOOLEAN",
        defaultValue = "true",
        group = "advanced"
    )
    private boolean usePool = true;

    @ConfigField(
        label = "连接池最大连接数",
        type = "INTEGER",
        defaultValue = "10",
        dependsOn = "usePool",
        dependsOperator = "eq",
        dependsValue = "true",
        group = "advanced"
    )
    private int poolMaxSize = 10;

    @ConfigField(
        label = "连接池最小空闲连接",
        type = "INTEGER",
        defaultValue = "2",
        dependsOn = "usePool",
        dependsOperator = "eq",
        dependsValue = "true",
        group = "advanced"
    )
    private int poolMinIdle = 2;

    // ═══════════════════════════════════════════════════════════
    // 运行时状态
    // ═══════════════════════════════════════════════════════════

    private Connection connection;
    private Map<String, Object> config;
    private final AtomicBoolean initialized = new AtomicBoolean(false);
    private final AtomicBoolean closed = new AtomicBoolean(false);

    // 输出模式下的 PreparedStatement 缓存
    private PreparedStatement insertStmt;
    private List<String> columnNames;
    private int batchRowCount;

    @Override
    public void init(Map<String, Object> config) throws Exception {
        if (!initialized.compareAndSet(false, true)) {
            log.warn("[DM Plugin] 插件已初始化，忽略重复 init 调用");
            return;
        }
        this.config = new HashMap<>(config);

        // 将配置 Map 中的值覆盖到字段（由框架调用方负责注入）
        applyConfig(config);

        String jdbcUrl = buildJdbcUrl();
        log.info("[DM Plugin] 正在连接达梦数据库: {}", maskPassword(jdbcUrl));

        connection = createConnection(jdbcUrl, username, password);

        if ("sink".equals(mode)) {
            validateSinkConfig();
            log.info("[DM Plugin] 达梦输出目标就绪，目标表: {}", targetTable);
        } else {
            validateSourceConfig();
            log.info("[DM Plugin] 达梦数据源就绪，查询: {}", querySql);
        }
    }

    // ═══════════════════════════════════════════════════════════
    // InputSource 实现 — 数据读取
    // ═══════════════════════════════════════════════════════════

    @Override
    public List<Map<String, Object>> fetchBatch(int batchSize) throws Exception {
        checkNotClosed();
        if (!"source".equals(mode)) {
            throw new IllegalStateException("当前模式为 " + mode + "，不支持 fetchBatch 操作。请将 mode 设置为 source。");
        }

        List<Map<String, Object>> results = new ArrayList<>();
        int effectiveBatch = (batchSize > 0) ? batchSize : this.batchSize;

        try (PreparedStatement stmt = connection.prepareStatement(querySql)) {
            stmt.setQueryTimeout(queryTimeout);
            stmt.setFetchSize(fetchSize);
            stmt.setMaxRows(effectiveBatch);  // 限制单次批次行数

            try (ResultSet rs = stmt.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                int colCount = meta.getColumnCount();
                List<String> columns = new ArrayList<>(colCount);
                for (int i = 1; i <= colCount; i++) {
                    columns.add(meta.getColumnLabel(i));
                }

                int rowCount = 0;
                while (rs.next() && rowCount < effectiveBatch) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 0; i < colCount; i++) {
                        row.put(columns.get(i), rs.getObject(i + 1));
                    }
                    results.add(row);
                    rowCount++;
                }
            }
        }

        log.debug("[DM Plugin] fetchBatch 返回 {} 行", results.size());
        return results;
    }

    // ═══════════════════════════════════════════════════════════
    // OutputSink 实现 — 数据写入
    // ═══════════════════════════════════════════════════════════

    @Override
    public void writeBatch(List<Map<String, Object>> batch) throws Exception {
        checkNotClosed();
        if (!"sink".equals(mode)) {
            throw new IllegalStateException("当前模式为 " + mode + "，不支持 writeBatch 操作。请将 mode 设置为 sink。");
        }

        if (batch == null || batch.isEmpty()) {
            return;
        }

        // 懒初始化：首次写入时推断列并准备 PreparedStatement
        if (insertStmt == null) {
            prepareInsertStatement(batch.get(0).keySet());
            if ("truncate_insert".equals(writeMode) && truncateBeforeWrite) {
                executeTruncate();
            }
        }

        for (Map<String, Object> row : batch) {
            for (int i = 0; i < columnNames.size(); i++) {
                insertStmt.setObject(i + 1, row.get(columnNames.get(i)));
            }
            insertStmt.addBatch();
            batchRowCount++;

            if (batchRowCount >= this.batchSize) {
                flushBatch();
            }
        }
    }

    @Override
    public void finish() throws Exception {
        if (!"sink".equals(mode)) {
            return;
        }
        if (insertStmt != null && batchRowCount > 0) {
            flushBatch();
        }
        log.info("[DM Plugin] 达梦输出完成，目标表: {}", targetTable);
    }

    @Override
    public void close() throws Exception {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        log.info("[DM Plugin] 正在关闭达梦数据库连接...");

        try {
            if (insertStmt != null) {
                insertStmt.close();
                insertStmt = null;
            }
        } catch (SQLException e) {
            log.warn("[DM Plugin] 关闭 PreparedStatement 时出错: {}", e.getMessage());
        }

        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                connection = null;
            }
        } catch (SQLException e) {
            log.warn("[DM Plugin] 关闭连接时出错: {}", e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════
    // PluginLifecycle 实现
    // ═══════════════════════════════════════════════════════════

    @Override
    public void onStart() {
        log.info("[DM Plugin] 达梦插件已启动，驱动: {}, 默认端口: {}", driverClass, port);
    }

    @Override
    public void onStop() {
        try {
            close();
        } catch (Exception e) {
            log.warn("[DM Plugin] onStop 关闭连接异常: {}", e.getMessage());
        }
        log.info("[DM Plugin] 达梦插件已停止");
    }

    // ═══════════════════════════════════════════════════════════
    // 内部辅助方法
    // ═══════════════════════════════════════════════════════════

    /**
     * 构建达梦 JDBC URL。
     * 格式：jdbc:dm://host:port[/database]
     */
    private String buildJdbcUrl() {
        StringBuilder url = new StringBuilder("jdbc:dm://");
        url.append(host).append(":").append(port);
        if (database != null && !database.isEmpty()) {
            url.append("/").append(database);
        }
        return url.toString();
    }

    /**
     * 创建数据库连接。
     */
    private Connection createConnection(String jdbcUrl, String user, String pass) throws Exception {
        // 尝试加载达梦驱动
        try {
            Class.forName(driverClass);
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(
                "未找到达梦 JDBC 驱动: " + driverClass
                + "。请确保 Dm7JdbcDriver18.jar 在 classpath 或指定 jarPath。", e);
        }

        Properties props = new Properties();
        props.setProperty("user", user);
        props.setProperty("password", pass);
        props.setProperty("loginTimeout", String.valueOf(connectionTimeout));
        // 达梦特有属性
        props.setProperty("socketTimeout", String.valueOf(connectionTimeout * 1000L));

        Connection conn = DriverManager.getConnection(jdbcUrl, props);
        conn.setAutoCommit(true);
        return conn;
    }

    /**
     * 准备 INSERT PreparedStatement。
     * 从首行数据推断列名。
     */
    private void prepareInsertStatement(Set<String> firstRowKeys) throws Exception {
        this.columnNames = new ArrayList<>(firstRowKeys);

        StringBuilder sql = new StringBuilder("INSERT INTO ");
        sql.append(targetTable).append(" (");

        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < columnNames.size(); i++) {
            if (i > 0) {
                sql.append(", ");
                placeholders.append(", ");
            }
            sql.append(columnNames.get(i));
            placeholders.append("?");
        }
        sql.append(") VALUES (").append(placeholders).append(")");

        log.info("[DM Plugin] 准备 INSERT 语句: {} -> {} 列", targetTable, columnNames.size());
        log.debug("[DM Plugin] SQL: {}", sql);

        connection.setAutoCommit(false);
        this.insertStmt = connection.prepareStatement(sql.toString());
        this.batchRowCount = 0;
    }

    /**
     * 刷新批量写入。
     */
    private void flushBatch() throws SQLException {
        int[] results = insertStmt.executeBatch();
        connection.commit();
        insertStmt.clearBatch();
        log.debug("[DM Plugin] 批量写入 {} 行到 {}", results.length, targetTable);
        batchRowCount = 0;
    }

    /**
     * 执行 TRUNCATE。
     */
    private void executeTruncate() throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("TRUNCATE TABLE " + targetTable);
            log.info("[DM Plugin] 已清空目标表: {}", targetTable);
        }
    }

    /**
     * 将配置 Map 中的值应用到对应字段（反射注入）。
     */
    private void applyConfig(Map<String, Object> cfg) {
        if (cfg == null) return;
        if (cfg.containsKey("mode")) this.mode = String.valueOf(cfg.get("mode"));
        if (cfg.containsKey("host")) this.host = String.valueOf(cfg.get("host"));
        if (cfg.containsKey("port")) this.port = toInt(cfg.get("port"), 5236);
        if (cfg.containsKey("database")) this.database = String.valueOf(cfg.get("database"));
        if (cfg.containsKey("username")) this.username = String.valueOf(cfg.get("username"));
        if (cfg.containsKey("password")) this.password = String.valueOf(cfg.get("password"));
        if (cfg.containsKey("driverClass")) this.driverClass = String.valueOf(cfg.get("driverClass"));
        if (cfg.containsKey("jarPath")) this.jarPath = String.valueOf(cfg.get("jarPath"));
        if (cfg.containsKey("querySql")) this.querySql = String.valueOf(cfg.get("querySql"));
        if (cfg.containsKey("queryTimeout")) this.queryTimeout = toInt(cfg.get("queryTimeout"), 300);
        if (cfg.containsKey("targetTable")) this.targetTable = String.valueOf(cfg.get("targetTable"));
        if (cfg.containsKey("writeMode")) this.writeMode = String.valueOf(cfg.get("writeMode"));
        if (cfg.containsKey("mergeKeys")) this.mergeKeys = String.valueOf(cfg.get("mergeKeys"));
        if (cfg.containsKey("truncateBeforeWrite")) this.truncateBeforeWrite = toBool(cfg.get("truncateBeforeWrite"));
        if (cfg.containsKey("batchSize")) this.batchSize = toInt(cfg.get("batchSize"), 1000);
        if (cfg.containsKey("connectionTimeout")) this.connectionTimeout = toInt(cfg.get("connectionTimeout"), 30);
        if (cfg.containsKey("fetchSize")) this.fetchSize = toInt(cfg.get("fetchSize"), 500);
        if (cfg.containsKey("maxRetries")) this.maxRetries = toInt(cfg.get("maxRetries"), 3);
        if (cfg.containsKey("usePool")) this.usePool = toBool(cfg.get("usePool"));
        if (cfg.containsKey("poolMaxSize")) this.poolMaxSize = toInt(cfg.get("poolMaxSize"), 10);
        if (cfg.containsKey("poolMinIdle")) this.poolMinIdle = toInt(cfg.get("poolMinIdle"), 2);
    }

    private void validateSourceConfig() {
        if (querySql == null || querySql.isBlank()) {
            throw new IllegalArgumentException("source 模式下 querySql 为必填项");
        }
    }

    private void validateSinkConfig() {
        if (targetTable == null || targetTable.isBlank()) {
            throw new IllegalArgumentException("sink 模式下 targetTable 为必填项");
        }
        if ("merge".equals(writeMode) && (mergeKeys == null || mergeKeys.isBlank())) {
            throw new IllegalArgumentException("merge 模式下 mergeKeys（匹配键）为必填项");
        }
    }

    private void checkNotClosed() {
        if (closed.get()) {
            throw new IllegalStateException("达梦插件已关闭，无法执行操作");
        }
    }

    private static int toInt(Object v, int def) {
        if (v instanceof Number n) return n.intValue();
        if (v instanceof String s) {
            try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
        }
        return def;
    }

    private static boolean toBool(Object v) {
        if (v instanceof Boolean b) return b;
        if (v instanceof String s) return Boolean.parseBoolean(s);
        return false;
    }

    private static String maskPassword(String url) {
        return url.replaceAll("//([^:]+):([^@]+)@", "//$1:****@");
    }
}
