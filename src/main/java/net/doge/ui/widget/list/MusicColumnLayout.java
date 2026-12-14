package net.doge.ui.widget.list;

import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 表头、歌曲绘制和鼠标热区使用完全一致的列坐标
public final class MusicColumnLayout {
    public static final int COVER_EDGE = scale(40);
    public final Rectangle number, cover, title, artist, album, duration;
    public final int actionX, slots;
    public final boolean stacked;
    public final float expansion, coverProgress;

    // 窄列表始终为歌手保留第二行。
    static int rowHeight(boolean stacked, boolean compact) {
        if (stacked) return scale(compact ? 56 : 64);
        return scale(compact ? 42 : 56);
    }

    public MusicColumnLayout(int width, int height) {
        stacked = width < scale(620);
        boolean minimal = width < scale(480);
        int pad = scale(8), gap = scale(12);
        number = new Rectangle(pad, 0, scale(32), height);
        int small = rowHeight(stacked, true), large = rowHeight(stacked, false);
        expansion = Math.clamp((height - small) / (float) (large - small), 0f, 1f);
        // 宽列表先淡出行内徽标，再用相同进度收放封面和标题留白，避免标题来回摆动。
        coverProgress = stacked ? expansion : Math.max(0, (3 * expansion - 1) / 2);
        int size = minimal ? 0 : Math.round(COVER_EDGE * coverProgress);
        cover = new Rectangle(number.x + number.width + scale(4), (height - size) / 2, size, size);
        int start = cover.x + (minimal ? 0 : Math.round((COVER_EDGE + gap) * coverProgress));
        slots = minimal ? 1 : stacked ? 2 : width < scale(800) ? 3 : 4;
        actionX = width - pad - slots * scale(28);
        duration = new Rectangle(actionX - scale(64), 0, scale(56), height);
        int flex = Math.max(0, duration.x - gap - start);
        int song = stacked ? flex : Math.round(flex * (width < scale(800) ? .6f : .44f));
        int singer = stacked ? 0 : width < scale(800) ? flex - song : Math.round(flex * .26f);
        title = new Rectangle(start, 0, song, height);
        artist = new Rectangle(start + song + gap, 0, Math.max(0, singer - gap), height);
        album = new Rectangle(start + song + singer + gap, 0, Math.max(0, flex - song - singer - gap), height);
    }

    public Rectangle button(int slot) {
        return new Rectangle(actionX + slot * scale(28), 0, scale(28), title.height);
    }
}
