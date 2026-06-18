package com.etl.core.meta;

/**
 * 条件联动规则 — 字段的条件显示规则。
 * 对应 plugin-manifest.json 中 configSchema.fields[].conditional。
 */
public class ConditionalRule {
    private String field;      // 依赖的字段名
    private String operator;   // eq / neq / in / notIn
    private Object value;      // 比较值

    public ConditionalRule() {}

    public ConditionalRule(String field, String operator, Object value) {
        this.field = field;
        this.operator = operator;
        this.value = value;
    }

    public String getField() { return field; }
    public void setField(String field) { this.field = field; }
    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
    public Object getValue() { return value; }
    public void setValue(Object value) { this.value = value; }

    /** 评估条件是否满足 */
    public boolean evaluate(Object actualValue) {
        if (actualValue == null) return false;
        String actual = actualValue.toString();
        String expected = value != null ? value.toString() : "";
        return switch (operator) {
            case "eq" -> actual.equals(expected);
            case "neq" -> !actual.equals(expected);
            case "in" -> expected.contains(actual);
            case "notIn" -> !expected.contains(actual);
            default -> false;
        };
    }
}
