package net.doge.ui.playback;

import net.doge.ui.core.layout.HDFlowLayout;

import java.awt.*;

/**
 * 将播放按钮保持在一行，窗口变窄时先收紧按钮间距。
 */
public final class PlaybackTransportLayout extends HDFlowLayout {
    public PlaybackTransportLayout() {
        super(CENTER, 5, 0);
    }

    @Override
    public void layoutContainer(Container target) {
        synchronized (target.getTreeLock()) {
            Insets insets = target.getInsets();
            Component[] buttons = target.getComponents();
            int naturalWidth = 0, visibleCount = 0;
            for (Component button : buttons) {
                if (!button.isVisible()) continue;
                naturalWidth += button.getPreferredSize().width;
                visibleCount++;
            }
            if (naturalWidth == 0) return;

            int available = Math.max(0, target.getWidth() - insets.left - insets.right);
            int spacing = Math.min(getHgap(), Math.max(0, (available - naturalWidth) / (visibleCount + 1)));
            int rowWidth = Math.min(available, naturalWidth);
            int x = insets.left + (available - rowWidth - (visibleCount - 1) * spacing) / 2;
            int y = insets.top, height = target.getHeight() - y - insets.bottom;
            int consumed = 0;
            double ratio = (double) rowWidth / naturalWidth;
            for (Component button : buttons) {
                if (!button.isVisible()) continue;
                Dimension size = button.getPreferredSize();
                int start = (int) Math.round(consumed * ratio);
                consumed += size.width;
                int width = (int) Math.round(consumed * ratio) - start;
                button.setBounds(x, y + (height - size.height) / 2, width, size.height);
                x += width + spacing;
            }
        }
    }
}
