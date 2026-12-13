package net.doge.sdk.service.tag;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.sdk.common.concurrent.RequestBatch;

import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

// 平台适配器仅解析自己返回的标签，聚合层负责加载内置数据与并发合并。
public final class TagLoader {
    private static final long TTL = TimeUnit.HOURS.toMillis(6);
    private static final long RETRY = TimeUnit.MINUTES.toMillis(1);
    private static final EnumMap<Tags, Sources> CACHE = new EnumMap<>(Tags.class);

    static {
        for (Tags group : Tags.values()) CACHE.put(group, new Sources());
    }

    // 一个注册项独立维护过期时间，同一平台的多个接口不会互相覆盖状态。
    private static final class Provider {
        TagTable.Builder last;
        long lastSuccess, retryAt;
        int failures;
    }

    private static final class Sources {
        Provider[] providers = new Provider[0];
    }

    private static final class Result {
        final int index;
        final TagTable.Builder rows;

        Result(int index, TagTable.Builder rows) {
            this.index = index;
            this.rows = rows;
        }
    }

    @SafeVarargs
    public static void load(Tags group, Consumer<TagTable.Builder>... providers) {
        refresh(group, System.currentTimeMillis(), providers);
    }

    // 每组串行发布，组内仅对已过期或可重试的接口并行取数。
    @SafeVarargs
    static void refresh(Tags group, long now, Consumer<TagTable.Builder>... providers) {
        Sources sources = CACHE.get(group);
        synchronized (sources) {
            if (sources.providers.length != providers.length) {
                sources.providers = new Provider[providers.length];
                for (int i = 0; i < providers.length; i++) sources.providers[i] = new Provider();
            }
            Provider[] slots = sources.providers;
            RequestBatch<Result> batch = new RequestBatch<>();
            boolean changed = !group.ready();
            for (int i = 0; i < slots.length; i++) {
                if (now < slots[i].retryAt) continue;
                changed = true;
                int index = i;
                batch.submit(() -> {
                    TagTable.Builder rows = new TagTable.Builder(group);
                    providers[index].accept(rows);
                    return new Result(index, rows);
                });
            }
            if (!changed) return;
            TagTable.Builder table = presets(group);
            TagTable.Builder[] results = new TagTable.Builder[slots.length];
            for (Result result : batch.await()) results[result.index] = result.rows;
            long next = Long.MAX_VALUE;
            for (int i = 0; i < slots.length; i++) {
                Provider slot = slots[i];
                if (now >= slot.retryAt) {
                    if (results[i] != null && !results[i].isEmpty()) {
                        slot.last = results[i];
                        slot.failures = 0;
                        slot.lastSuccess = now;
                        slot.retryAt = slot.lastSuccess + TTL;
                    } else {
                        slot.retryAt = now + (RETRY << Math.min(5, slot.failures++));
                    }
                }
                next = Math.min(next, slot.retryAt);
                if (slot.last != null) table.merge(slot.last);
            }
            group.publish(table.build(), next);
        }
    }

    // 文件按分类读取，模块名拼写错误或跨分类配置在加载时立即暴露。
    static TagTable.Builder presets(Tags group) {
        String path = "/catalog/tags/" + group.name().toLowerCase(Locale.ROOT) + ".json";
        try (InputStream input = TagLoader.class.getResourceAsStream(path)) {
            if (input == null) throw new IllegalStateException(path);
            JSONObject rows = JSON.parseObject(input, JSONObject.class);
            TagTable.Builder table = new TagTable.Builder(group);
            for (String label : rows.keySet()) {
                JSONObject mappings = rows.getJSONObject(label);
                for (String key : mappings.keySet())
                    table.put(label, TagModule.valueOf(key), mappings.getString(key));
            }
            return table;
        } catch (IOException ex) {
            throw new IllegalStateException(path, ex);
        }
    }
}
