package net.doge.sdk.service.rank.info;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.service.rank.info.impl.*;
import net.doge.sdk.util.SdkUtil;

public class RankInfoReq {
    private static final class Holder {
        static final RankInfoReq INSTANCE = new RankInfoReq();
    }

    private RankInfoReq() {
    }

    public static RankInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据榜单 id 预加载榜单信息(包括封面图)
     */
    public void preloadRankInfo(NetRankInfo rankInfo) {
        // 信息完整直接跳过
        if (rankInfo.isIntegrated()) return;
        SdkTasks.loadImage(() -> rankInfo.setCoverImgThumb(SdkUtil.extractCover(rankInfo.getCoverImgUrl())));
    }

    /**
     * 根据榜单 id 补全榜单信息(包括封面图)
     */
    public void fillRankInfo(NetRankInfo rankInfo) {
        // 信息完整直接跳过
        if (rankInfo.isIntegrated()) return;
        int source = rankInfo.getSource();
        switch (source) {
            case NetResourceSource.QQ:
                QqRankInfoReq.getInstance().fillRankInfo(rankInfo);
                break;
            case NetResourceSource.MG:
                MgRankInfoReq.getInstance().fillRankInfo(rankInfo);
                break;
            case NetResourceSource.ME:
                MeRankInfoReq.getInstance().fillRankInfo(rankInfo);
                break;
            default:
                SdkTasks.loadImage(() -> rankInfo.setCoverImg(SdkUtil.getImageFromUrl(rankInfo.getCoverImgUrl())));
                break;
        }
    }

    /**
     * 根据榜单 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInRank(String id, int source, int page, int limit) {
        switch (source) {
            case NetResourceSource.NC:
                return NcRankInfoReq.getInstance().getMusicInfoInRank(id, source, page, limit);
            case NetResourceSource.KG:
                return KgRankInfoReq.getInstance().getMusicInfoInRank(id, page, limit);
            case NetResourceSource.QQ:
                return QqRankInfoReq.getInstance().getMusicInfoInRank(id, page, limit);
            case NetResourceSource.KW:
                return KwRankInfoReq.getInstance().getMusicInfoInRank(id, page, limit);
            case NetResourceSource.MG:
                return MgRankInfoReq.getInstance().getMusicInfoInRank(id, page, limit);
            case NetResourceSource.QI:
                return QiRankInfoReq.getInstance().getMusicInfoInRank(id, page, limit);
            case NetResourceSource.ME:
                return MeRankInfoReq.getInstance().getMusicInfoInRank(id, page, limit);
            case NetResourceSource.QS:
                return QsRankInfoReq.getInstance().getMusicInfoInRank(id, page, limit);
            default:
                return CommonResult.create();
        }
    }
}
