package net.doge.ui.shell;

import java.awt.*;

// 验证不同分辨率、负坐标副屏、工作区边界和视频宽高比。
public final class WindowSizeChecks {
    public static void main(String[] args) {
        if (WindowSize.AUTO != 6 || WindowSize.NAMES.length != 7) throw new AssertionError("preset compatibility");
        for (Rectangle area : new Rectangle[]{new Rectangle(0, 42, 1366, 726),
                new Rectangle(-1920, -120, 1920, 1040), new Rectangle(0, 0, 3840, 2100),
                new Rectangle(20, 0, 1004, 720)}) {
            int previous = 0;
            for (int i = 0; i <= WindowSize.AUTO; i++) {
                Rectangle normal = WindowSize.bounds(i, area, null);
                Rectangle moved = WindowSize.bounds(i, area, new Point(-9999, 9999));
                if (!area.contains(normal) || !area.contains(moved)
                        || Math.abs(normal.getCenterX() - area.getCenterX()) > 1
                        || Math.abs(normal.getCenterY() - area.getCenterY()) > 1)
                    throw new AssertionError("bounds " + normal);
                if (i != WindowSize.AUTO && normal.width < previous) throw new AssertionError("preset order");
                previous = normal.width;
                Dimension video = WindowSize.video(i, area, 24, 126);
                if (video.width > area.width || video.height > area.height
                        || Math.abs((video.width - 24) * 9 / 16d - (video.height - 126)) > 1)
                    throw new AssertionError("video " + video);
            }
        }
    }
}
