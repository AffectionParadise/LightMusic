package net.doge.sdk.service.mv.info;

import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.source.MediaRequest;
import net.doge.catalog.source.NetResourceSource;
import net.doge.platform.Format;
import net.doge.playback.VideoQuality;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.service.mv.info.impl.mvinfo.KgMvInfoReq;
import net.doge.sdk.service.mv.info.impl.mvinfo.KwMvInfoReq;
import net.doge.sdk.service.mv.info.impl.mvinfo.NcMvInfoReq;
import net.doge.sdk.service.mv.info.impl.mvinfo.QqMvInfoReq;
import net.doge.sdk.util.SdkUtil;

public class MvInfoReq {
    private static final class Holder {
        static final MvInfoReq INSTANCE = new MvInfoReq();
    }

    private MvInfoReq() {
    }

    public static MvInfoReq getInstance() {
        return Holder.INSTANCE;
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
        fillMvInfo(mvInfo, VideoQuality.request(forDownload));
    }

    public void fillMvInfo(NetMvInfo mvInfo, MediaRequest request) {
        boolean forDownload = request.download();
        if (forDownload) {
            // 信息完整直接跳过
            if (mvInfo.hasDownUrl() && mvInfo.isDownQualityMatch(request.quality)) return;
            String url = MvUrlReq.getInstance().fetchMvUrl(mvInfo, request.quality);
            mvInfo.setDownUrl(url);
            if (url == null || url.isEmpty()) return;
            if (url.contains(".mp4")) mvInfo.setDownFormat(Format.MP4);
            else if (url.contains(".flv")) mvInfo.setDownFormat(Format.FLV);
            // 更新画质
            mvInfo.setDownQuality(request.quality);
        } else {
            // 信息完整直接跳过
            if (mvInfo.isIntegrated() && mvInfo.isPlayQualityMatch(request.quality)) return;
            String url = MvUrlReq.getInstance().fetchMvUrl(mvInfo, request.quality);
            mvInfo.setPlayUrl(url);
            if (url == null || url.isEmpty()) return;
            if (url.contains(".mp4")) mvInfo.setPlayFormat(Format.MP4);
            else if (url.contains(".flv")) mvInfo.setPlayFormat(Format.FLV);
            // 更新画质
            mvInfo.setPlayQuality(request.quality);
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
