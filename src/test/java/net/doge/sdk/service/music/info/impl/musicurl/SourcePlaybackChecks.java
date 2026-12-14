package net.doge.sdk.service.music.info.impl.musicurl;

import com.alibaba.fastjson2.JSONArray;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.service.music.GgPage;
import net.doge.sdk.service.playlist.info.impl.BiPlaylistInfoReq;
import org.jsoup.Jsoup;

import java.util.List;

// 离线覆盖播放器引用、榜单预览和普通 HLS 与授权音轨的边界。
public final class SourcePlaybackChecks {
    public static void main(String[] args) {
        checkGg();
        String prefix = "#EXTM3U\n#EXT-X-KEY:";
        if (MeMusicUrlReq.protectedPlaylist("#EXTM3U\n#EXTINF:4,\ntrack.ts")
                || MeMusicUrlReq.protectedPlaylist(prefix + "METHOD=AES-128,URI=\"local.key\"")
                || !MeMusicUrlReq.protectedPlaylist(prefix + "METHOD=SAMPLE-AES,URI=\"uri:test\"")
                || !MeMusicUrlReq.protectedPlaylist("#EXTM3U\n#EXT-X-SESSION-KEY:METHOD=SAMPLE-AES-CTR"))
            throw new AssertionError("HLS method");

        checkTrack("window.abc_splayer_music_info = {tid:456,type:\"kuwo\",href:\"123\"};", "123");
        checkTrack("const musicTags = [{\"type\":\"kuwo\",\"id\":\"234\"}];", "234");
        if (EmbeddedTrack.find(Jsoup.parse("<script>const musicTags=[{type:'other',id:12}]</script>")) != null)
            throw new AssertionError("unknown player");

        List<NetMusicInfo> tracks = BiPlaylistInfoReq.tracks(JSONArray.parseArray(
                "[{\"id\":91,\"title\":\"first\",\"duration\":123},{\"id\":92,\"title\":\"second\"}]"));
        if (tracks.size() != 2 || !"91".equals(tracks.get(0).getId()) || tracks.get(0).getDuration() != 123
                || tracks.get(1).getSource() != NetResourceSource.BI || tracks.get(1).hasDuration())
            throw new AssertionError("playlist preview");
    }

    // 覆盖搜索本地分页、重复帖子、权限页面、首帖歌词及新旧播放器的公开数据。
    private static void checkGg() {
        var doc = Jsoup.parse("""
                <li class="thread"><div class="style3_subject break-all">
                  <a href="thread-11.htm"><span>甲</span>《曲名 (Live)》[FLAC/MP3-320K]</a>
                </div></li>
                <li class="thread"><a href="thread-11.htm">重复</a></li>
                <li class="thread"><a href="/thread-12.htm">乙 / 丙 - 雪人</a></li>
                <li class="thread"><a href="thread-13.htm">旧曲 - 甲</a></li>
                <li class="thread"><a href="thread-bad.htm">失效</a></li>
                <div class="message break-all" isfirst="1">
                  <p>介绍</p><h5>歌词</h5><p>第一行<br>第二行</p><h5>其他</h5><p>说明</p>
                </div>
                <div class="message break-all mt-1"><p>留言</p></div>
                """, GgPage.ROOT);
        var first = GgPage.songs(doc, 1, 1);
        var second = GgPage.songs(doc, 2, 1);
        if (first.total != 3 || first.data.size() != 1 || !"曲名 (Live)".equals(first.data.getFirst().getName())
                || !"乙 / 丙".equals(second.data.getFirst().getArtist()) || !"12".equals(second.data.getFirst().getId())
                || !"旧曲".equals(GgPage.songs(doc, 3, 1).data.getFirst().getName())
                || !GgPage.songs(doc, 4, 1).data.isEmpty() || !GgPage.songs(Jsoup.parse("无权查看他人资料"), 1, 20).data.isEmpty()
                || !"第一行\n第二行".equals(GgPage.lyrics(doc).strip()))
            throw new AssertionError("GG page");
        var legacy = GgPlayer.resolve(Jsoup.parse("""
                <script>new APlayer({music: [{title: "咕咕咕音乐", author:"gggmusic.com",
                url: base64_decode("L211c2ljL+iMg+aZk+iQsSAtIOmbquS6ui5tcDM="),pic:"/upload/666.jpg"}]})</script>
                """));
        if (!"/music/范晓萱 - 雪人.mp3".equals(java.net.URI.create(legacy.url()).getPath())
                || !legacy.artist().isEmpty() || legacy.albumThumbUrl() != null)
            throw new AssertionError("GG legacy player");
        var player = GgPlayer.parse("""
                {"code":0,"data":[{"url":"!"},{"title":"曲名","author":"甲",
                "url":"dWdnY2Y6Ly9ya256Y3lyLmJldC9ncmZnLnpjMw==","pic":"https://example.org/image.jpg"}]}
                """);
        if (!"https://example.org/test.mp3".equals(player.url()) || !"甲".equals(player.artist())
                || !"https://example.org/image.jpg".equals(player.albumThumbUrl())
                || !GgPlayer.parse("{\"code\":1}").url().isEmpty())
            throw new AssertionError("GG player");
    }

    // 帖子的编号不能替代站点声明的原曲编号。
    private static void checkTrack(String script, String expected) {
        NetMusicInfo track = EmbeddedTrack.find(Jsoup.parse("<script>" + script + "</script>"));
        if (track == null || track.getSource() != NetResourceSource.KW || !expected.equals(track.getId()))
            throw new AssertionError("embedded track " + expected);
    }
}
