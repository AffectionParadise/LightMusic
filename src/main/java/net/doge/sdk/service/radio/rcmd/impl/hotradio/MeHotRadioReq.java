package net.doge.sdk.service.radio.rcmd.impl.hotradio;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.StringUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MeHotRadioReq {
    private static final class Holder {
        static final MeHotRadioReq INSTANCE = new MeHotRadioReq();
    }

    private MeHotRadioReq() {
    }

    public static MeHotRadioReq getInstance() {
        return Holder.INSTANCE;
    }

    // 周榜电台 API (猫耳)
    private final String WEEK_RADIO_ME_API = "https://www.missevan.com/reward/drama-reward-rank";
    // 月榜电台 API (猫耳)
    private final String MONTH_RADIO_ME_API = "https://www.missevan.com/reward/drama-reward-rank";
    // 总榜电台 API (猫耳)
    private final String ALL_TIME_RADIO_ME_API = "https://www.missevan.com/reward/drama-reward-rank";
    // 广播剧分类电台 API (猫耳)
    private final String CAT_RADIO_ME_API = "https://www.missevan.com/dramaapi/filter";

    /**
     * 周榜
     */
    public CommonResult<NetRadioInfo> getWeekRadios(int page, int limit) {
        List<NetRadioInfo> r = new ArrayList<>();
        int t;

        Map<String, Object> params = new HashMap<>();
        params.put("period", 1);
        params.put("page", page);
        params.put("page_size", limit);
        String radioInfoBody = HttpRequest.get(WEEK_RADIO_ME_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject radioInfoJson = JSONObject.parseObject(radioInfoBody);
        JSONObject data = radioInfoJson.getJSONObject("info").getJSONObject("ranks");
        JSONArray radioArray = data.getJSONArray("Datas");
        t = data.getJSONObject("pagination").getIntValue("count");
        for (int i = 0, len = radioArray.size(); i < len; i++) {
            JSONObject radioJson = radioArray.getJSONObject(i);

            String radioId = radioJson.getString("id");
            String radioName = radioJson.getString("name");
            String dj = radioJson.getString("author");
            String coverImgThumbUrl = radioJson.getString("cover");
            String description = radioJson.getString("abstract");

            NetRadioInfo radioInfo = new NetRadioInfo();
            radioInfo.setSource(NetResourceSource.ME);
            radioInfo.setId(radioId);
            radioInfo.setName(radioName);
            radioInfo.setDj(dj);
            radioInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            radioInfo.setDescription(description);
            SdkTasks.loadImage(radioInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                radioInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(radioInfo);
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 月榜
     */
    public CommonResult<NetRadioInfo> getMonthRadios(int page, int limit) {
        List<NetRadioInfo> r = new ArrayList<>();
        int t;

        Map<String, Object> params = new HashMap<>();
        params.put("period", 2);
        params.put("page", page);
        params.put("page_size", limit);
        String radioInfoBody = HttpRequest.get(MONTH_RADIO_ME_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject radioInfoJson = JSONObject.parseObject(radioInfoBody);
        JSONObject data = radioInfoJson.getJSONObject("info").getJSONObject("ranks");
        JSONArray radioArray = data.getJSONArray("Datas");
        t = data.getJSONObject("pagination").getIntValue("count");
        for (int i = 0, len = radioArray.size(); i < len; i++) {
            JSONObject radioJson = radioArray.getJSONObject(i);

            String radioId = radioJson.getString("id");
            String radioName = radioJson.getString("name");
            String dj = radioJson.getString("author");
            String coverImgThumbUrl = radioJson.getString("cover");
            String description = radioJson.getString("abstract");

            NetRadioInfo radioInfo = new NetRadioInfo();
            radioInfo.setSource(NetResourceSource.ME);
            radioInfo.setId(radioId);
            radioInfo.setName(radioName);
            radioInfo.setDj(dj);
            radioInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            radioInfo.setDescription(description);
            SdkTasks.loadImage(radioInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                radioInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(radioInfo);
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 总榜
     */
    public CommonResult<NetRadioInfo> getAllTimeRadios(int page, int limit) {
        List<NetRadioInfo> r = new ArrayList<>();
        int t;

        Map<String, Object> params = new HashMap<>();
        params.put("period", 3);
        params.put("page", page);
        params.put("page_size", limit);
        String radioInfoBody = HttpRequest.get(ALL_TIME_RADIO_ME_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject radioInfoJson = JSONObject.parseObject(radioInfoBody);
        JSONObject data = radioInfoJson.getJSONObject("info").getJSONObject("ranks");
        JSONArray radioArray = data.getJSONArray("Datas");
        t = data.getJSONObject("pagination").getIntValue("count");
        for (int i = 0, len = radioArray.size(); i < len; i++) {
            JSONObject radioJson = radioArray.getJSONObject(i);

            String radioId = radioJson.getString("id");
            String radioName = radioJson.getString("name");
            String dj = radioJson.getString("author");
            String coverImgThumbUrl = radioJson.getString("cover");
            String description = radioJson.getString("abstract");

            NetRadioInfo radioInfo = new NetRadioInfo();
            radioInfo.setSource(NetResourceSource.ME);
            radioInfo.setId(radioId);
            radioInfo.setName(radioName);
            radioInfo.setDj(dj);
            radioInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            radioInfo.setDescription(description);
            SdkTasks.loadImage(radioInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                radioInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(radioInfo);
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 广播剧分类
     */
    public CommonResult<NetRadioInfo> getCatRadios(String tag, int page, int limit) {
        List<NetRadioInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.RADIO.find(tag);

        String param = entry.value(TagModule.CAT_RADIO_ME);
        if (StringUtil.notEmpty(param)) {
            String[] sp = param.split(" ");
            Map<String, Object> params = new HashMap<>();
            params.put("filters", String.format("%s_0_%s_%s_0", sp[2], sp[0], sp[1]));
            params.put("page", page);
            params.put("order", 1);
            params.put("page_size", limit);
            String radioInfoBody = HttpRequest.get(CAT_RADIO_ME_API)
                    .queryParams(params)
                    .executeAsStr();
            JSONObject radioInfoJson = JSONObject.parseObject(radioInfoBody);
            JSONObject data = radioInfoJson.getJSONObject("info");
            JSONArray radioArray = data.getJSONArray("Datas");
            t = data.getJSONObject("pagination").getIntValue("count");
            for (int i = 0, len = radioArray.size(); i < len; i++) {
                JSONObject radioJson = radioArray.getJSONObject(i);

                String radioId = radioJson.getString("id");
                String radioName = radioJson.getString("name");
                String category = radioJson.getString("type_name");
                String coverImgThumbUrl = radioJson.getString("cover");

                NetRadioInfo radioInfo = new NetRadioInfo();
                radioInfo.setSource(NetResourceSource.ME);
                radioInfo.setId(radioId);
                radioInfo.setName(radioName);
                radioInfo.setCategory(category);
                radioInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                SdkTasks.loadImage(radioInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    radioInfo.setCoverImgThumb(coverImgThumb);
                });

                r.add(radioInfo);
            }
        }
        return new CommonResult<>(r, t);
    }
}
