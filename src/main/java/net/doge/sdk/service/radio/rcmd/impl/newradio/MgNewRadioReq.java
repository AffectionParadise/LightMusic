package net.doge.sdk.service.radio.rcmd.impl.newradio;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MgNewRadioReq {
    private static final class Holder {
        static final MgNewRadioReq INSTANCE = new MgNewRadioReq();
    }

    private MgNewRadioReq() {
    }

    public static MgNewRadioReq getInstance() {
        return Holder.INSTANCE;
    }

    // 时序电台 API (咪咕)
    private final String TIMING_RADIO_MG_API = "https://app.c.nf.migu.cn/pc/bmw/page-data/music-radio/v1.0";

    /**
     * 时序电台
     */
    public CommonResult<NetRadioInfo> getTimingRadios(int page, int limit) {
        List<NetRadioInfo> r = new ArrayList<>();
        int t;

        Map<String, Object> params = new HashMap<>();
        params.put("templateVersion", 1);
        String radioInfoBody = HttpRequest.get(TIMING_RADIO_MG_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject radioInfoJson = JSONObject.parseObject(radioInfoBody);
        JSONObject data = radioInfoJson.getJSONObject("data");
        JSONArray contents = data.getJSONArray("contents");
        JSONArray radioArray = JsonUtil.findObject(contents, "title", "时序电台").getJSONArray("contents");
        t = radioArray.size();
        for (int i = (page - 1) * limit, len = Math.min(radioArray.size(), page * limit); i < len; i++) {
            JSONObject radioJson = radioArray.getJSONObject(i);

            String radioId = radioJson.getString("resId");
            String radioName = radioJson.getString("txt");
            String coverImgThumbUrl = radioJson.getString("img");
            String coverImgUrl = coverImgThumbUrl;

            NetRadioInfo radioInfo = new NetRadioInfo();
            radioInfo.setSource(NetResourceSource.MG);
            radioInfo.setId(radioId);
            radioInfo.setName(radioName);
            // 咪咕无电台详情接口，提前写入封面图片 url
            radioInfo.setCoverImgUrl(coverImgUrl);
            radioInfo.setCoverImgThumbUrl(coverImgThumbUrl);
            SdkTasks.loadImage(radioInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                radioInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(radioInfo);
        }
        return new CommonResult<>(r, t);
    }
}
