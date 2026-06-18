package com.etl.core.meta;

/**
 * 端口定义 — 节点的输入/输出端口约束。
 */
public class PortDef {
    private int minInputs;
    private int maxInputs;   // -1 表示无上限
    private int minOutputs;
    private int maxOutputs;  // -1 表示无上限

    public PortDef() {}

    public PortDef(int minInputs, int maxInputs, int minOutputs, int maxOutputs) {
        this.minInputs = minInputs;
        this.maxInputs = maxInputs;
        this.minOutputs = minOutputs;
        this.maxOutputs = maxOutputs;
    }

    public int getMinInputs() { return minInputs; }
    public void setMinInputs(int minInputs) { this.minInputs = minInputs; }
    public int getMaxInputs() { return maxInputs; }
    public void setMaxInputs(int maxInputs) { this.maxInputs = maxInputs; }
    public int getMinOutputs() { return minOutputs; }
    public void setMinOutputs(int minOutputs) { this.minOutputs = minOutputs; }
    public int getMaxOutputs() { return maxOutputs; }
    public void setMaxOutputs(int maxOutputs) { this.maxOutputs = maxOutputs; }

    /** 是否允许多输入（汇聚器特征） */
    public boolean isMultiInput() {
        return minInputs >= 2 || maxInputs > 1 || maxInputs == -1;
    }
}
