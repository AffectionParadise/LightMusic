package net.doge.sdk.service.mv.info;

import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.source.NetResourceSource;
import net.doge.playback.VideoQuality;
import net.doge.sdk.service.mv.info.impl.mvurl.*;

public class MvUrlReq {
    private static final class Holder {
        static final MvUrlReq INSTANCE = new MvUrlReq();
    }

    private MvUrlReq() {
    }

    public static MvUrlReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据 MV id 获取 MV 视频链接
     */
    public String fetchMvUrl(NetMvInfo mvInfo, boolean forDownload) {
        return fetchMvUrl(mvInfo, VideoQuality.request(forDownload).quality);
    }

    public String fetchMvUrl(NetMvInfo mvInfo, int requestedQuality) {
        int source = mvInfo.getSource();
        switch (source) {
            case NetResourceSource.NC:
                return NcMvUrlReq.getInstance().fetchMvUrl(mvInfo, requestedQuality);
            case NetResourceSource.KG:
                return KgMvUrlReq.getInstance().fetchMvUrl(mvInfo, requestedQuality);
            case NetResourceSource.QQ:
                return QqMvUrlReq.getInstance().fetchMvUrl(mvInfo, requestedQuality);
            case NetResourceSource.KW:
                return KwMvUrlReq.getInstance().fetchMvUrl(mvInfo);
            case NetResourceSource.QI:
                return QiMvUrlReq.getInstance().fetchMvUrl(mvInfo, requestedQuality);
            case NetResourceSource.FS:
                return FsMvUrlReq.getInstance().fetchMvUrl(mvInfo, requestedQuality);
            case NetResourceSource.HK:
                return HkMvUrlReq.getInstance().fetchMvUrl(mvInfo, requestedQuality);
            case NetResourceSource.BI:
                return BiMvUrlReq.getInstance().fetchMvUrl(mvInfo, requestedQuality);
            case NetResourceSource.YY:
                return YyMvUrlReq.getInstance().fetchMvUrl(mvInfo, requestedQuality);
            case NetResourceSource.FA:
                return FaMvUrlReq.getInstance().fetchMvUrl(mvInfo);
            case NetResourceSource.LZ:
                return LzMvUrlReq.getInstance().fetchMvUrl(mvInfo);
            default:
                return "";
        }
    }
}
