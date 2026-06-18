package com.etl.core.model;

import java.util.Map;

/**
 * 流程节点定义 — 与前端 React Flow 的 Node 数据模型对齐。
 *
 * <p>节点有两种状态：</p>
 * <ul>
 *   <li><b>未定稿（draft）</b>：pluginId 为 null，仅占位，尚未选择具体插件类型</li>
 *   <li><b>已定型</b>：pluginId 不为空，节点关联了具体插件</li>
 * </ul>
 */
public class PipelineNode {

    /** 节点 ID（前端生成，全局唯一） */
    private String id;

    /** 关联的插件 ID，为 null 表示未定稿 */
    private String pluginId;

    /** 显示名称 */
    private String displayName;

    /** 角色：SOURCE / PROCESSOR / SINK（未定稿节点的骨架角色） */
    private String role;

    /** 是否为未定稿节点 */
    private boolean draft;

    /** 用户填写的配置值（key=字段名, value=字段值） */
    private Map<String, Object> config;

    /** 画布 X 坐标 */
    private double x;

    /** 画布 Y 坐标 */
    private double y;

    public PipelineNode() {}

    public PipelineNode(String id, String role, double x, double y) {
        this.id = id;
        this.role = role;
        this.draft = true;
        this.x = x;
        this.y = y;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPluginId() { return pluginId; }
    public void setPluginId(String pluginId) { this.pluginId = pluginId; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean isDraft() { return draft; }
    public void setDraft(boolean draft) { this.draft = draft; }
    public Map<String, Object> getConfig() { return config; }
    public void setConfig(Map<String, Object> config) { this.config = config; }
    public double getX() { return x; }
    public void setX(double x) { this.x = x; }
    public double getY() { return y; }
    public void setY(double y) { this.y = y; }
}
