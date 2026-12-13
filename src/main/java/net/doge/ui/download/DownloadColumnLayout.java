package net.doge.ui.download;

import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 下载行在窄窗口下把格式、大小和进度移到第二行
public final class DownloadColumnLayout {
    public final Rectangle icon, title, type, size, progress, percent, status, primary, more;
    public final boolean stacked;

    public DownloadColumnLayout(int width, int height) {
        stacked = width < scale(740);
        int unit = scale(30), x = scale(48), gap = scale(10);
        more = new Rectangle(width - unit - scale(8), 0, unit, height);
        primary = new Rectangle(more.x - unit, 0, unit, height);
        status = new Rectangle(primary.x - scale(82), 0, scale(80), height);
        int end = stacked ? primary.x : status.x;
        percent = new Rectangle(end - scale(64), 0, scale(54), height);
        int bar = Math.min(scale(180), width / 6);
        if (stacked) {
            // 第二行先容纳来源和最长的格式图标，再为文件大小和进度条分配余量。
            int available = percent.x - gap - x - scale(8);
            int remaining = Math.max(0, available - scale(72));
            bar = Math.min(remaining, Math.min(scale(140), Math.max(scale(44), remaining - scale(120))));
        }
        progress = new Rectangle(percent.x - gap - bar, 0, bar, height);
        size = new Rectangle(Math.max(x, progress.x - scale(154)), 0, scale(144), height);
        type = new Rectangle(size.x - scale(82), 0, scale(72), height);
        title = new Rectangle(x, 0, (stacked ? status.x : type.x) - x - gap, height);
        icon = new Rectangle(scale(8), 0, scale(32), height);
    }
}
