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

public class MgHotRadioReq {
    private static final class Holder {
        static final MgHotRadioReq INSTANCE = new MgHotRadioReq();
    }

    private MgHotRadioReq() {
    }

    public static MgHotRadioReq getInstance() {
        return Holder.INSTANCE;
    }

    // 分类电台 API (咪咕)
    private final String CAT_RADIO_MG_API = "https://app.c.nf.migu.cn/pc/bmw/music-radio/category/list/v1.0";

    /**
     * 分类电台
     */
    public CommonResult<NetRadioInfo> getCatRadios(String tag, int page, int limit) {
        List<NetRadioInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.RADIO.find(tag);

        String param = entry.value(TagModule.CAT_RADIO_MG);
        if (StringUtil.notEmpty(param)) {
            Map<String, Object> params = new HashMap<>();
            params.put("recommendStatus", 1);
            String radioInfoBody = HttpRequest.get(CAT_RADIO_MG_API)
                    .queryParams(params)
                    .executeAsStr();
            JSONObject radioInfoJson = JSONObject.parseObject(radioInfoBody);
            JSONObject data = radioInfoJson.getJSONObject("data");
            JSONArray radioArray = data.getJSONArray(param);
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
        }
        return new CommonResult<>(r, t);
    }
}
