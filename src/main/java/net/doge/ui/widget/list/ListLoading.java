package net.doge.ui.widget.list;

import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static net.doge.infra.image.ScaleUtil.scale;

// 请求绑定发起时的列表区域，仅在视图内绘制提示，不添加拦截鼠标或键盘的组件。
public final class ListLoading implements Consumer<Boolean> {
    private final Supplier<JComponent> target;
    private State active;

    public ListLoading(Supplier<JComponent> target) {
        this.target = target;
    }

    // 各控制器独立释放自己的占用，同一视图的最后一个请求完成时才隐藏。
    @Override
    public void accept(Boolean busy) {
        if (busy == (active != null)) return;
        if (busy) {
            JComponent owner = target.get();
            if (owner == null) return;
            active = state(owner);
            if (active == null) {
                active = new State(owner);
                owner.putClientProperty(ListLoading.class, active);
                active.timer.start();
            }
            active.count++;
        } else {
            if (--active.count == 0) active.close();
            active = null;
        }
    }

    private static State state(JComponent owner) {
        return (State) owner.getClientProperty(ListLoading.class);
    }

    public static boolean visible(JComponent owner) {
        State state = state(owner);
        return state != null && state.visible;
    }

    // 普通列表、关键词页及空结果区域共用一个绘制入口。
    public static void paint(JComponent owner, Graphics graphics) {
        State state = state(owner);
        if (state != null && state.visible) state.paint(graphics);
    }

    private static final class State {
        private final JComponent owner;
        private final Timer timer;
        private int count;
        private boolean visible;
        private ImageIcon icon;
        private Color tint;
        private Rectangle bounds;

        // 短请求无需闪现提示，旋转时仅重绘小块区域。
        State(JComponent owner) {
            this.owner = owner;
            timer = new Timer(32, e -> tick());
            timer.setInitialDelay(150);
        }

        private void tick() {
            visible = true;
            if (CustomList.skipAnimations()) timer.stop();
            if (!owner.isShowing()) return;
            if (bounds == null) owner.repaint();
            else owner.repaint(bounds);
        }

        private void close() {
            timer.stop();
            owner.putClientProperty(ListLoading.class, null);
            if (bounds != null) owner.repaint(bounds);
        }

        private void paint(Graphics graphics) {
            ThemeColors colors = ThemeManager.colors();
            if (!colors.accent.equals(tint)) {
                tint = colors.accent;
                icon = ThemeIcon.load("status.loading", 17).tint(tint);
            }
            Graphics2D g = GraphicsUtil.setup(graphics.create());
            try {
                String text = I18n.getText("detail.loading");
                g.setFont(Fonts.NORMAL_TINY);
                FontMetrics metrics = g.getFontMetrics();
                int gap = scale(8), pad = scale(13);
                int width = icon.getIconWidth() + gap + metrics.stringWidth(text) + 2 * pad;
                int height = Math.max(metrics.getHeight(), icon.getIconHeight()) + scale(12);
                int x = (owner.getWidth() - width) / 2, y = Math.max(0, (owner.getHeight() - height) / 2);
                bounds = new Rectangle(x, y, width, height);
                g.setColor(colors.elevated);
                g.fillRoundRect(x, y, width, height, height, height);
                g.setColor(colors.border);
                g.drawRoundRect(x, y, width - 1, height - 1, height, height);
                g.setColor(colors.text);
                g.drawString(text, x + pad + icon.getIconWidth() + gap, y + (height - metrics.getHeight()) / 2 + metrics.getAscent());
                if (!CustomList.skipAnimations())
                    g.rotate((System.nanoTime() % 900_000_000L) * (2 * Math.PI / 900_000_000L),
                            x + pad + icon.getIconWidth() / 2d, y + height / 2d);
                icon.paintIcon(owner, g, x + pad, y + (height - icon.getIconHeight()) / 2);
            } finally {
                g.dispose();
            }
        }
    }
}
