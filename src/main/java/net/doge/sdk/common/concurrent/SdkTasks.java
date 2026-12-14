package net.doge.sdk.common.concurrent;

import net.doge.catalog.model.ArtworkQueue;

import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;

// 启动层提供实际执行器，独立调用 SDK 时可直接使用公共池。
public final class SdkTasks {
    private static volatile Executor requests = ForkJoinPool.commonPool();
    private static volatile Executor images = ForkJoinPool.commonPool();

    public static void configure(Executor providerRequests, Executor imageLoads) {
        requests = Objects.requireNonNull(providerRequests);
        images = Objects.requireNonNull(imageLoads);
    }

    public static void request(Runnable request) {
        requests.execute(ArtworkQueue.inherit(request));
    }

    // 列表缩略图允许按当前可见性调整尚未开始的任务顺序。
    public static void loadImage(Object item, Runnable image) {
        if (!Thread.currentThread().isInterrupted()) ArtworkQueue.submit(images, item, image);
    }

    public static void loadImage(Runnable image) {
        if (!Thread.currentThread().isInterrupted()) ArtworkQueue.submit(images, image);
    }
}
