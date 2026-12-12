package net.doge.ui.widget.list;

import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 表头、歌曲绘制和鼠标热区使用完全一致的列坐标
public final class MusicColumnLayout {
    public final Rectangle number, cover, title, artist, album, duration;
    public final int actionX, slots;
    public final boolean stacked;

    public MusicColumnLayout(int width, int height) {
        stacked = width < scale(620);
        boolean minimal = width < scale(480);
        int pad = scale(8), gap = scale(12);
        number = new Rectangle(pad, 0, scale(32), height);
        int size = minimal || height < scale(50) ? 0 : scale(40);
        cover = new Rectangle(number.x + number.width + scale(4), (height - size) / 2, size, size);
        int start = cover.x + size + (size == 0 ? 0 : gap);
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
