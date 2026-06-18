package com.etl.spi.lifecycle;

/**
 * 插件生命周期回调接口。
 * 插件开发者可选实现此接口，框架在生命周期各阶段调用对应方法。
 */
public interface PluginLifecycle {

    /** JAR 加载完成，Manifest 校验通过 */
    default void onLoad() {}

    /** 依赖检查通过 */
    default void onResolve() {}

    /** 权限校验通过，准备提供服务 */
    default void onStart() {}

    /** 停止服务（清理资源） */
    default void onStop() {}

    /** 卸载前清理 */
    default void onUnload() {}
}
