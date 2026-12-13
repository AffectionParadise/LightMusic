package net.doge.catalog.model;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

// 封面可能同时显示在列表、队列和详情中，通知不占用资源原有的一次性回调。
public final class ArtworkUpdates {
    private static final CopyOnWriteArrayList<Consumer<Object>> listeners = new CopyOnWriteArrayList<>();

    public static void subscribe(Consumer<Object> listener) {
        listeners.addIfAbsent(listener);
    }

    public static void unsubscribe(Consumer<Object> listener) {
        listeners.remove(listener);
    }

    public static void publish(Object item) {
        for (Consumer<Object> listener : listeners) listener.accept(item);
    }
}
