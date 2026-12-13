package net.doge.sdk.service.sheet;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetSheetInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.service.sheet.impl.NcSheetReq;

public class SheetReq {
    private static final class Holder {
        static final SheetReq INSTANCE = new SheetReq();
    }

    private SheetReq() {
    }

    public static SheetReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 获取歌曲乐谱
     */
    public CommonResult<NetSheetInfo> getSheets(NetMusicInfo musicInfo) {
        int source = musicInfo.getSource();
        switch (source) {
            case NetResourceSource.NC:
                return NcSheetReq.getInstance().getSheets(musicInfo);
            default:
                return CommonResult.create();
        }
    }

    /**
     * 获取乐谱图片链接
     */
    public CommonResult<String> getSheetImgUrls(NetSheetInfo sheetInfo) {
        int source = sheetInfo.getSource();
        switch (source) {
            case NetResourceSource.NC:
                return NcSheetReq.getInstance().getSheetImgUrls(sheetInfo);
            default:
                return CommonResult.create();
        }
    }
}
