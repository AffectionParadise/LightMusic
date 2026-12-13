package net.doge.sdk.service.music.menu.impl;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.service.hf.HfCatalog;
import net.doge.sdk.service.hf.HfPages;
import net.doge.sdk.service.hf.HfSong;
import net.doge.sdk.service.user.info.impl.HfUserInfoReq;
import org.jsoup.nodes.Document;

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

    // 旧版相似主题 API，仅在新版详情不存在时尝试。
    private final String SONG_DETAIL_HF_API = HfPages.BASE + "thread-%s.htm";

    // 优先使用站内相关推荐，缺失时提供该页面明确关联的歌手的其他作品。
    public CommonResult<NetMusicInfo> getSimilarSongs(NetMusicInfo netMusicInfo) {
        String id = netMusicInfo.getId();
        if (!HfPages.validId(id)) return CommonResult.create();
        Document doc = HfPages.detail(id);
        if (doc.body().children().isEmpty())
            doc = HfPages.get(HttpRequest.get(String.format(SONG_DETAIL_HF_API, id)).cookie(SdkCommon.HF_COOKIE));
        List<NetMusicInfo> songs = HfCatalog.related(doc, id);
        if (songs.isEmpty()) {
            HfSong song = new HfSong(doc);
            if (song.artistId != null && song.artistId.startsWith(HfPages.SINGER_PREFIX)) {
                NetUserInfo singer = new NetUserInfo();
                singer.setSource(netMusicInfo.getSource());
                singer.setId(song.artistId);
                singer.setName(song.artist);
                songs = HfUserInfoReq.getInstance().getMusicInfoInUser(singer, 1, 11).data;
                songs.removeIf(item -> id.equals(item.getId()));
                if (songs.size() > 10) songs = songs.subList(0, 10);
            }
        }
        return new CommonResult<>(songs, songs.size());
    }
}
