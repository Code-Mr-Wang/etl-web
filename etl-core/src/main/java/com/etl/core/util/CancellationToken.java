package com.etl.core.util;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 取消令牌，基于 CompletableFuture 作为取消信号，同时支持注册多个线程以便中断。
 */
public class CancellationToken {
    private final CompletableFuture<Void> cancelFuture = new CompletableFuture<>();
    private final Set<Thread> registeredThreads = ConcurrentHashMap.newKeySet();

    /** 请求取消任务 */
    public void cancel() {
        if (!cancelFuture.isDone()) {
            cancelFuture.complete(null);
            for (Thread t : registeredThreads) {
                if (t != null && t != Thread.currentThread()) {
                    t.interrupt();
                }
            }
        }
    }

    public boolean isCancelled() { return cancelFuture.isDone(); }

    public void throwIfCancelled() throws InterruptedException {
        if (cancelFuture.isDone()) {
            throw new InterruptedException("Task has been cancelled");
        }
    }

    public void registerThread(Thread thread) {
        if (thread != null) registeredThreads.add(thread);
    }

    public void clearThread() { clearThread(Thread.currentThread()); }

    public void clearThread(Thread thread) {
        if (thread != null) registeredThreads.remove(thread);
    }

    public void clearAllThreads() { registeredThreads.clear(); }

    public boolean awaitCancellation(long timeoutMillis) throws InterruptedException {
        try {
            cancelFuture.get(timeoutMillis, TimeUnit.MILLISECONDS);
            return true;
        } catch (TimeoutException e) {
            return false;
        } catch (ExecutionException e) {
            return true;
        }
    }
}
