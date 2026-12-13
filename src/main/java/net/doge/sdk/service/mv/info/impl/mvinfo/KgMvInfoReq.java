package net.doge.sdk.service.mv.info.impl.mvinfo;

import com.alibaba.fastjson2.JSONObject;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMvInfo;
import net.doge.sdk.util.SdkUtil;
import net.doge.infra.http.HttpRequest;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

public class KgMvInfoReq {
    private static final class Holder {
        static final KgMvInfoReq INSTANCE = new KgMvInfoReq();
    }

    private KgMvInfoReq() {
    }

    public static KgMvInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // MV 信息 API (酷狗)
    private final String MV_DETAIL_KG_API = "http://mobilecdnbj.kugou.com/api/v3/mv/detail";

    /**
     * 根据 MV id 补全 MV 基本信息
     */
    public void fillMvDetail(NetMvInfo mvInfo) {
        String mvId = mvInfo.getId();
        Map<String, Object> params = new HashMap<>();
        params.put("area_code", 1);
        params.put("plat", 0);
        params.put("mvhash", mvId);
        String mvBody = HttpRequest.get(MV_DETAIL_KG_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject mvJson = JSONObject.parseObject(mvBody);
        JSONObject data = mvJson.getJSONObject("data");
        JSONObject info = data.getJSONObject("info");
        String[] parts = info.getString("filename").split(" - ", 2);
        String name = parts[parts.length - 1];
        ArtistCredits credits = SdkUtil.parseArtists(info).supplement(SdkUtil.parseArtists(data))
                .supplement(SdkUtil.parseArtists(mvJson));
        String artist = credits.names.isEmpty() && parts.length == 2 ? parts[0] : credits.names;
        String creatorId = credits.ids;
        Long playCount = info.getLong("history_heat");
        Double duration = info.getDouble("mv_timelength") / 1000;
        String pubTime = info.getString("update");
        String coverImgUrl = info.getString("imgurl").replace("/{size}", "");

        mvInfo.setName(name);
        mvInfo.setArtist(artist);
        mvInfo.setCreatorId(creatorId);
        mvInfo.setPlayCount(playCount);
        mvInfo.setDuration(duration);
        mvInfo.setPubTime(pubTime);
        mvInfo.setCoverImgUrl(coverImgUrl);

        SdkTasks.loadImage(() -> {
            BufferedImage coverImgThumb = SdkUtil.extractMvCover(coverImgUrl);
            mvInfo.setCoverImgThumb(coverImgThumb);
        });
    }
}
