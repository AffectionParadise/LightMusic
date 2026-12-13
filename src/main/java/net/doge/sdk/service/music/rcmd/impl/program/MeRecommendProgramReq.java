package net.doge.sdk.service.music.rcmd.impl.program;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.media.DurationUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MeRecommendProgramReq {
    private static final class Holder {
        static final MeRecommendProgramReq INSTANCE = new MeRecommendProgramReq();
    }

    private MeRecommendProgramReq() {
    }

    public static MeRecommendProgramReq getInstance() {
        return Holder.INSTANCE;
    }

    // 推荐节目 API (猫耳)
    private final String REC_PROGRAM_ME_API = "https://www.missevan.com/site/homepage";
    // 探索节目 API (猫耳)
    private final String EXP_PROGRAM_ME_API = "https://www.missevan.com/explore/%s";
    // 首页分类节目 API (猫耳)
    private final String INDEX_CAT_PROGRAM_ME_API = "https://www.missevan.com/sound/m";
    // 首页分类节目 API (最新)(猫耳)
    private final String INDEX_CAT_NEW_PROGRAM_ME_API = "https://www.missevan.com/sound/m";

    /**
     * 推荐节目
     */
    public CommonResult<NetMusicInfo> getRecPrograms(int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t;

        String programInfoBody = HttpRequest.get(REC_PROGRAM_ME_API)
                .executeAsStr();
        JSONObject programInfoJson = JSONObject.parseObject(programInfoBody);
        JSONObject info = programInfoJson.getJSONObject("info");
        // 轮播图
        JSONArray programArray = info.getJSONArray("links");
        t = programArray.size();
        for (int i = (page - 1) * limit, len = Math.min(programArray.size(), page * limit); i < len; i++) {
            JSONObject programJson = programArray.getJSONObject(i);

            String id = RegexUtil.getGroup1("/sound/(\\d+)", programJson.getString("url"));
            if (id == null || id.isEmpty()) continue;
            String name = programJson.getString("title");
            String albumThumbUrl = TrackCover.first(programJson, "front_cover", "cover", "image", "pic");

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.ME);
            musicInfo.setId(id);
            musicInfo.setName(name);
            musicInfo.setAlbumThumbUrl(albumThumbUrl);

            r.add(musicInfo);
        }
        // 右侧节目
        programArray = info.getJSONObject("sounds").getJSONArray("day3");
        t = Math.max(t, programArray.size());
        for (int i = (page - 1) * limit, len = Math.min(programArray.size(), page * limit); i < len; i++) {
            JSONObject programJson = programArray.getJSONObject(i);

            String id = programJson.getString("id");
            String name = programJson.getString("soundstr");
            Double duration = programJson.getDouble("duration") / 1000;
            String albumThumbUrl = TrackCover.first(programJson, "front_cover", "cover", "image", "pic");

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.ME);
            musicInfo.setId(id);
            musicInfo.setName(name);
            musicInfo.setAlbumThumbUrl(albumThumbUrl);
            musicInfo.setDuration(duration);

            r.add(musicInfo);
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 探索节目(从网页解析，每页不超过 20 条)
     */
    public CommonResult<NetMusicInfo> getExpPrograms(String tag, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.PROGRAM.find(tag);

        String param = entry.value(TagModule.EXP_PROGRAM_ME);
        if (StringUtil.notEmpty(param)) {
            Map<String, Object> params = new HashMap<>();
            params.put("p", page);
            params.put("pagesize", Math.min(limit, 20));
            String programInfoBody = HttpRequest.get(String.format(EXP_PROGRAM_ME_API, param))
                    .queryParams(params)
                    .executeAsStr();
            Document doc = Jsoup.parse(programInfoBody);
            String ts = RegexUtil.getGroup1("p=(\\d+)", doc.select("li.last a").attr("href"));
            t = StringUtil.isEmpty(ts) ? limit : Integer.parseInt(ts) * limit;
            Elements boxes = doc.select(".video-box");
            for (int i = 0, size = boxes.size(); i < size; i++) {
                Element box = boxes.get(i);
                Elements a = box.select(".video-auther a");

                String id = box.attr("data-id");
                String name = box.select(".video-title").text();
                String artist = a.text();
                String artistId = a.attr("href").replaceFirst("/", "");
                Double duration = DurationUtil.chineseToSeconds(box.select("span.video-duration").get(1).text());
                String albumThumbUrl = TrackCover.url(box.select("img").attr("src"));

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.ME);
                musicInfo.setId(id);
                musicInfo.setName(name);
                musicInfo.setArtist(artist);
                musicInfo.setArtistId(artistId);
                musicInfo.setAlbumThumbUrl(albumThumbUrl);
                musicInfo.setDuration(duration);

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 首页分类节目(从网页解析，每页不超过 20 条)
     */
    public CommonResult<NetMusicInfo> getIndexCatPrograms(String tag, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.PROGRAM.find(tag);

        String param = entry.value(TagModule.INDEX_CAT_PROGRAM_ME);
        if (StringUtil.notEmpty(param)) {
            String programInfoBody = buildIndexCatProgramRequest(param, page, Math.min(limit, 20))
                    .executeAsStr();
            Document doc = Jsoup.parse(programInfoBody);
            String ts = RegexUtil.getGroup1("p=(\\d+)", doc.select("li.last a").attr("href"));
            t = StringUtil.isEmpty(ts) ? limit : Integer.parseInt(ts) * limit;
            Elements boxes = doc.select(".vw-subcatalog-contant.fc-leftcontent-block.floatleft a[target=_player]");
            for (int i = 0, size = boxes.size(); i < size; i++) {
                Element box = boxes.get(i);

                String id = box.attr("href").replaceFirst("/sound/", "");
                String name = box.attr("title");
                Double duration = DurationUtil.toSeconds(box.select(".vw-frontsound-time.fc-hoverheight").first().text().trim());
                String albumThumbUrl = TrackCover.url(box.select("img").attr("src"));

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.ME);
                musicInfo.setId(id);
                musicInfo.setName(name);
                musicInfo.setAlbumThumbUrl(albumThumbUrl);
                musicInfo.setDuration(duration);

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 首页分类节目(最新)(从网页解析，每页不超过 20 条)
     */
    public CommonResult<NetMusicInfo> getIndexCatNewPrograms(String tag, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.PROGRAM.find(tag);

        String param = entry.value(TagModule.INDEX_CAT_PROGRAM_ME);
        if (StringUtil.notEmpty(param)) {
            Map<String, Object> params = new HashMap<>();
            params.put("order", 0);
            params.put("id", param);
            params.put("p", page);
            params.put("pagesize", Math.min(limit, 20));
            String programInfoBody = HttpRequest.get(INDEX_CAT_NEW_PROGRAM_ME_API)
                    .queryParams(params)
                    .executeAsStr();
            Document doc = Jsoup.parse(programInfoBody);
            String ts = RegexUtil.getGroup1("p=(\\d+)", doc.select("li.last a").attr("href"));
            t = StringUtil.isEmpty(ts) ? limit : Integer.parseInt(ts) * limit;
            Elements boxes = doc.select(".vw-subcatalog-contant.fc-leftcontent-block.floatleft a[target=_player]");
            for (int i = 0, size = boxes.size(); i < size; i++) {
                Element box = boxes.get(i);

                String id = box.attr("href").replaceFirst("/sound/", "");
                String name = box.attr("title");
                Double duration = DurationUtil.toSeconds(box.select(".vw-frontsound-time.fc-hoverheight").first().text().trim());
                String albumThumbUrl = TrackCover.url(box.select("img").attr("src"));

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.ME);
                musicInfo.setId(id);
                musicInfo.setName(name);
                musicInfo.setAlbumThumbUrl(albumThumbUrl);
                musicInfo.setDuration(duration);

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 首页分类节目侧边榜单
     */
    public CommonResult<NetMusicInfo> getIndexCatProgramsRank(String tag, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.PROGRAM.find(tag);

        String param = entry.value(TagModule.INDEX_CAT_PROGRAM_ME);
        if (StringUtil.notEmpty(param)) {
            String programInfoBody = buildIndexCatProgramRequest(param, page, limit)
                    .executeAsStr();
            Document doc = Jsoup.parse(programInfoBody);
            Elements boxes = doc.select(".vw-weibo-title.floatleft a");
            boxes.addAll(doc.select(".vw-right-content.floatleft a"));
            t = boxes.size();
            for (int i = (page - 1) * limit, size = Math.min(page * limit, boxes.size()); i < size; i++) {
                Element box = boxes.get(i);

                String id = box.attr("href").replaceFirst("/sound/", "");
                String name = box.childNodeSize() > 1 ? box.select(".vw-rank-title.floatleft").text().trim() : box.text().trim();
                String albumThumbUrl = TrackCover.url(box.select("img").attr("src"));

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.ME);
                musicInfo.setId(id);
                musicInfo.setName(name);
                musicInfo.setAlbumThumbUrl(albumThumbUrl);

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    private HttpRequest buildIndexCatProgramRequest(String param, int page, int limit) {
        Map<String, Object> params = new HashMap<>();
        params.put("order", 1);
        params.put("id", param);
        params.put("p", page);
        params.put("pagesize", limit);
        return HttpRequest.get(INDEX_CAT_PROGRAM_ME_API)
                .queryParams(params);
    }
}
