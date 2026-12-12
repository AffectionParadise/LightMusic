package net.doge.sdk.service.mv.info;

import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.playback.VideoQuality;
import net.doge.platform.Format;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.model.NetMvInfo;
import net.doge.sdk.service.mv.info.impl.mvinfo.KgMvInfoReq;
import net.doge.sdk.service.mv.info.impl.mvinfo.KwMvInfoReq;
import net.doge.sdk.service.mv.info.impl.mvinfo.NcMvInfoReq;
import net.doge.sdk.service.mv.info.impl.mvinfo.QqMvInfoReq;
import net.doge.sdk.util.SdkUtil;

public class MvInfoReq {
    private static MvInfoReq instance;

    private MvInfoReq() {
    }

    public static MvInfoReq getInstance() {
        if (instance == null) instance = new MvInfoReq();
        return instance;
    }

    /**
     * 根据 MV id 预加载 MV 信息
     */
    public void preloadMvInfo(NetMvInfo mvInfo) {
        // 信息完整直接跳过
        if (mvInfo.isIntegrated()) return;
        SdkTasks.loadImage(() -> mvInfo.setCoverImgThumb(SdkUtil.extractMvCover(mvInfo.getCoverImgUrl())));
    }

    /**
     * 根据 MV id 补全 MV 信息(只包含 url)
     */
    public void fillMvInfo(NetMvInfo mvInfo, boolean forDownload) {
        if (forDownload) {
            // 信息完整直接跳过
            if (mvInfo.hasDownUrl() && mvInfo.isDownQualityMatch()) return;
            String url = MvUrlReq.getInstance().fetchMvUrl(mvInfo, true);
            mvInfo.setDownUrl(url);
            if (url.contains(".mp4")) mvInfo.setDownFormat(Format.MP4);
            else if (url.contains(".flv")) mvInfo.setDownFormat(Format.FLV);
            // 更新画质
            mvInfo.setDownQuality(VideoQuality.downQuality);
        } else {
            // 信息完整直接跳过
            if (mvInfo.isIntegrated() && mvInfo.isPlayQualityMatch()) return;
            String url = MvUrlReq.getInstance().fetchMvUrl(mvInfo, false);
            mvInfo.setPlayUrl(url);
            if (url.contains(".mp4")) mvInfo.setPlayFormat(Format.MP4);
            else if (url.contains(".flv")) mvInfo.setPlayFormat(Format.FLV);
            // 更新画质
            mvInfo.setPlayQuality(VideoQuality.playQuality);
        }
    }

    /**
     * 根据 MV id 补全 MV 基本信息
     */
    public void fillMvDetail(NetMvInfo mvInfo) {
        int source = mvInfo.getSource();
        switch (source) {
            case NetResourceSource.NC:
                NcMvInfoReq.getInstance().fillMvDetail(mvInfo);
                break;
            case NetResourceSource.KG:
                KgMvInfoReq.getInstance().fillMvDetail(mvInfo);
                break;
            case NetResourceSource.QQ:
                QqMvInfoReq.getInstance().fillMvDetail(mvInfo);
                break;
            case NetResourceSource.KW:
                KwMvInfoReq.getInstance().fillMvDetail(mvInfo);
                break;
        }
    }
}
