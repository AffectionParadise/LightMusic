package net.doge.ui.shell;

import net.doge.i18n.I18n;

import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 保留旧配置中六档尺寸的顺序，自适应追加在末尾。
public final class WindowSize {
    private static final int[] WIDTHS = {1040, 1200, 1360, 1520, 1680, 1920};
    private static final String[] KEYS = {"window.size.small", "window.size.medium", "window.size.large", "window.size.larger", "window.size.extraLarge", "window.size.huge"};
    public static final int AUTO = WIDTHS.length;
    public static final String[] NAMES = I18n.options(WindowSize::names);

    // 显示逻辑尺寸，DPI 缩放只在实际应用时计算一次。
    private static String[] names() {
        String[] names = new String[AUTO + 1];
        for (int i = 0; i < AUTO; i++)
            names[i] = I18n.getText(KEYS[i]) + "  " + WIDTHS[i] + " × " + WIDTHS[i] * 5 / 8;
        names[AUTO] = I18n.getText("window.size.fit");
        return names;
    }

    // 排除当前显示器四周的任务栏或系统停靠栏，保留副屏原点。
    public static Rectangle usable(GraphicsConfiguration screen) {
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(screen);
        Rectangle r = screen.getBounds();
        return new Rectangle(r.x + insets.left, r.y + insets.top,
                r.width - insets.left - insets.right, r.height - insets.top - insets.bottom);
    }

    // 主窗口优先保留横向列表空间，小屏幕上允许收紧高度。
    static Rectangle bounds(int index, Rectangle area, Point center) {
        int margin = scale(12);
        int width = index == AUTO ? Math.min(scale(1920), Math.round(area.width * .88f)) : scale(WIDTHS[index]);
        int height = index == AUTO ? Math.min(scale(1200), Math.round(area.height * .90f)) : scale(WIDTHS[index] * 5 / 8);
        width = Math.min(width, Math.max(1, area.width - 2 * margin));
        height = Math.min(height, Math.max(1, area.height - 2 * margin));
        int x = center == null ? area.x + (area.width - width) / 2 : center.x - width / 2;
        int y = center == null ? area.y + (area.height - height) / 2 : center.y - height / 2;
        return new Rectangle(Math.max(area.x, Math.min(x, area.x + area.width - width)),
                Math.max(area.y, Math.min(y, area.y + area.height - height)), width, height);
    }

    // 视频先扣除标题、控制栏和阴影，再按 16:9 适配可用空间。
    public static Dimension video(int index, Rectangle area, int horizontal, int vertical) {
        int width = bounds(index, area, null).width - horizontal;
        int height = Math.max(1, area.height - vertical - scale(24));
        width = Math.max(1, Math.min(width, height * 16 / 9));
        return new Dimension(Math.min(area.width, width + horizontal),
                Math.min(area.height, Math.round(width * 9f / 16) + vertical));
    }
}
