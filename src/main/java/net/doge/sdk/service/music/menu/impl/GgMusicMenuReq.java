package net.doge.sdk.service.music.menu.impl;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.sdk.service.music.GgPage;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GgMusicMenuReq {
    private static final class Holder {
        static final GgMusicMenuReq INSTANCE = new GgMusicMenuReq();
    }

    private GgMusicMenuReq() {
    }

    public static GgMusicMenuReq getInstance() {
        return Holder.INSTANCE;
    }

    // 只保留相关推荐中的音乐主题，排除评论链接、当前歌曲和重复项。
    public CommonResult<NetMusicInfo> getSimilarSongs(NetMusicInfo netMusicInfo) {
        String id = netMusicInfo.getId();
        Document doc = GgPage.detail(id);
        List<NetMusicInfo> res = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        seen.add(id);
        for (Element link : doc.select("ul.text-middle.break-all li a, ul.list-unstyled li.text-truncate a[href*=thread-]")) {
            NetMusicInfo musicInfo = GgPage.song(link);
            if (musicInfo != null && seen.add(musicInfo.getId())) res.add(musicInfo);
        }
        return new CommonResult<>(res, res.size());
    }
}
