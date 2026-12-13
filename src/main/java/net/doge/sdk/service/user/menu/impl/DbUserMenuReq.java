package net.doge.sdk.service.user.menu.impl;

import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.model.RadioType;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.MultiCommonResultCallableExecutor;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

public class DbUserMenuReq {
    private static final class Holder {
        static final DbUserMenuReq INSTANCE = new DbUserMenuReq();
    }

    private DbUserMenuReq() {
    }

    public static DbUserMenuReq getInstance() {
        return Holder.INSTANCE;
    }

    // 用户专辑 API (豆瓣)
    private final String USER_ALBUM_DB_API = "https://music.douban.com/people/%s/collect";
    // 用户电台 API (豆瓣)
    private final String USER_RADIO_DB_API = "https://movie.douban.com/people/%s/collect";
    // 用户图书电台 API (豆瓣)
    private final String USER_BOOK_RADIO_DB_API = "https://book.douban.com/people/%s/collect";

    /**
     * 获取用户专辑（通过用户）
     *
     * @return
     */
    public CommonResult<NetAlbumInfo> getUserAlbums(NetUserInfo userInfo, int page) {
        List<NetAlbumInfo> res = new ArrayList<>();
        int total;

        String id = userInfo.getId();
        final int rn = 15;
        Map<String, Object> params = new HashMap<>();
        params.put("start", (page - 1) * rn);
        params.put("sort", "time");
        params.put("rating", "all");
        params.put("filter", "all");
        params.put("mode", "grid");
        String albumInfoBody = HttpRequest.get(String.format(USER_ALBUM_DB_API, id))
                .queryParams(params)
                .executeAsStr();
        Document doc = Jsoup.parse(albumInfoBody);
        Elements rs = doc.select(".item");
        String ts = RegexUtil.getGroup1("\\((\\d+)\\)", doc.select("#db-usr-profile .info h1").text());
        total = StringUtil.isEmpty(ts) ? rs.size() : Integer.parseInt(ts);
        total += total / rn * 5;
        for (int i = 0, len = rs.size(); i < len; i++) {
            Element radio = rs.get(i);
            Element a = radio.select("li.title a").first();
            Element intro = radio.select("li.intro").first();
            Element img = radio.select(".pic img").first();

            String radioId = RegexUtil.getGroup1("subject/(\\d+)/", a.attr("href"));
            String radioName = a.text();
            String coverImgThumbUrl = img.attr("src");
            String[] sp = intro.text().split(" / ");
            String artist = sp[0];
            String pubTime = sp[1];

            NetAlbumInfo albumInfo = new NetAlbumInfo();
            albumInfo.setSource(NetResourceSource.DB);
            albumInfo.setId(radioId);
            albumInfo.setName(radioName);
            albumInfo.setArtist(artist);
            albumInfo.setPublishTime(pubTime);
            albumInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            SdkTasks.loadImage(albumInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                albumInfo.setCoverImgThumb(coverImgThumb);
            });
            res.add(albumInfo);
        }

        return new CommonResult<>(res, total);
    }

    /**
     * 获取用户电台（通过用户）
     *
     * @return
     */
    public CommonResult<NetRadioInfo> getUserRadios(NetUserInfo userInfo, int page, int limit) {
        String id = userInfo.getId();
        Callable<CommonResult<NetRadioInfo>> getRadios = () -> {
            List<NetRadioInfo> r = new ArrayList<>();
            int t;

            final int rn = 15;
            Map<String, Object> params = new HashMap<>();
            params.put("start", (page - 1) * rn);
            params.put("sort", "time");
            params.put("rating", "all");
            params.put("filter", "all");
            params.put("mode", "grid");
            String radioInfoBody = HttpRequest.get(String.format(USER_RADIO_DB_API, id))
                    .queryParams(params)
                    .executeAsStr();
            Document doc = Jsoup.parse(radioInfoBody);
            Elements rs = doc.select(".item");
            String ts = RegexUtil.getGroup1("\\((\\d+)\\)", doc.select("#db-usr-profile .info h1").text());
            t = StringUtil.isEmpty(ts) ? rs.size() : Integer.parseInt(ts);
            t += t / rn * 5;
            for (int i = 0, len = rs.size(); i < len; i++) {
                Element radio = rs.get(i);
                Element a = radio.select("li.title a").first();
                Element intro = radio.select("li.intro").first();
                Element img = radio.select(".pic img").first();

                String radioId = RegexUtil.getGroup1("subject/(\\d+)/", a.attr("href"));
                String radioName = a.text();
                String dj = StringUtil.shorten(intro.text(), 100);
                String coverImgThumbUrl = img.attr("src");
                String category = "电影";

                NetRadioInfo radioInfo = new NetRadioInfo();
                radioInfo.setSource(NetResourceSource.DB);
                radioInfo.setId(radioId);
                radioInfo.setName(radioName);
                radioInfo.setDj(dj);
                radioInfo.setCategory(category);
                radioInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                SdkTasks.loadImage(radioInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    radioInfo.setCoverImgThumb(coverImgThumb);
                });
                r.add(radioInfo);
            }
            return new CommonResult<>(r, t);
        };
        // 图书电台
        Callable<CommonResult<NetRadioInfo>> getBookRadios = () -> {
            List<NetRadioInfo> r = new ArrayList<>();
            int t;

            final int rn = 15;
            Map<String, Object> userBookRadioParams = new HashMap<>();
            userBookRadioParams.put("start", (page - 1) * rn);
            userBookRadioParams.put("sort", "time");
            userBookRadioParams.put("rating", "all");
            userBookRadioParams.put("filter", "all");
            userBookRadioParams.put("mode", "grid");
            String radioInfoBody = HttpRequest.get(String.format(USER_BOOK_RADIO_DB_API, id))
                    .queryParams(userBookRadioParams)
                    .executeAsStr();
            Document doc = Jsoup.parse(radioInfoBody);
            Elements rs = doc.select("li.subject-item");
            String ts = RegexUtil.getGroup1("\\((\\d+)\\)", doc.select("#db-usr-profile .info h1").text());
            t = StringUtil.isEmpty(ts) ? rs.size() : Integer.parseInt(ts);
            t += t / rn * 5;
            for (int i = 0, len = rs.size(); i < len; i++) {
                Element radio = rs.get(i);
                Element a = radio.select(".info a").first();
                Element pub = radio.select(".pub").first();
                Element img = radio.select(".pic img").first();

                String radioId = RegexUtil.getGroup1("subject/(\\d+)/", a.attr("href"));
                String radioName = a.text();
                String dj = pub.text().trim();
                String coverImgThumbUrl = img.attr("src");
                String category = "书籍";

                NetRadioInfo radioInfo = new NetRadioInfo();
                radioInfo.setType(RadioType.BOOK);
                radioInfo.setSource(NetResourceSource.DB);
                radioInfo.setId(radioId);
                radioInfo.setName(radioName);
                radioInfo.setDj(dj);
                radioInfo.setCategory(category);
                radioInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                SdkTasks.loadImage(radioInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    radioInfo.setCoverImgThumb(coverImgThumb);
                });
                r.add(radioInfo);
            }
            return new CommonResult<>(r, t);
        };

        MultiCommonResultCallableExecutor<NetRadioInfo> executor = new MultiCommonResultCallableExecutor<>();
        executor.submit(getRadios);
        executor.submit(getBookRadios);
        return executor.getResult();
    }
}
