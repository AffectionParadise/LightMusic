package net.doge.sdk.service.mv.search.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.qq.QqSearchDevice;
import net.doge.sdk.provider.qq.QqSearchType;
import net.doge.sdk.util.SdkUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class QqMvSearchReq {
    private static final class Holder {
        static final QqMvSearchReq INSTANCE = new QqMvSearchReq();
    }

    private QqMvSearchReq() {
    }

    public static QqMvSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据关键词获取 MV
     */
    public CommonResult<NetMvInfo> searchMvs(String keyword, int page, int limit) {
        List<NetMvInfo> r = new ArrayList<>();
        int t;

        String mvInfoBody = SdkCommon.qqSearchRequest(QqSearchDevice.PC, QqSearchType.MV, keyword, page, limit)
                .executeAsStr();
        JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
        JSONObject data = mvInfoJson.getJSONObject("req").getJSONObject("data");
        t = data.getJSONObject("meta").getIntValue("sum");
        JSONArray mvArray = data.getJSONObject("body").getJSONObject("mv").getJSONArray("list");
        for (int i = 0, len = mvArray.size(); i < len; i++) {
            JSONObject mvJson = mvArray.getJSONObject(i);

            String mvId = mvJson.getString("v_id");
            String mvName = mvJson.getString("mv_name").trim();
            ArtistCredits mvJsonCredits = SdkUtil.parseArtists(mvJson);
            String artistName = mvJsonCredits.names;
            String creatorId = mvJsonCredits.ids;
            Long playCount = mvJson.getLong("play_count");
            Double duration = mvJson.getDouble("duration");
            String pubTime = mvJson.getString("publish_date");
            String coverImgUrl = mvJson.getString("mv_pic_url").replaceFirst("http:", "https:");

            NetMvInfo mvInfo = new NetMvInfo();
            mvInfo.setSource(NetResourceSource.QQ);
            mvInfo.setId(mvId);
            mvInfo.setName(mvName);
            mvInfo.setArtist(artistName);
            mvInfo.setCreatorId(creatorId);
            mvInfo.setPlayCount(playCount);
            mvInfo.setDuration(duration);
            mvInfo.setPubTime(pubTime);
            mvInfo.setCoverImgUrl(coverImgUrl);
            SdkTasks.loadImage(mvInfo, () -> {
                BufferedImage coverImgThumb = SdkUtil.extractMvCover(coverImgUrl);
                mvInfo.setCoverImgThumb(coverImgThumb);
            });

            r.add(mvInfo);
        }

//        String mvInfoBody = SdkCommon.qqSearchRequest(QqSearchDevice.MOBILE, QqSearchType.MV, keyword, page, limit)
//                .executeAsStr();
//        JSONObject mvInfoJson = JSONObject.parseObject(mvInfoBody);
//        JSONObject data = mvInfoJson.getJSONObject("req").getJSONObject("data");
//        t = data.getJSONObject("meta").getIntValue("sum");
//        JSONArray mvArray = data.getJSONObject("body").getJSONArray("item_mv");
//        for (int i = 0, len = mvArray.size(); i < len; i++) {
//            JSONObject mvJson = mvArray.getJSONObject(i);
//
//            String mvId = mvJson.getString("vid");
//            String mvName = mvJson.getString("mvname").trim();
//            String artistName = mvJson.getString("singername");
//            String creatorId = mvJson.getString("singermid");
//            Long playCount = mvJson.getLong("play_count");
//            Double duration = mvJson.getDouble("duration");
//            String pubTime = mvJson.getString("publish_date");
//            String coverImgUrl = mvJson.getString("pic").replaceFirst("http:", "https:");
//
//            NetMvInfo mvInfo = new NetMvInfo();
//            mvInfo.setSource(NetResourceSource.QQ);
//            mvInfo.setId(mvId);
//            mvInfo.setName(mvName);
//            mvInfo.setArtist(artistName);
//            mvInfo.setCreatorId(creatorId);
//            mvInfo.setPlayCount(playCount);
//            mvInfo.setDuration(duration);
//            mvInfo.setPubTime(pubTime);
//            mvInfo.setCoverImgUrl(coverImgUrl);
//            SdkTasks.loadImage(() -> {
//                BufferedImage coverImgThumb = SdkUtil.extractMvCover(coverImgUrl);
//                mvInfo.setCoverImgThumb(coverImgThumb);
//            });
//
//            r.add(mvInfo);
//        }

        return new CommonResult<>(r, t);
    }
}
