package net.doge.sdk.service.music.menu.impl;

import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.sdk.common.SdkCommon;
import net.doge.catalog.query.CommonResult;
import net.doge.util.core.text.RegexUtil;
import net.doge.infra.http.HttpRequest;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

public class HfMusicMenuReq {
    private static final class Holder {
        static final HfMusicMenuReq INSTANCE = new HfMusicMenuReq();
    }

    private HfMusicMenuReq() {
    }

    public static HfMusicMenuReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲信息 API (音乐磁场)
    private final String SONG_DETAIL_HF_API = "https://www.hifiti.net/thread-%s.htm";

    /**
     * 获取相似歌曲
     *
     * @return
     */
    public CommonResult<NetMusicInfo> getSimilarSongs(NetMusicInfo netMusicInfo) {
        List<NetMusicInfo> res = new ArrayList<>();
        int t;

        String id = netMusicInfo.getId();
        String musicInfoBody = HttpRequest.get(String.format(SONG_DETAIL_HF_API, id))
                .cookie(SdkCommon.HF_COOKIE)
                .executeAsStr();
        Document doc = Jsoup.parse(musicInfoBody);
        Elements songs = doc.select(".relate_post a");
        t = songs.size();
        for (int i = 0, len = songs.size(); i < len; i++) {
            Element song = songs.get(i);

            String songId = RegexUtil.getGroup1("thread-(.*?)\\.htm", song.attr("href"));
            String songName = song.text();

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.HF);
            musicInfo.setId(songId);
            musicInfo.setName(songName);

            res.add(musicInfo);
        }

        return new CommonResult<>(res, t);
    }
}
