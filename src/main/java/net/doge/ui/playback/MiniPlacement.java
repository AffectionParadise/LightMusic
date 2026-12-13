package net.doge.ui.playback;

import net.doge.ui.core.SwingUtil;
import net.doge.util.core.math.MathUtil;

import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 使用实际工作区和已展开位置做吸附，支持负坐标显示器。
final class MiniPlacement {
    static final int FREE = 0, TOP = 1, BOTTOM = 2, LEFT = 3, RIGHT = 4;

    static Rectangle screen(Rectangle window) {
        GraphicsEnvironment env = GraphicsEnvironment.getLocalGraphicsEnvironment();
        Rectangle area = SwingUtil.usableBounds(env.getDefaultScreenDevice().getDefaultConfiguration());
        long best = 0;
        for (GraphicsDevice device : env.getScreenDevices()) {
            Rectangle candidate = SwingUtil.usableBounds(device.getDefaultConfiguration());
            Rectangle overlap = window.intersection(candidate);
            if (overlap.isEmpty()) continue;
            long size = (long) overlap.width * overlap.height;
            if (size > best) {
                area = candidate;
                best = size;
            }
        }
        return area;
    }

    static int nearest(Rectangle area, Rectangle window) {
        int[] distances = {scale(12), Math.abs(window.y - area.y),
                Math.abs(area.y + area.height - window.y - window.height), Math.abs(window.x - area.x),
                Math.abs(area.x + area.width - window.x - window.width)};
        int edge = FREE;
        for (int i = 1; i < distances.length; i++) if (distances[i] <= distances[edge]) edge = i;
        return edge;
    }

    static int fraction(Rectangle area, Rectangle window, int edge) {
        boolean side = edge == LEFT || edge == RIGHT;
        int range = side ? area.height - window.height : area.width - window.width;
        int offset = side ? window.y - area.y : window.x - area.x;
        return MathUtil.clamp((int) Math.round(1000d * offset / Math.max(1, range)), 0, 1000);
    }

    static Point locate(Rectangle area, Rectangle window, int edge, int fraction) {
        int dx = Math.max(0, area.width - window.width), dy = Math.max(0, area.height - window.height);
        int x = MathUtil.clamp(window.x, area.x, area.x + dx);
        int y = MathUtil.clamp(window.y, area.y, area.y + dy);
        if (edge == TOP || edge == BOTTOM) {
            x = area.x + Math.round(dx * fraction / 1000f);
            y = area.y + (edge == TOP ? 0 : dy);
        } else if (edge == LEFT || edge == RIGHT) {
            x = area.x + (edge == LEFT ? 0 : dx);
            y = area.y + Math.round(dy * fraction / 1000f);
        }
        return new Point(x, y);
    }
}
