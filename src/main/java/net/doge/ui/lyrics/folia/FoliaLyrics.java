package net.doge.ui.lyrics.folia;

import net.doge.lyrics.LyricType;
import net.doge.lyrics.Statement;

import java.util.List;

// 歌词批次同时保留对应的子歌词类型，异步加载使用对象身份区分请求。
public record FoliaLyrics(List<Statement> lines, LyricType type) {
    public static final FoliaLyrics INSTRUMENTAL = new FoliaLyrics(List.of(), LyricType.TRANSLATION);

    public FoliaLyrics {
        if (lines != null) lines = List.copyOf(lines);
    }

    // null 表示尚在加载，空列表表示已确认的纯音乐时间轴。
    public boolean isLoading() {
        return lines == null;
    }
}
