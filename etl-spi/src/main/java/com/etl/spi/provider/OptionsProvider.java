package com.etl.spi.provider;

import java.util.List;
import java.util.Map;

/**
 * 动态选项提供器 — 配置面板的枚举字段可指定 Provider 动态获取选项。
 * 例如：数据库连接列表、表名列表。
 */
@FunctionalInterface
public interface OptionsProvider {

    /**
     * 获取选项列表。
     * @param context 可选的上下文参数（如当前配置值）
     * @return 选项列表，每项包含 label 和 value
     */
    List<Map.Entry<String, String>> getOptions(Map<String, Object> context) throws Exception;
}
