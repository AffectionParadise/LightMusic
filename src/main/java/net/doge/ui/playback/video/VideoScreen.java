package net.doge.ui.playback.video;

import net.doge.ui.core.SwingUtil;
import net.doge.util.core.math.MathUtil;


import java.awt.*;

// 全屏前记录整个窗口矩形。原显示器移除后仅将窗口移回可见工作区。
final class VideoScreen {
    static Rectangle restore(Rectangle original, Rectangle fallback, Rectangle... screens) {
        for (Rectangle bounds : screens) if (bounds.contains(original)) return new Rectangle(original);
        Rectangle best = fallback;
        long area = 0;
        for (Rectangle bounds : screens) {
            Rectangle visible = original.intersection(bounds);
            if (!visible.isEmpty() && (long) visible.width * visible.height > area) {
                best = bounds;
                area = (long) visible.width * visible.height;
            }
        }
        int width = Math.min(original.width, best.width), height = Math.min(original.height, best.height);
        int x = MathUtil.clamp(original.x, best.x, best.x + best.width - width);
        int y = MathUtil.clamp(original.y, best.y, best.y + best.height - height);
        return new Rectangle(x, y, width, height);
    }

    static Rectangle usable(GraphicsConfiguration screen) {
        return SwingUtil.usableBounds(screen);
    }

    static Rectangle restore(Rectangle original, GraphicsConfiguration fallback) {
        GraphicsDevice[] devices = GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices();
        Rectangle[] screens = new Rectangle[devices.length];
        for (int i = 0; i < devices.length; i++) screens[i] = usable(devices[i].getDefaultConfiguration());
        return restore(original, usable(fallback), screens);
    }
}
