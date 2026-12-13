package net.doge.playback;

import net.doge.i18n.I18n;
import net.doge.catalog.source.MediaRequest;

/**
 * @author Doge
 * @description 画质
 * @date 2020/12/15
 */
public class VideoQuality {
    // 流畅
    public static final int FLUENT = 0;
    // 标清
    public static final int SD = 1;
    // 高清
    public static final int HD = 2;
    // 全高清
    public static final int FHD = 3;
    // 2K
    public static final int UHD = 4;

    // 当前画质
    public static int playQuality = FHD;
    public static volatile int downQuality = FHD;
    public static final String[] NAMES = I18n.options(() -> new String[]{
            I18n.getText("quality.video.fluent"),
            I18n.getText("quality.video.sd"),
            I18n.getText("quality.video.hd"),
            I18n.getText("quality.video.fhd"),
            I18n.getText("quality.video.uhd")
    });

    // 一次读取设置，避免异步请求在换源或重试期间改变目标质量。
    public static MediaRequest request(boolean download) {
        int quality = download ? downQuality : playQuality;
        int preferred = quality;
        return new MediaRequest(download ? MediaRequest.Purpose.DOWNLOAD : MediaRequest.Purpose.PLAYBACK, preferred, quality);
    }
}
