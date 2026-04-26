package org.example.zkf.agent.domain;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.*;

/**
 * 线程池工具类
 * 核心线程数：4
 * 最大线程数：8
 */
@Slf4j
@Component
public class ThreadPoolUtil {

    private final ThreadPoolExecutor executor;

    /**
     * 构造函数 - 初始化线程池
     */
    public ThreadPoolUtil() {
        this.executor = new ThreadPoolExecutor(
                4,                                      // 核心线程数
                8,                                      // 最大线程数
                60L,                                    // 空闲线程存活时间
                TimeUnit.SECONDS,                       // 时间单位
                new LinkedBlockingQueue<>(100),         // 工作队列（容量100）
                new ThreadPoolExecutor.CallerRunsPolicy() // 拒绝策略：由调用线程执行
        );

        // 允许核心线程超时
        this.executor.allowCoreThreadTimeOut(true);

        log.info("线程池初始化完成 - 核心线程: 4, 最大线程: 8, 队列容量: 100");
    }

    /**
     * 提交无返回值的任务
     *
     * @param task 任务
     */
    public void execute(Runnable task) {
        executor.execute(task);
    }

    /**
     * 提交有返回值的任务
     *
     * @param task 任务
     * @return Future对象
     */
    public <T> Future<T> submit(Callable<T> task) {
        return executor.submit(task);
    }

    /**
     * 提交有返回值的任务（Runnable）
     *
     * @param task   任务
     * @param result 返回结果
     * @return Future对象
     */
    public <T> Future<T> submit(Runnable task, T result) {
        return executor.submit(task, result);
    }

    /**
     * 获取当前活跃线程数
     *
     * @return 活跃线程数
     */
    public int getActiveCount() {
        return executor.getActiveCount();
    }

    /**
     * 获取已完成任务数
     *
     * @return 已完成任务数
     */
    public long getCompletedTaskCount() {
        return executor.getCompletedTaskCount();
    }

    /**
     * 获取队列中等待的任务数
     *
     * @return 等待任务数
     */
    public int getQueueSize() {
        return executor.getQueue().size();
    }

    /**
     * 获取线程池信息
     *
     * @return 线程池状态信息
     */
    public String getPoolStatus() {
        return String.format(
                "线程池状态 - 核心线程: %d, 最大线程: %d, 当前线程: %d, 活跃线程: %d, 队列大小: %d, 完成任务: %d",
                executor.getCorePoolSize(),
                executor.getMaximumPoolSize(),
                executor.getPoolSize(),
                executor.getActiveCount(),
                executor.getQueue().size(),
                executor.getCompletedTaskCount()
        );
    }

    /**
     * 优雅关闭线程池
     */
    public void shutdown() {
        log.info("开始关闭线程池...");
        executor.shutdown();
        try {
            if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                log.warn("线程池未能在60秒内关闭，强制关闭");
                executor.shutdownNow();
                if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                    log.error("线程池无法正常关闭");
                }
            }
            log.info("线程池已关闭");
        } catch (InterruptedException e) {
            log.error("线程池关闭被中断", e);
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 获取原始线程池对象（谨慎使用）
     *
     * @return ThreadPoolExecutor
     */
    public ThreadPoolExecutor getExecutor() {
        return executor;
    }
}
