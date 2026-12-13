package net.doge.sdk.service.radio.menu;

import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.service.radio.menu.impl.DbRadioMenuReq;
import net.doge.sdk.service.radio.menu.impl.MeRadioMenuReq;
import net.doge.sdk.service.radio.menu.impl.NcRadioMenuReq;

public class RadioMenuReq {
    private static final class Holder {
        static final RadioMenuReq INSTANCE = new RadioMenuReq();
    }

    private RadioMenuReq() {
    }

    public static RadioMenuReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 获取电台订阅者
     *
     * @return
     */
    public CommonResult<NetUserInfo> getRadioSubscribers(NetRadioInfo radioInfo, int page, int limit) {
        int source = radioInfo.getSource();
        switch (source) {
            case NetResourceSource.NC:
                return NcRadioMenuReq.getInstance().getRadioSubscribers(radioInfo, page, limit);
            default:
                return CommonResult.create();
        }
    }

    /**
     * 获取相似电台
     *
     * @return
     */
    public CommonResult<NetRadioInfo> getSimilarRadios(NetRadioInfo radioInfo) {
        int source = radioInfo.getSource();
        switch (source) {
            case NetResourceSource.ME:
                return MeRadioMenuReq.getInstance().getSimilarRadios(radioInfo);
            case NetResourceSource.DB:
                return DbRadioMenuReq.getInstance().getSimilarRadios(radioInfo);
            default:
                return CommonResult.create();
        }
    }

    /**
     * 获取电台演职员
     *
     * @return
     */
    public CommonResult<NetArtistInfo> getRadioArtists(NetRadioInfo radioInfo) {
        int source = radioInfo.getSource();
        switch (source) {
            case NetResourceSource.ME:
                return MeRadioMenuReq.getInstance().getRadioArtists(radioInfo);
            case NetResourceSource.DB:
                return DbRadioMenuReq.getInstance().getRadioArtists(radioInfo);
            default:
                return CommonResult.create();
        }
    }
}
