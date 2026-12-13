package net.doge.sdk.service.radio.info;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.service.radio.info.impl.*;
import net.doge.sdk.util.SdkUtil;

public class RadioInfoReq {
    private static final class Holder {
        static final RadioInfoReq INSTANCE = new RadioInfoReq();
    }

    private RadioInfoReq() {
    }

    public static RadioInfoReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 根据电台 id 预加载电台信息
     */
    public void preloadRadioInfo(NetRadioInfo radioInfo) {
        // 信息完整直接跳过
        if (radioInfo.isIntegrated()) return;
        SdkTasks.loadImage(() -> radioInfo.setCoverImgThumb(SdkUtil.extractCover(radioInfo.getCoverImgThumbUrl())));
    }

    /**
     * 根据电台 id 获取电台
     */
    public CommonResult<NetRadioInfo> getRadioInfo(int source, String id) {
        switch (source) {
            case NetResourceSource.NC:
                return NcRadioInfoReq.getInstance().getRadioInfo(id);
            case NetResourceSource.XM:
                return XmRadioInfoReq.getInstance().getRadioInfo(id);
            case NetResourceSource.ME:
                return MeRadioInfoReq.getInstance().getRadioInfo(id);
            default:
                return CommonResult.create();
        }
    }

    /**
     * 根据电台 id 补全电台信息(包括封面图、描述)
     */
    public void fillRadioInfo(NetRadioInfo radioInfo) {
        // 信息完整直接跳过
        if (radioInfo.isIntegrated()) return;
        int source = radioInfo.getSource();
        switch (source) {
            case NetResourceSource.NC:
                NcRadioInfoReq.getInstance().fillRadioInfo(radioInfo);
                break;
            case NetResourceSource.QQ:
                QqRadioInfoReq.getInstance().fillRadioInfo(radioInfo);
                break;
            case NetResourceSource.MG:
                MgRadioInfoReq.getInstance().fillRadioInfo(radioInfo);
                break;
            case NetResourceSource.XM:
                XmRadioInfoReq.getInstance().fillRadioInfo(radioInfo);
                break;
            case NetResourceSource.ME:
                MeRadioInfoReq.getInstance().fillRadioInfo(radioInfo);
                break;
            case NetResourceSource.DB:
                DbRadioInfoReq.getInstance().fillRadioInfo(radioInfo);
                break;
        }
    }

    /**
     * 根据电台 id 获取里面歌曲的 id 并获取每首歌曲粗略信息，分页，返回 NetMusicInfo
     */
    public CommonResult<NetMusicInfo> getMusicInfoInRadio(NetRadioInfo radioInfo, int sortType, int page, int limit) {
        int source = radioInfo.getSource();
        switch (source) {
            case NetResourceSource.NC:
                return NcRadioInfoReq.getInstance().getMusicInfoInRadio(radioInfo, page, limit);
            case NetResourceSource.QQ:
                return QqRadioInfoReq.getInstance().getMusicInfoInRadio(radioInfo, page, limit);
            case NetResourceSource.MG:
                return MgRadioInfoReq.getInstance().getMusicInfoInRadio(radioInfo, page, limit);
            case NetResourceSource.XM:
                return XmRadioInfoReq.getInstance().getMusicInfoInRadio(radioInfo, sortType, page, limit);
            case NetResourceSource.ME:
                return MeRadioInfoReq.getInstance().getMusicInfoInRadio(radioInfo, page, limit);
            default:
                return CommonResult.create();
        }
    }

    /**
     * 获取电台照片链接
     */
    public CommonResult<String> getRadioImgUrls(NetRadioInfo radioInfo, int page) {
        int source = radioInfo.getSource();
        switch (source) {
            case NetResourceSource.DB:
                return DbRadioInfoReq.getInstance().getRadioImgUrls(radioInfo, page);
            default:
                return CommonResult.create();
        }
    }

    /**
     * 获取电台海报链接
     */
    public CommonResult<String> getRadioPosterUrls(NetRadioInfo radioInfo, int page) {
        int source = radioInfo.getSource();
        switch (source) {
            case NetResourceSource.DB:
                return DbRadioInfoReq.getInstance().getRadioPosterUrls(radioInfo, page);
            default:
                return CommonResult.create();
        }
    }
}
