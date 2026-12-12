package net.doge.ui.settings;

import net.doge.ui.widget.button.NavigationButton;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

// 页面持有对应的导航项、滚动内容和分组，不持有主窗口或设置对话框。
final class SettingsPage {
    final NavigationButton button;
    final CustomPanel content;
    final List<SettingsCard> cards = new ArrayList<>();

    SettingsPage(String title, ImageIcon icon, Border padding, Consumer<SettingsPage> afterLayout) {
        content = new SettingsContent(padding, () -> afterLayout.accept(this));
        button = new NavigationButton(title, icon, false);
    }

    private static final class SettingsContent extends CustomPanel implements Scrollable {
        private final Runnable afterLayout;

        SettingsContent(Border contentPadding, Runnable afterLayout) {
            this.afterLayout = afterLayout;
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(contentPadding);
        }

        // 为末尾卡片留出足够的滚动空间，使每个锚点都能对齐到顶部
        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            Container viewport = getParent();
            if (viewport == null) return size;
            for (int i = getComponentCount() - 1; i >= 0; i--) {
                Component card = getComponent(i);
                if (!card.isVisible()) continue;
                Insets insets = getInsets();
                size.height += Math.max(0, viewport.getHeight() - card.getPreferredSize().height - insets.top - insets.bottom);
                break;
            }
            return size;
        }

        @Override
        public void doLayout() {
            super.doLayout();
            afterLayout.run();
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return ScaleUtil.scale(24);
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(ScaleUtil.scale(24), visibleRect.height - ScaleUtil.scale(24));
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
