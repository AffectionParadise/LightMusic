package net.doge.sdk.service.mv.info.impl.mvinfo;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMvInfo;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.time.TimeUtil;

import java.awt.image.BufferedImage;

public class QqMvInfoReq {
    private static final class Holder {
        static final QqMvInfoReq INSTANCE = new QqMvInfoReq();
    }

    private QqMvInfoReq() {
    }

    public static QqMvInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据 MV id 补全 MV 基本信息
     */
    public void fillMvDetail(NetMvInfo mvInfo) {
        String mvId = mvInfo.getId();
        String mvBody = HttpRequest.post(SdkCommon.MAIN_QQ_API)
                .jsonBody(String.format("{\"comm\":{\"ct\":24,\"cv\":4747474},\"mvinfo\":{\"module\":\"video.VideoDataServer\"," +
                        "\"method\":\"get_video_info_batch\",\"param\":{\"vidlist\":[\"%s\"],\"required\":[\"vid\",\"type\",\"sid\"," +
                        "\"cover_pic\",\"duration\",\"singers\",\"video_switch\",\"msg\",\"name\",\"desc\",\"playcnt\",\"pubdate\"," +
                        "\"isfav\",\"gmid\"]}},\"other\":{\"module\":\"video.VideoLogicServer\",\"method\":\"rec_video_byvid\"," +
                        "\"param\":{\"vid\":\"%s\",\"required\":[\"vid\",\"type\",\"sid\",\"cover_pic\",\"duration\",\"singers\"," +
                        "\"video_switch\",\"msg\",\"name\",\"desc\",\"playcnt\",\"pubdate\",\"isfav\",\"gmid\",\"uploader_headurl\"," +
                        "\"uploader_nick\",\"uploader_encuin\",\"uploader_uin\",\"uploader_hasfollow\",\"uploader_follower_num\"],\"support\":1}}}", mvId, mvId))
                .executeAsStr();
        JSONObject mvJson = JSONObject.parseObject(mvBody);
        JSONObject data = mvJson.getJSONObject("mvinfo").getJSONObject("data").getJSONObject(mvId);

        String name = data.getString("name");
        ArtistCredits dataCredits = SdkUtil.parseArtists(data);
        String artist = dataCredits.names;
        String creatorId = dataCredits.ids;
        Long playCount = data.getLong("playcnt");
        Double duration = data.getDouble("duration");
        String pubTime = TimeUtil.msToDate(data.getLong("pubdate") * 1000);
        String coverImgUrl = data.getString("cover_pic");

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
