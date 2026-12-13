package net.doge.util.core.collection;

import java.util.LinkedHashMap;
import java.util.Map;

// 通用映射表工厂，线程同步由持有缓存的组件负责。
public final class MapUtil {
    // 按访问顺序淘汰最久未使用的条目。
    public static <K, V> Map<K, V> lruCache(int limit) {
        if (limit < 1) throw new IllegalArgumentException("limit");
        return new LinkedHashMap<K, V>(Math.min(128, limit), .75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > limit;
            }
        };
    }
}
