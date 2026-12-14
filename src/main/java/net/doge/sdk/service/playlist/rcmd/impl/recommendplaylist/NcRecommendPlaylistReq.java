package net.doge.sdk.service.playlist.rcmd.impl.recommendplaylist;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.infra.http.constant.Method;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.text.LangUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NcRecommendPlaylistReq {
    private static final class Holder {
        static final NcRecommendPlaylistReq INSTANCE = new NcRecommendPlaylistReq();
    }

    private NcRecommendPlaylistReq() {
    }

    public static NcRecommendPlaylistReq getInstance() {
        return Holder.INSTANCE;
    }

    // 推荐歌单 API (网易云)
    private final String RECOMMEND_PLAYLIST_NC_API = "https://music.163.com/weapi/personalized/playlist";
    // 发现歌单 API (网易云)
    private final String DISCOVER_PLAYLIST_NC_API = "https://music.163.com/discover/playlist/";
    // 曲风歌单 API (网易云)
    private final String STYLE_PLAYLIST_NC_API = "https://music.163.com/api/style-tag/home/playlist";

    /**
     * 发现歌单
     */
    public CommonResult<NetPlaylistInfo> getDiscoverPlaylists(int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t;

        final int lim = Math.min(35, limit);
        Map<String, Object> params = new HashMap<>();
        params.put("order", "hot");
        params.put("offset", (page - 1) * lim);
        params.put("limit", lim);
        String playlistInfoBody = HttpRequest.get(DISCOVER_PLAYLIST_NC_API)
                .queryParams(params)
                .executeAsStr();
        Document doc = Jsoup.parse(playlistInfoBody);
        Elements playlists = doc.select("ul.m-cvrlst.f-cb li");
        Elements a = doc.select(".u-page a");
        t = Integer.parseInt(a.get(a.size() - 2).text()) * limit;
        for (int i = 0, len = playlists.size(); i < len; i++) {
            Element playlist = playlists.get(i);
            Element pa = playlist.select("p.dec a.tit.f-thide.s-fc0").first();
            Element nb = playlist.select(".bottom span.nb").first();
            Element fc = playlist.select("a.nm.nm-icn.f-thide.s-fc3").first();
            Element img = playlist.select(".u-cover.u-cover-1 img").first();

            String playlistId = RegexUtil.getGroup1("id=(\\d+)", pa.attr("href"));
            String playlistName = pa.text();
            String creator = fc.text();
            String creatorId = RegexUtil.getGroup1("id=(\\d+)", fc.attr("href"));
            Long playCount = LangUtil.parseNumber(nb.text());
            String coverImgThumbUrl = img.attr("src");

            NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
            playlistInfo.setId(playlistId);
            playlistInfo.setName(playlistName);
            playlistInfo.setCreator(creator);
            playlistInfo.setCreatorId(creatorId);
            playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            playlistInfo.setPlayCount(playCount);
            SdkTasks.loadImage(playlistInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                playlistInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(playlistInfo);
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 发现歌单
     */
    public CommonResult<NetPlaylistInfo> getRecommendPlaylists(int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t;

        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String playlistInfoBody = SdkCommon.ncRequest(Method.POST, RECOMMEND_PLAYLIST_NC_API, "{\"n\":1000,\"limit\":100,\"total\":true}", options)
                .executeAsStr();
        JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
        JSONArray playlistArray = playlistInfoJson.getJSONArray("result");
        t = playlistArray.size();
        for (int i = (page - 1) * limit, len = Math.min(playlistArray.size(), page * limit); i < len; i++) {
            JSONObject playlistJson = playlistArray.getJSONObject(i);

            String playlistId = playlistJson.getString("id");
            String playlistName = playlistJson.getString("name");
            Long playCount = playlistJson.getLong("playCount");
            Integer trackCount = playlistJson.getIntValue("trackCount");
            String coverImgThumbUrl = playlistJson.getString("picUrl");

            NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
            playlistInfo.setId(playlistId);
            playlistInfo.setName(playlistName);
            playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            playlistInfo.setPlayCount(playCount);
            playlistInfo.setTrackCount(trackCount);
            SdkTasks.loadImage(playlistInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                playlistInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(playlistInfo);
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 曲风歌单
     */
    public CommonResult<NetPlaylistInfo> getStylePlaylists(String tag, int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.REC_PLAYLIST.find(tag);

        String param = entry.value(TagModule.STYLE_PLAYLIST_NC);
        if (StringUtil.notEmpty(param)) {
            Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
            String playlistInfoBody = SdkCommon.ncRequest(Method.POST, STYLE_PLAYLIST_NC_API,
                            String.format("{\"tagId\":\"%s\",\"cursor\":%s,\"size\":%s,\"sort\":0}", param, (page - 1) * limit, limit), options)
                    .executeAsStr();
            JSONObject playlistInfoJson = JSONObject.parseObject(playlistInfoBody);
            JSONObject data = playlistInfoJson.getJSONObject("data");
            JSONArray playlistArray = data.getJSONArray("playlist");
            t = data.getJSONObject("page").getIntValue("total");
            for (int i = 0, len = playlistArray.size(); i < len; i++) {
                JSONObject playlistJson = playlistArray.getJSONObject(i);

                String playlistId = playlistJson.getString("id");
                String playlistName = playlistJson.getString("name");
                String creator = playlistJson.getString("userName");
                String creatorId = playlistJson.getString("userId");
                Long playCount = playlistJson.getLong("playCount");
                Integer trackCount = playlistJson.getIntValue("songCount");
                String coverImgThumbUrl = playlistJson.getString("cover");

                NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
                playlistInfo.setId(playlistId);
                playlistInfo.setName(playlistName);
                playlistInfo.setCreator(creator);
                playlistInfo.setCreatorId(creatorId);
                playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                playlistInfo.setPlayCount(playCount);
                playlistInfo.setTrackCount(trackCount);
                SdkTasks.loadImage(playlistInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    playlistInfo.setCoverImgThumb(coverImgThumb);
                });

                r.add(playlistInfo);
            }
        }
        return new CommonResult<>(r, t);
    }
}
