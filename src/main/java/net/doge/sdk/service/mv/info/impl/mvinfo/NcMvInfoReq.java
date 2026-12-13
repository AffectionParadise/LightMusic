package net.doge.sdk.service.mv.info.impl.mvinfo;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMvInfo;
import net.doge.infra.http.constant.Method;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;
import net.doge.sdk.util.SdkUtil;

import java.awt.image.BufferedImage;
import java.util.Map;

public class NcMvInfoReq {
    private static final class Holder {
        static final NcMvInfoReq INSTANCE = new NcMvInfoReq();
    }

    private NcMvInfoReq() {
    }

    public static NcMvInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    // MV 信息 API (网易云)
    private final String MV_DETAIL_NC_API = "https://music.163.com/api/v1/mv/detail";

    /**
     * 根据 MV id 补全 MV 基本信息
     */
    public void fillMvDetail(NetMvInfo mvInfo) {
        String mvId = mvInfo.getId();
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String mvBody = SdkCommon.ncRequest(Method.POST, MV_DETAIL_NC_API, String.format("{\"id\":\"%s\"}", mvId), options)
                .executeAsStr();
        JSONObject mvJson = JSONObject.parseObject(mvBody);
        JSONObject data = mvJson.getJSONObject("data");
        String name = data.getString("name").trim();
        ArtistCredits dataCredits = SdkUtil.parseArtists(data);
        String artist = dataCredits.names;
        String creatorId = dataCredits.ids;
        Long playCount = data.getLong("playCount");
        Double duration = data.getDouble("duration") / 1000;
        String pubTime = data.getString("publishTime");
        String coverImgUrl = data.getString("cover");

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
