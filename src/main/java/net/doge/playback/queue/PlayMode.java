package net.doge.playback.queue;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author Doge
 * @description 播放模式
 * @date 2020/12/7
 */
@Getter
@AllArgsConstructor
public enum PlayMode {
    // 播完暂停
    DISABLED(100),
    // 单曲循环
    SINGLE(101),
    // 顺序播放
    SEQUENCE(102),
    // 列表循环
    LIST_CYCLE(103),
    // 随机播放
    SHUFFLE(104);

    private final int code;

    // 正常结束、预加载和失败跳过共享自动续播边界。
    public boolean canAdvance(int current, int count) {
        if (current < 0 || current >= count) return false;
        return this == LIST_CYCLE || this == SHUFFLE || this == SEQUENCE && current + 1 < count;
    }

    public static PlayMode fromCode(int code) {
        for (PlayMode playMode : values()) {
            if (playMode.code == code) return playMode;
        }
        return null;
    }
}
