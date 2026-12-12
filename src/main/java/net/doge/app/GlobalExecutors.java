package net.doge.app;

import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * @author Doge
 * @description 线程池
 * @date 2020/12/12
 */
public class GlobalExecutors {
    // 下载任务(大小由设置决定)
    public static ThreadPoolExecutor downloadExecutor;
    // 请求
    public static final ThreadPoolExecutor requestExecutor = (ThreadPoolExecutor) Executors.newFixedThreadPool(12);
    // 聚合调用方和实际平台请求分池，避免相互等待。
    static final ThreadPoolExecutor providers = (ThreadPoolExecutor) Executors.newFixedThreadPool(12);
    // 图片加载
    public static final ThreadPoolExecutor imageExecutor = (ThreadPoolExecutor) Executors.newFixedThreadPool(5);

    // 调整并发度时复用下载队列，保留已提交的下载任务。
    public static synchronized void configureDownloads(int count) {
        if (downloadExecutor == null) downloadExecutor = (ThreadPoolExecutor) Executors.newFixedThreadPool(count);
        else {
            if (count > downloadExecutor.getMaximumPoolSize()) downloadExecutor.setMaximumPoolSize(count);
            downloadExecutor.setCorePoolSize(count);
            downloadExecutor.setMaximumPoolSize(count);
        }
    }

    public static void shutdown() {
        requestExecutor.shutdownNow();
        providers.shutdownNow();
        imageExecutor.shutdownNow();
        if (downloadExecutor != null) downloadExecutor.shutdownNow();
    }
}
