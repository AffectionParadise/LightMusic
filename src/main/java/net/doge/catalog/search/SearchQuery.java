package net.doge.catalog.search;

import lombok.EqualsAndHashCode;

// 只保存提交时的参数。后台查询不读取 Swing 组件。
@EqualsAndHashCode
public final class SearchQuery {
    public final String keyword;
    public final int source, page, limit, type;
    public final String tag, cursor;
    public final boolean byId;

    public SearchQuery(String keyword, int source, int page, int limit) {
        this(keyword, source, page, limit, MusicSearchType.NORMAL, null, false);
    }

    public SearchQuery(String keyword, int source, int page, int limit, int type, String tag, boolean byId) {
        this(keyword, source, page, limit, type, tag, byId, null);
    }

    // 同页的不同游标不能合并成一次请求。
    public SearchQuery(String keyword, int source, int page, int limit, String cursor) {
        this(keyword, source, page, limit, MusicSearchType.NORMAL, null, false, cursor);
    }

    private SearchQuery(String keyword, int source, int page, int limit, int type, String tag, boolean byId, String cursor) {
        this.cursor = cursor;
        this.keyword = keyword;
        this.source = source;
        this.page = page;
        this.limit = limit;
        this.type = type;
        this.tag = tag;
        this.byId = byId;
    }

    public boolean program() {
        return type == MusicSearchType.PROGRAM;
    }
}
