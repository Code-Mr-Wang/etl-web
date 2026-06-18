package com.etl.spi.enums;

/**
 * 插件角色枚举 — 三大角色（替换旧的 NodeType 枚举）。
 * SOURCE: 0 入 1 出（数据源/水龙头）
 * PROCESSOR: 1~N 入 1 出（处理器/净水器）
 * SINK: 1 入 0 出（输出源/水桶）
 */
public enum Role {
    SOURCE,
    PROCESSOR,
    SINK
}
