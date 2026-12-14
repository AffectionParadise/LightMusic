package net.doge.ui.catalog;

import com.alibaba.fastjson2.JSONObject;
import net.doge.config.SearchHistoryConfig;
import net.doge.ui.widget.panel.KeywordsPanel;

import javax.swing.*;
import java.util.List;

import static net.doge.config.SearchHistoryConfig.*;

// 各搜索类型独立去重、存取及裁剪，历史容量为零时不创建按钮。
public final class SearchHistoriesChecks {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var history = new SearchHistories(word -> {});
            for (var key : SearchHistoryConfig.values()) {
                history.install(key, new KeywordsPanel());
                history.record(key, "first", 2);
                history.record(key, key.name(), 2);
                history.record(key, "first", 2);
            }
            JSONObject config = new JSONObject();
            history.save(config, 2);
            history.restore(config, 2);
            history.save(config, 2);
            for (var key : SearchHistoryConfig.values())
                if (!key.read(config, 2).equals(List.of("first", key.name()))) throw new AssertionError(key);
            history.record(MUSIC, "recent", 2);
            history.trim(1);
            history.save(config, 2);
            if (!MUSIC.read(config, 2).equals(List.of("recent")) || !MV.read(config, 2).equals(List.of("first")))
                throw new AssertionError("Inconsistent history");
            history.trim(0);
            history.record(MUSIC, "hidden", 0);
            history.save(config, 2);
            for (var key : SearchHistoryConfig.values()) if (!key.read(config, 2).isEmpty()) throw new AssertionError(key);
        });
    }
}
