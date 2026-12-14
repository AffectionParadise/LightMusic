package net.doge.sdk.service.radio.rcmd.impl.newradio;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class QqNewRadioReq {
    private static final class Holder {
        static final QqNewRadioReq INSTANCE = new QqNewRadioReq();
    }

    private QqNewRadioReq() {
    }

    public static QqNewRadioReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 推荐电台
     */
    public CommonResult<NetRadioInfo> getRecommendRadios(int page, int limit) {
        List<NetRadioInfo> r = new ArrayList<>();
        int t = 0;

        String radioInfoBody = HttpRequest.post(SdkCommon.MAIN_QQ_API)
                .jsonBody("{\"songlist\":{\"module\":\"mb_track_radio_svr\",\"method\":\"get_radio_track\"," +
                        "\"param\":{\"id\":99,\"firstplay\":1,\"num\":15}},\"radiolist\":{\"module\":\"pf.radiosvr\"," +
                        "\"method\":\"GetRadiolist\",\"param\":{\"ct\":\"24\"}},\"comm\":{\"ct\":24,\"cv\":0}}")
                .executeAsStr();
        JSONObject radioInfoJson = JSONObject.parseObject(radioInfoBody);
        JSONObject data = radioInfoJson.getJSONObject("radiolist").getJSONObject("data");
        JSONArray radioList = data.getJSONArray("radio_list");
        for (int i = 0, len = radioList.size(); i < len; i++) {
            JSONArray radioArray = radioList.getJSONObject(i).getJSONArray("list");
            for (int j = 0, l = radioArray.size(); j < l; j++, t++) {
                if (t >= (page - 1) * limit && t < page * limit) {
                    JSONObject radioJson = radioArray.getJSONObject(j);

                    String radioId = radioJson.getString("id");
                    String radioName = radioJson.getString("title");
                    String coverImgUrl = radioJson.getString("pic_url");
                    String coverImgThumbUrl = coverImgUrl;
                    Long playCount = radioJson.getLong("listenNum");

                    NetRadioInfo radioInfo = new NetRadioInfo();
                    radioInfo.setSource(NetResourceSource.QQ);
                    radioInfo.setId(radioId);
                    radioInfo.setName(radioName);
                    radioInfo.setPlayCount(playCount);
                    // QQ 需要提前写入电台图片 url，电台信息接口不提供！
                    radioInfo.setCoverImgUrl(coverImgUrl);
                    radioInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                    SdkTasks.loadImage(radioInfo, () -> {
                        BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                        radioInfo.setCoverImgThumb(coverImgThumb);
                    });

                    r.add(radioInfo);
                }
            }
        }
        return new CommonResult<>(r, t);
    }
}
