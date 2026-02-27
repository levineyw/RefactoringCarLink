package com.bicv.carlink.manager;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class ThreadPoolManager {

    // 单例实例
    private static volatile ThreadPoolManager instance;

    // 线程池
    private final ExecutorService executorService;

    // 私有构造函数，防止外部实例化
    private ThreadPoolManager() {
        // 获取 CPU 核心数
        int cpuCount = Runtime.getRuntime().availableProcessors();
        // 核心线程数
        int corePoolSize = cpuCount + 1;
        // 最大线程数
        int maximumPoolSize = cpuCount * 2 + 1;
        // 线程空闲时间
        long keepAliveTime = 30L;
        // 时间单位
        TimeUnit unit = TimeUnit.SECONDS;
        // 工作队列
        BlockingQueue<Runnable> workQueue = new LinkedBlockingQueue<>(128);

        // 创建线程池
        executorService = new ThreadPoolExecutor(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                workQueue,
                new ThreadFactory() {
                    private final AtomicInteger threadNumber = new AtomicInteger(1);

                    @Override
                    public Thread newThread(Runnable r) {
                        Thread thread = new Thread(r, "ThreadPoolManager-thread-" + threadNumber.getAndIncrement());
                        thread.setDaemon(false); // 设置为非守护线程
                        return thread;
                    }
                },
                new ThreadPoolExecutor.CallerRunsPolicy() // 拒绝策略：由调用线程处理任务
        );
    }

    // 获取单例实例
    public static ThreadPoolManager getInstance() {
        if (instance == null) {
            synchronized (ThreadPoolManager.class) {
                if (instance == null) {
                    instance = new ThreadPoolManager();
                }
            }
        }
        return instance;
    }

    // 提交 Runnable 任务
    public void execute(Runnable task) {
        if (executorService.isShutdown()) {
            throw new RejectedExecutionException("ThreadPoolManager has been shut down");
        }
        executorService.execute(task);
    }

    // 提交 Callable 任务并返回 Future
    public <T> Future<T> submit(Callable<T> task) {
        if (executorService.isShutdown()) {
            throw new RejectedExecutionException("ThreadPoolManager has been shut down");
        }
        return executorService.submit(task);
    }

    // 关闭线程池
    public void shutdown() {
        if (!executorService.isShutdown()) {
            executorService.shutdown();
        }
    }

    // 立即关闭线程池（强制关闭）
    public void shutdownNow() {
        if (!executorService.isShutdown()) {
            executorService.shutdownNow();
        }
    }

    // 检查线程池是否已关闭
    public boolean isShutdown() {
        return executorService.isShutdown();
    }

    // 检查线程池是否已完成所有任务
    public boolean isTerminated() {
        return executorService.isTerminated();
    }

    // 等待线程池终止
    public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        return executorService.awaitTermination(timeout, unit);
    }
}
