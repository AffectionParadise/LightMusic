package net.doge.sdk.service.music.menu.impl;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.util.core.text.RegexUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.List;

public class GgMusicMenuReq {
    private static final class Holder {
        static final GgMusicMenuReq INSTANCE = new GgMusicMenuReq();
    }

    private GgMusicMenuReq() {
    }

    public static GgMusicMenuReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲信息 API (咕咕咕音乐)
    private final String SONG_DETAIL_GG_API = "http://www.gggmusic.com/thread-%s.htm";

    /**
     * 获取相似歌曲
     *
     * @return
     */
    public CommonResult<NetMusicInfo> getSimilarSongs(NetMusicInfo netMusicInfo) {
        List<NetMusicInfo> res = new ArrayList<>();
        int t;

        String id = netMusicInfo.getId();
        String musicInfoBody = HttpRequest.get(String.format(SONG_DETAIL_GG_API, id))
                .executeAsStr();
        Document doc = Jsoup.parse(musicInfoBody);
        Elements songs = doc.select("ul.text-middle.break-all li a");
        t = songs.size();
        for (int i = 0, len = songs.size(); i < len; i++) {
            Element song = songs.get(i);

            String songId = RegexUtil.getGroup1("thread-(.*?)\\.htm", song.attr("href"));
            String songName = song.text();

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.GG);
            musicInfo.setId(songId);
            musicInfo.setName(songName);

            res.add(musicInfo);
        }

        return new CommonResult<>(res, t);
    }
}
