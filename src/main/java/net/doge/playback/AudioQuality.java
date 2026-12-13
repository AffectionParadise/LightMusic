package net.doge.playback;

import net.doge.catalog.source.MediaRequest;
import net.doge.i18n.I18n;

/**
 * @author Doge
 * @description 音质
 * @date 2020/12/15
 */
public class AudioQuality {
    // 普通
    public static final int STANDARD = 0;
    // 高
    public static final int HIGH = 1;
    // 超高
    public static final int SUPER = 2;
    // 无损
    public static final int LOSSLESS = 3;
    // Hi-Res
    public static final int HI_RES = 4;
    // 至臻全景声
    public static final int ATMOSPHERE = 5;
    // 至臻母带
    public static final int MASTER = 6;

    public static final String[] KEYS = {"standard", "high", "super", "lossless", "hires", "atmosphere", "master"};

    // 当前音质
    public static volatile int playQuality = SUPER;
    public static volatile boolean preferLossless;
    public static volatile int downQuality = SUPER;

    public static int preferredPlaybackQuality() {
        return preferLossless ? Math.max(playQuality, LOSSLESS) : playQuality;
    }

    public static final String[] NAMES = I18n.options(() -> new String[]{
            I18n.getText("quality.audio.standard"),
            I18n.getText("quality.audio.high"),
            I18n.getText("quality.audio.super"),
            I18n.getText("quality.audio.lossless"),
            I18n.getText("quality.audio.hires"),
            I18n.getText("quality.audio.atmosphere"),
            I18n.getText("quality.audio.master")
    });

    // Hi-Res
    public static final int HR = 0;
    // 无损
    public static final int SQ = 1;
    // 高
    public static final int HQ = 2;
    // 中
    public static final int MQ = 3;
    // 低
    public static final int LQ = 4;
    // 未知
    public static final int UNKNOWN = -1;

    public static final String[] QT_NAMES = I18n.options(() -> new String[]{
            I18n.getText("quality.badge.hr"),
            I18n.getText("quality.badge.sq"),
            I18n.getText("quality.badge.hq"),
            I18n.getText("quality.badge.mq"),
            I18n.getText("quality.badge.lq")
    });

    // 一次读取设置，避免异步请求在换源或重试期间改变目标质量。
    public static MediaRequest request(boolean download) {
        int quality = download ? downQuality : playQuality;
        int preferred = !download && preferLossless ? Math.max(quality, LOSSLESS) : quality;
        return new MediaRequest(download ? MediaRequest.Purpose.DOWNLOAD : MediaRequest.Purpose.PLAYBACK, preferred, quality);
    }
}
