package com.etl.spi.annotations;

import java.lang.annotation.*;

/**
 * 配置字段注解 — 标记插件中的可配置字段。
 * 编译时 APT 扫描此注解生成 configSchema。
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.SOURCE)
@Documented
public @interface ConfigField {

    /** 字段显示标签 */
    String label();

    /** 字段类型 */
    String type() default "STRING";

    /** 是否必填 */
    boolean required() default false;

    /** 默认值 */
    String defaultValue() default "";

    /** 占位提示 */
    String placeholder() default "";

    /** 所属分组 */
    String group() default "basic";

    /** 正则校验模式 */
    String pattern() default "";

    /** 最小值（数值类型） */
    double min() default Double.NaN;

    /** 最大值（数值类型） */
    double max() default Double.NaN;

    /** 枚举选项（JSON 数组字符串） */
    String options() default "";

    /** 选项 Provider 类全限定名 */
    String optionsProvider() default "";

    /** 依赖字段名（条件联动） */
    String dependsOn() default "";

    /** 条件操作符：eq / neq / in / notIn */
    String dependsOperator() default "eq";

    /** 条件比较值 */
    String dependsValue() default "";

    /** 是否为敏感字段（KMS 存储） */
    boolean secret() default false;
}
