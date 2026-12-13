package net.doge.sdk.service.music.info.impl.musicurl;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.playback.AudioQuality;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.provider.fs.FsReqOptEnum;
import net.doge.sdk.provider.fs.FsReqOptsBuilder;
import net.doge.util.core.text.StringUtil;

import java.util.Map;
import java.util.TreeMap;

public class FsMusicUrlReq {
    private static final class Holder {
        static final FsMusicUrlReq INSTANCE = new FsMusicUrlReq();
    }

    private FsMusicUrlReq() {
    }

    public static FsMusicUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    // 歌曲 URL 获取 API (5sing)
    private final String SONG_URL_FS_API = "http://service.5sing.kugou.com/song/getsongurl";

    /**
     * 根据歌曲 id 获取歌曲地址
     */
    public String fetchMusicUrl(NetMusicInfo musicInfo, boolean forDownload) {
        return fetchMusicUrl(musicInfo, forDownload ? AudioQuality.downQuality : AudioQuality.preferredPlaybackQuality());
    }

    public String fetchMusicUrl(NetMusicInfo musicInfo, int requestedQuality) {
        String id = musicInfo.getId();
        String[] sp = id.split("_");
        Map<String, Object> params = new TreeMap<>();
        params.put("songtype", sp[0]);
        params.put("songid", sp[1]);
        params.put("version", "6.6.72");
        Map<FsReqOptEnum, Object> options = FsReqOptsBuilder.get(SONG_URL_FS_API);
        String songBody = SdkCommon.fsRequest(params, null, options)
                .executeAsStr();
        JSONObject data = JSONObject.parseObject(songBody).getJSONObject("data");
        int quality = requestedQuality;
        String url = quality >= AudioQuality.SUPER ? data.getString("squrl") : "";
        if (StringUtil.isEmpty(url)) url = quality >= AudioQuality.HIGH ? data.getString("hqurl") : "";
        if (StringUtil.isEmpty(url)) url = data.getString("lqurl");
        return url;
    }
}
