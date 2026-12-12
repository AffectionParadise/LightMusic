package net.doge.sdk.service.tag;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.sdk.common.concurrent.RequestBatch;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.function.Consumer;

// 平台适配器仅解析自己返回的标签，聚合层负责加载内置数据与并发合并。
public final class TagLoader {
    @SafeVarargs
    public static void load(Tags group, Consumer<TagTable.Builder>... providers) {
        group.initialize(() -> {
            TagTable.Builder table = presets(group);
            RequestBatch<TagTable.Builder> batch = new RequestBatch<>();
            for (Consumer<TagTable.Builder> provider : providers) {
                batch.submit(() -> {
                    TagTable.Builder local = new TagTable.Builder(group);
                    provider.accept(local);
                    return local;
                });
            }
            for (TagTable.Builder local : batch.await()) table.merge(local);
            return table.build();
        });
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
