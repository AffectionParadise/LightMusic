package net.doge.catalog.match;

import net.doge.catalog.model.NetMusicInfo;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

// 固定元数据样本，匹配过程不补查时长，也不加载实际资源。
public final class MusicSourceChecks {
    public static void main(String[] args) {
        NetMusicInfo original = song("1", "Zoo", 200);
        MusicSourceMatcher matcher = new MusicSourceMatcher(original);
        NetMusicInfo credit = song("2", "Zoo (From \"Zootopia 2\")", 201);
        NetMusicInfo exact = song("3", "Zoo", 200);
        List<MusicCandidate> matches = matcher.findCandidates(Arrays.asList(original, credit,
                song("4", "Zoo (Live)", 200), song("5", "Zoo (Cover)", 200),
                song("6", "Zoo (Instrumental)", 200), song("7", "Zoo", 215), exact), false);
        if (matches.size() != 2 || matches.get(0).musicInfo != exact || matches.get(1).musicInfo != credit)
            throw new AssertionError("version filter or ranking");

        NetMusicInfo title = song("8", "慢慢走", 180);
        NetMusicInfo subtitle = song("9", "慢慢走（天黑月亮还不睡）", 0);
        title.setArtist("刘烨溦");
        subtitle.setArtist("刘烨溦");
        MusicSourceMatcher other = new MusicSourceMatcher(title);
        List<NetMusicInfo> sample = Collections.singletonList(subtitle);
        if (other.findCandidates(sample, true).size() != 1 || !other.findCandidates(sample, false).isEmpty())
            throw new AssertionError("pending duration");
        subtitle.setDuration(180);
        if (other.findCandidates(sample, false).size() != 1) throw new AssertionError("subtitle");
    }

    private static NetMusicInfo song(String id, String name, int seconds) {
        NetMusicInfo song = new NetMusicInfo();
        song.setId(id);
        song.setName(name);
        song.setArtist("Disney、Shakira");
        song.setAlbumName("Album");
        song.setDuration(seconds);
        return song;
    }
}
