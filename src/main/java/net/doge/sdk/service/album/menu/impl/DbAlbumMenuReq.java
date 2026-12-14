package net.doge.sdk.service.album.menu.impl;

import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.RegexUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class DbAlbumMenuReq {
    private static final class Holder {
        static final DbAlbumMenuReq INSTANCE = new DbAlbumMenuReq();
    }

    private DbAlbumMenuReq() {
    }

    public static DbAlbumMenuReq getInstance() {
        return Holder.INSTANCE;
    }

    // 相似专辑 API (豆瓣)
    private final String SIMILAR_ALBUM_DB_API = "https://music.douban.com/subject/%s/";

    /**
     * 获取相似专辑
     *
     * @return
     */
    public CommonResult<NetAlbumInfo> getSimilarAlbums(NetAlbumInfo albumInfo) {
        List<NetAlbumInfo> res = new ArrayList<>();
        int t;

        String id = albumInfo.getId();
        String albumInfoBody = HttpRequest.get(String.format(SIMILAR_ALBUM_DB_API, id))
                .executeAsStr();
        Document doc = Jsoup.parse(albumInfoBody);
        Elements rs = doc.select("dl.subject-rec-list");
        t = rs.size();
        for (int i = 0, len = rs.size(); i < len; i++) {
            Element album = rs.get(i);
            Element a = album.select("dd a").first();
            Element img = album.select("img").first();

            String albumId = RegexUtil.getGroup1("subject/(\\d+)/", a.attr("href"));
            String albumName = a.text();
            String coverImgThumbUrl = img.attr("src");

            NetAlbumInfo ai = new NetAlbumInfo();
            ai.setSource(NetResourceSource.DB);
            ai.setId(albumId);
            ai.setName(albumName);
            ai.setCoverImgThumbUrl(coverImgThumbUrl);
            SdkTasks.loadImage(ai, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                ai.setCoverImgThumb(coverImgThumb);
            });
            res.add(ai);
        }

        return new CommonResult<>(res, t);
    }
}
