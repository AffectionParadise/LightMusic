package net.doge.catalog.tag;

import java.util.List;
import java.util.function.Supplier;

// 每个分类独立初始化，读者只会看到完整的不可变快照。
public enum Tags {
    PROGRAM_SEARCH,
    REC_PLAYLIST,
    HOT_PLAYLIST,
    HOT_SONG,
    NEW_SONG,
    NEW_ALBUM,
    ARTIST,
    RADIO,
    PROGRAM,
    MV;

    private volatile TagTable table;
    private volatile long refreshAfter = Long.MAX_VALUE;

    // 同一分类的并发首次访问只触发一次加载。取消或失败后允许重试。
    public synchronized void initialize(Supplier<TagTable> loader) {
        if (table != null) return;
        TagTable loaded = loader.get();
        if (loaded.group != this) throw new IllegalArgumentException(name());
        table = loaded;
    }

    // 读取方在刷新期间继续使用完整的旧快照。
    public synchronized void publish(TagTable next, long deadlineMillis) {
        if (next.group != this) throw new IllegalArgumentException(name());
        table = next;
        refreshAfter = deadlineMillis;
    }

    public boolean needsRefresh() {
        return table == null || System.currentTimeMillis() >= refreshAfter;
    }

    public boolean ready() {
        return table != null;
    }

    // 直接读取尚未初始化的分类时仍可显示默认项。
    public List<String> names(int source) {
        TagTable snapshot = table;
        return snapshot == null ? java.util.Collections.singletonList(TagTable.defaultName()) : snapshot.names(source);
    }

    public TagTable.Entry find(String name) {
        TagTable snapshot = table;
        return snapshot == null ? TagTable.Entry.EMPTY : snapshot.find(name);
    }
}
