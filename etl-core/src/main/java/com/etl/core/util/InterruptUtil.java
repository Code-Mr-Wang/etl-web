package com.etl.core.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 中断处理工具类 */
public final class InterruptUtil {
    private static final Logger logger = LoggerFactory.getLogger(InterruptUtil.class);

    private InterruptUtil() {}

    public static void checkInterrupted() throws InterruptedException {
        if (Thread.currentThread().isInterrupted()) {
            logger.debug("检测到线程中断标志");
            throw new InterruptedException("Task cancelled by user");
        }
    }

    public static void closeQuietly(AutoCloseable resource) {
        if (resource != null) {
            try { resource.close(); } catch (Exception e) { logger.debug("关闭资源异常: {}", e.getMessage()); }
        }
    }

    public static void closeQuietly(AutoCloseable... resources) {
        for (AutoCloseable r : resources) closeQuietly(r);
    }
}
