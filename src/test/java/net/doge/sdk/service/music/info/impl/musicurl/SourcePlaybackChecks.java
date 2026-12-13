package net.doge.sdk.service.music.info.impl.musicurl;

import com.alibaba.fastjson2.JSONArray;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.service.playlist.info.impl.BiPlaylistInfoReq;
import org.jsoup.Jsoup;

import java.util.List;

// 离线覆盖播放器引用、榜单预览和普通 HLS 与授权音轨的边界。
public final class SourcePlaybackChecks {
    public static void main(String[] args) {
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

    // 帖子的编号不能替代站点声明的原曲编号。
    private static void checkTrack(String script, String expected) {
        NetMusicInfo track = EmbeddedTrack.find(Jsoup.parse("<script>" + script + "</script>"));
        if (track == null || track.getSource() != NetResourceSource.KW || !expected.equals(track.getId()))
            throw new AssertionError("embedded track " + expected);
    }
}
