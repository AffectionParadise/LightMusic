package net.doge.ui.widget.list;

import net.doge.ui.UIPreProcessor;
import net.doge.ui.catalog.SearchController;
import net.doge.ui.widget.scrollpane.CustomScrollPane;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

// 慢请求、并发与乱序回调均通过真实的 Swing 事件队列验证。
public final class ListLoadingChecks {
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(ListLoadingChecks::start);
        try {
            if (!visible.await(4, TimeUnit.SECONDS)) throw new AssertionError("missing loading indication");
            SwingUtilities.invokeAndWait(ListLoadingChecks::checkOverlay);
            SwingUtilities.invokeAndWait(ListLoadingChecks::checkRequests);
            SwingUtilities.invokeAndWait(() -> check(published == 2, "stale result"));
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                first.accept(false);
                second.accept(false);
                poll.stop();
            });
        }
    }

    private static final CountDownLatch visible = new CountDownLatch(1);
    private static ListLoading first, second;
    private static JViewport target, other;
    private static Timer poll;
    private static int published;

    // 两个任务同时操作一张列表，另一个视口保持原状。
    private static void start() {
        target = new CustomScrollPane(new CustomList<>()).getViewport();
        target.setSize(460, 200);
        target.doLayout();
        other = new CustomScrollPane(new CustomList<>()).getViewport();
        first = new ListLoading(() -> target);
        second = new ListLoading(() -> target);
        first.accept(true);
        second.accept(true);
        check(!ListLoading.visible(target), "short request flicker");
        poll = new Timer(20, e -> {
            if (ListLoading.visible(target)) visible.countDown();
        });
        poll.start();
    }

    private static void checkOverlay() {
        first.accept(false);
        check(ListLoading.visible(target) && !ListLoading.visible(other), "wrong scope");
        BufferedImage image = new BufferedImage(460, 200, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        target.paint(g);
        g.dispose();
        check(image.getRGB(230, 100) != 0 && image.getRGB(1, 1) == 0, "badge bounds");
        check(target.getComponentCount() == 1 && target.getComponent(0) == target.getView(), "blocking component");
        second.accept(false);
        check(!ListLoading.visible(target), "indicator not released");
    }

    // 在 EDT 回写前提交新任务，再切走页面，只有仍属于当前页的结果可以生效。
    private static void checkRequests() {
        AtomicInteger route = new AtomicInteger();
        SearchController requests = new SearchController(Runnable::run, () -> 0, first, e -> {
            throw new AssertionError(e);
        });
        requests.submitRelated(() -> 1, i -> published += i);
        requests.submitRelated(() -> 2, i -> published += i);
        SearchController departed = new SearchController(Runnable::run, route::get, second, e -> {
            throw new AssertionError(e);
        });
        departed.submitRelated(() -> 4, i -> published += i);
        route.incrementAndGet();
    }

    private static void check(boolean result, String reason) {
        if (!result) throw new AssertionError(reason);
    }
}
