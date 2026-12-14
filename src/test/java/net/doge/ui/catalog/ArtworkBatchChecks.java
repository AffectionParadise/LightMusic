package net.doge.ui.catalog;

import net.doge.catalog.model.ArtworkQueue;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.NetSheetInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.infra.image.ImageFiles;
import net.doge.sdk.common.concurrent.MultiCommonResultCallableExecutor;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.catalog.renderer.ItemRecommendListRenderer;
import net.doge.ui.widget.list.CustomList;

import javax.swing.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

// 通过可控的请求顺序和本地慢连接验证切页、恢复缓存与关闭正在传输的封面。
public final class ArtworkBatchChecks {
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        try (var providers = Executors.newFixedThreadPool(2)) {
            try {
                switchPages(providers);
                renderRelated(providers);
                cancelTransfer(providers);
            } finally {
                SdkTasks.configure(ForkJoinPool.commonPool(), ForkJoinPool.commonPool());
            }
        }
    }

    // 用真实的多源聚合线程提交两种图片任务，未渲染的资源不能挤占下载线程。
    private static CommonResult<NetPlaylistInfo> results(AtomicInteger completed) {
        var providers = new MultiCommonResultCallableExecutor<NetPlaylistInfo>();
        providers.submit(() -> {
            List<NetPlaylistInfo> data = new ArrayList<>();
            for (int i = 0; i < 300; i++) {
                NetPlaylistInfo item = new NetPlaylistInfo();
                item.setId(Integer.toString(i));
                SdkTasks.loadImage(item, completed::incrementAndGet);
                data.add(item);
            }
            return new CommonResult<>(data, data.size());
        });
        return providers.getResult();
    }

    // 快速切换后旧页不再下载，回到最新缓存页只补齐尚未完成的可见项。
    private static void switchPages(Executor providers) throws Exception {
        var work = new ConcurrentLinkedQueue<Runnable>();
        SdkTasks.configure(providers, work::add);
        var controller = new SearchController(Runnable::run, () -> 1, visible -> {}, error -> {
            throw new AssertionError(error);
        });
        AtomicInteger old = new AtomicInteger(), current = new AtomicInteger();
        List<NetPlaylistInfo> page = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            AtomicInteger count = i == 9 ? current : old;
            SwingUtilities.invokeAndWait(() -> controller.submitPage(null, () -> results(count), result -> {
                page.clear();
                page.addAll(result.data);
            }));
            SwingUtilities.invokeAndWait(() -> {
                for (int j = 0; j < 15; j++) ArtworkQueue.prioritize(page.get(j));
            });
            check(work.size() <= (i + 1) * 4, "unbounded submissions");
        }
        while (!work.isEmpty()) work.remove().run();
        check(old.get() == 0 && current.get() == 15, "stale or offscreen images loaded");
        SwingUtilities.invokeAndWait(controller::invalidate);
        ArtworkQueue.prioritize(page.get(30));
        check(work.isEmpty(), "hidden page queued work");
        SwingUtilities.invokeAndWait(controller::resumeArtwork);
        ArtworkQueue.prioritize(page.get(0));
        ArtworkQueue.prioritize(page.get(30));
        while (!work.isEmpty()) work.remove().run();
        check(current.get() == 16, "cache resume");
        SwingUtilities.invokeAndWait(controller::invalidate);
    }

    // 关联页跳转时请求控制器会失效，最终由接收页真实绘制的卡片触发首屏加载。
    private static void renderRelated(Executor providers) throws Exception {
        var work = new ConcurrentLinkedQueue<Runnable>();
        SdkTasks.configure(providers, work::add);
        AtomicInteger loaded = new AtomicInteger(), route = new AtomicInteger();
        var source = new SearchController(Runnable::run, route::get, b -> {}, error -> { throw new AssertionError(error); });
        var destination = new SearchController(Runnable::run, route::get, b -> {}, error -> { throw new AssertionError(error); });
        DefaultListModel<NetPlaylistInfo> model = new DefaultListModel<>();
        SwingUtilities.invokeAndWait(() -> source.submitTo(destination, () -> results(loaded), result -> {
            model.addAll(result.data);
            source.invalidate();
            route.incrementAndGet();
        }));
        SwingUtilities.invokeAndWait(() -> {
            CustomList<NetPlaylistInfo> list = new CustomList<>(model);
            list.setHorizontalCardLayout();
            list.setCellRenderer(new ItemRecommendListRenderer());
            list.setSize(900, 560);
            var surface = new BufferedImage(900, 560, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = surface.createGraphics();
            try {
                list.paint(g);
            } finally {
                g.dispose();
            }
        });
        while (!work.isEmpty()) work.remove().run();
        check(loaded.get() > 0 && loaded.get() < model.size(), "renderer did not activate visible artwork");
        SwingUtilities.invokeAndWait(destination::invalidate);
    }

    // 服务端只发一部分响应体，切页必须关闭连接，不能等读取超时或写回空封面。
    private static void cancelTransfer(Executor providers) throws Exception {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
             var images = (ThreadPoolExecutor) Executors.newFixedThreadPool(1)) {
            server.setSoTimeout(4000);
            SdkTasks.configure(providers, images);
            AtomicInteger written = new AtomicInteger();
            String url = "http://127.0.0.1:" + server.getLocalPort() + "/slow.png";
            AtomicInteger route = new AtomicInteger();
            var page = new SearchController(Runnable::run, route::get, b -> {}, error -> { throw new AssertionError(error); });
            NetSheetInfo sheet = new NetSheetInfo();
            SwingUtilities.invokeAndWait(() -> page.submitPage(null, () -> {
                SdkTasks.loadImage(sheet, () -> {
                    ImageFiles.readFromUrl(url);
                    written.incrementAndGet();
                });
                return new CommonResult<>(List.of(sheet), 1);
            }, result -> route.set(1)));
            SwingUtilities.invokeAndWait(() -> ArtworkQueue.prioritize(sheet));
            try (var socket = server.accept()) {
                socket.setSoTimeout(4000);
                var in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
                String line;
                while ((line = in.readLine()) != null && !line.isEmpty()) {
                    // 读取完整的请求头。
                }
                socket.getOutputStream().write(("HTTP/1.1 200 OK\r\nContent-Length: 50000\r\n\r\npartial")
                        .getBytes(StandardCharsets.US_ASCII));
                socket.getOutputStream().flush();
                SwingUtilities.invokeAndWait(() -> {
                    page.invalidate();
                    route.set(0);
                });
                images.submit(() -> {}).get(3, TimeUnit.SECONDS);
                check(written.get() == 0, "cancelled image published");
                check(in.read() == -1, "image connection still open");
            } finally {
                SwingUtilities.invokeAndWait(page::invalidate);
            }
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
