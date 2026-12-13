package net.doge.sdk.service.music.info.impl.musicinfo;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.MultiRunnableExecutor;
import net.doge.sdk.util.SdkUtil;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.media.DurationUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MeMusicInfoReq {
    private static final class Holder {
        static final MeMusicInfoReq INSTANCE = new MeMusicInfoReq();
    }

    private MeMusicInfoReq() {
    }

    public static MeMusicInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲信息 API (猫耳)
    private final String SONG_DETAIL_ME_API = "https://www.missevan.com/sound/getsound";
    // 歌曲专辑信息 API (猫耳)
    private final String SONG_ALBUM_DETAIL_ME_API = "https://www.missevan.com/dramaapi/getdramabysound";
    // 弹幕 API (猫耳)
    private final String DM_ME_API = "https://www.missevan.com/sound/getdm";

    /**
     * 补充 NetMusicInfo 歌曲信息(包括 时长、专辑名称、封面图片、歌词)
     */
    public void fillMusicInfo(NetMusicInfo musicInfo) {
        String id = musicInfo.getId();
        // 歌曲信息
        Runnable fillMusicInfo = () -> {
            Map<String, Object> params = new HashMap<>();
            params.put("soundid", id);
            String songBody = HttpRequest.get(SONG_DETAIL_ME_API)
                    .queryParams(params)
                    .executeAsStr();
            if (songBody == null || !songBody.trim().startsWith("{")) return;
            JSONObject info = JSONObject.parseObject(songBody).getJSONObject("info");
            if (info == null || info.getJSONObject("sound") == null) return;
            JSONObject data = info.getJSONObject("sound");
            // 时长是毫秒，转为秒
            if (!musicInfo.hasDuration()) {
                double duration = data.getDoubleValue("duration") / 1000;
                musicInfo.setDuration(duration);
            }
            String artist = data.getString("username");
            if (!musicInfo.hasArtist()) musicInfo.setArtist(artist);
            String artistId = data.getString("user_id");
            if (!musicInfo.hasArtistId()) musicInfo.setArtistId(artistId);
            String albumThumbUrl = TrackCover.first(data, "front_cover", "cover");
            TrackCover.load(musicInfo, albumThumbUrl);
        };
        // 专辑信息
        Runnable fillAlbumInfo = () -> {
            Map<String, Object> songAlbumDetailParams = new HashMap<>();
            songAlbumDetailParams.put("sound_id", id);
            String albumBody = HttpRequest.get(SONG_ALBUM_DETAIL_ME_API)
                    .queryParams(songAlbumDetailParams)
                    .executeAsStr();
            String infoStr = JSONObject.parseObject(albumBody).getString("info");
            // 可能是字符串也可能是 json 对象，先判断
            if (!JsonUtil.isValidObject(infoStr)) return;
            JSONObject info = JSONObject.parseObject(infoStr);
            JSONObject albumData = SdkUtil.optionalObject(info, "drama");
            String albumName = albumData.getString("name");
            if (!musicInfo.hasAlbumName()) musicInfo.setAlbumName(albumName);
            String albumId = albumData.getString("id");
            if (!musicInfo.hasAlbumId()) musicInfo.setAlbumId(albumId);
        };

        MultiRunnableExecutor executor = new MultiRunnableExecutor();
        executor.submit(fillMusicInfo);
        executor.submit(fillAlbumInfo);
        executor.await();
    }

    /**
     * 为 NetMusicInfo 填充歌词字符串（包括原文、翻译、罗马音），没有的部分填充 ""
     */
    public void fillLyric(NetMusicInfo musicInfo) {
        if (musicInfo.isLyricIntegrated()) return;
        String id = musicInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("soundid", id);
        String dmBody = HttpRequest.get(DM_ME_API)
                .queryParams(params)
                .executeAsStr();
        Document doc = Jsoup.parse(dmBody);
        Elements elements = doc.select("d");
        // 限制弹幕数量，避免引发性能问题
        final int dmLimit = 300;
        List<Element> ds = elements.subList(0, Math.min(elements.size(), dmLimit));
        StringBuilder sb = new StringBuilder();
        for (Element d : ds) {
            double time = Double.parseDouble(d.attr("p").split(",", 2)[0]);
            sb.append(DurationUtil.formatToLyricTime(time));
            sb.append(d.text());
            sb.append("\n");
        }
        String lyrics = sb.toString();
        musicInfo.setLyric(lyrics);
        musicInfo.setTrans("");
        musicInfo.setRoma("");
    }
}
