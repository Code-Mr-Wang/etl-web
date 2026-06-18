package com.etl.spi.annotations;

import java.lang.annotation.*;

/**
 * 插件类型注解 — 新架构标志性注解。
 * 替换旧版 {@code @PluginType}，支持完整的元数据声明。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Plugin {

    /** 插件唯一标识，如 "jdbc-source", "groovy-processor" */
    String id();

    /** UI 显示名称 */
    String displayName() default "";

    /** 插件描述 */
    String description() default "";

    /** 版本号，遵循 semver */
    String version() default "1.0.0";

    /** 插件角色：SOURCE / PROCESSOR / SINK（单角色，向后兼容） */
    String role() default "";

    /**
     * ★ 新增：多角色声明，支持同时声明多个角色。
     * 例如达梦数据源同时是 SOURCE 和 SINK：{@code roles = {"SOURCE", "SINK"}}。
     * 当 roles 非空时优先使用 roles；否则 fallback 到 role（保持向后兼容）。
     * @since 2.1.0
     */
    String[] roles() default {};

    /** UI 图标标识 */
    String iconKey() default "";

    /** 分类标签 */
    String category() default "";

    /** 节点颜色，十六进制 */
    String color() default "#2196F3";

    /** 最小输入端口数（SOURCE 为 0） */
    int minInputs() default 0;

    /** 最大输入端口数（-1 表示无上限） */
    int maxInputs() default 1;

    /** 最小输出端口数 */
    int minOutputs() default 0;

    /** 最大输出端口数（-1 表示无上限） */
    int maxOutputs() default 1;

    /** 所需权限列表 */
    String[] permissions() default {};

    /** 依赖的其他插件 ID 列表 */
    String[] dependencies() default {};
}
