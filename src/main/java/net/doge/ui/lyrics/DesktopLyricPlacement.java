package net.doge.ui.lyrics;

import net.doge.ui.core.SwingUtil;

import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 以歌词区域为定位基准，浮动工具条不参与高度和坐标换算。
final class DesktopLyricPlacement {
    // 优先选择保存的显示器；旧坐标和跨屏窗口使用交集最大的工作区。
    static GraphicsConfiguration screen(Window owner, String id, Rectangle bounds) {
        GraphicsEnvironment environment = GraphicsEnvironment.getLocalGraphicsEnvironment();
        GraphicsConfiguration best = environment.getDefaultScreenDevice().getDefaultConfiguration();
        GraphicsDevice preferred = owner.getGraphicsConfiguration().getDevice();
        long max = 0;
        for (GraphicsDevice device : environment.getScreenDevices()) {
            GraphicsConfiguration current = device.getDefaultConfiguration();
            if (device.getIDstring().equals(id)) return current;
            if (device == preferred && max == 0) best = current;
            if (!id.isEmpty() || bounds == null) continue;
            Rectangle part = SwingUtil.usableBounds(current).intersection(bounds);
            long area = part.isEmpty() ? 0 : (long) part.width * part.height;
            if (area > max) {
                max = area;
                best = current;
            }
        }
        return best;
    }

    // 为任务栏和屏幕边缘保留空隙，极窄屏幕优先保证可见。
    static Rectangle safe(Rectangle area) {
        Rectangle result = new Rectangle(area);
        result.grow(-Math.min(scale(16), area.width / 8), -Math.min(scale(16), area.height / 8));
        return result;
    }

    // 默认采用六成屏宽，手动拉伸可铺满安全区。
    static int width(Rectangle area, int requested) {
        int value = requested > 0 ? requested : Math.min(scale(1200), Math.round(area.width * .6f));
        return Math.min(safe(area).width, Math.max(scale(420), value));
    }

    // 用剩余空间而非桌面绝对坐标还原位置。
    static Rectangle restore(Rectangle area, DesktopLyricOptions options, int height) {
        Rectangle box = safe(area);
        int w = width(area, options.width), h = Math.min(height, box.height);
        return new Rectangle(box.x + Math.round((box.width - w) * options.x / 10000f),
                box.y + Math.round((box.height - h) * options.y / 10000f), w, h);
    }

    // 拖动吸附时保留副屏的负坐标。
    static Rectangle constrain(Rectangle area, Rectangle requested, boolean snap) {
        Rectangle box = safe(area);
        int w = width(area, requested.width), h = Math.min(requested.height, box.height);
        int margin = snap ? scale(12) : 0;
        return new Rectangle(edge(requested.x, box.x, box.x + box.width - w, margin),
                edge(requested.y, box.y, box.y + box.height - h, margin), w, h);
    }

    // 在边缘阈值内吸附到最近的工作区边界。
    private static int edge(int value, int min, int max, int margin) {
        return value <= min + margin ? min : value >= max - margin ? max : value;
    }

    // 归一化定位以支持热插拔和分辨率变化。
    static void remember(Rectangle area, Rectangle bounds, DesktopLyricOptions options) {
        Rectangle box = safe(area);
        options.x = fraction(bounds.x - box.x, box.width - bounds.width);
        options.y = fraction(bounds.y - box.y, box.height - bounds.height);
    }

    // 可移动范围为零时保持居中。
    private static int fraction(int offset, int available) {
        return available <= 0 ? 5000 : Math.max(0, Math.min(10000, Math.round(10000f * offset / available)));
    }
}
