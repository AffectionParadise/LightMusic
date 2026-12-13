package net.doge.ui.playback;

import net.doge.util.core.math.MathUtil;
import net.doge.ui.core.animation.ComponentChangeFadingAnimation;

import net.doge.ui.widget.panel.CustomPanel;

import javax.swing.*;
import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 普通播放页按工作区分栏。窄窗将歌词放在信息和传输控制之间，Folia 独占背景层。
public final class PlaybackPage extends CustomPanel {
    private final PlaybackSidebar sidebar;
    private final JComponent lyrics;
    private boolean stacked;

    public PlaybackPage(PlaybackSidebar sidebar, JComponent lyrics) {
        super(null);
        this.sidebar = sidebar;
        this.lyrics = lyrics;
        add(lyrics);
        add(sidebar);
    }

    // 让输入框和菜单先消费按键，离开播放页后绑定自动失效。
    public void bindKeys(Runnable toggle, Runnable back) {
        bind(java.awt.event.KeyEvent.VK_SPACE, toggle);
        if (lyrics instanceof JScrollPane) {
            Component view = ((JScrollPane) lyrics).getViewport().getView();
            if (view instanceof JList) {
                // 列表默认用空格修改选区，播放页交给传输命令。
                ((JList<?>) view).registerKeyboardAction(e -> toggle.run(),
                        KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_SPACE, 0), WHEN_FOCUSED);
            }
        }
        bind(java.awt.event.KeyEvent.VK_ESCAPE, back);
    }

    private void bind(int key, Runnable action) {
        registerKeyboardAction(event -> {
            Component focus = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            if (focus instanceof javax.swing.text.JTextComponent) return;
            MenuSelectionManager menu = MenuSelectionManager.defaultManager();
            if (menu.getSelectedPath().length == 0) action.run();
            else if (key == java.awt.event.KeyEvent.VK_ESCAPE) menu.clearSelectedPath();
        }, KeyStroke.getKeyStroke(key, 0), WHEN_IN_FOCUSED_WINDOW);
    }

    @Override
    public boolean isOptimizedDrawingEnabled() {
        return !stacked;
    }

    @Override
    public void doLayout() {
        if (!sidebar.isVisible()) return;
        int width = getWidth(), height = getHeight();
        stacked = width < scale(stacked ? 868 : 844);
        int left = stacked ? width : Math.max(scale(350), Math.round(.40f * width));
        sidebar.setBounds(0, 0, left, height);
        sidebar.layoutFor(stacked);
        if (stacked) {
            Rectangle area = sidebar.readingArea();
            lyrics.setBounds(area);
        } else {
            int pad = scale(width >= scale(1440) ? 40 : width >= scale(1100) ? 28 : 16);
            int right = Math.max(0, width - left);
            int column = MathUtil.clamp(right - 2 * pad, 0, scale(760 + 90));
            lyrics.setBounds(left + (right - column) / 2, 0, column, height);
        }
    }

    @Override
    public void paint(Graphics g) {
        if (!ComponentChangeFadingAnimation.paintFrame(this, g)) super.paint(g);
    }

    @Override
    protected boolean isPaintingOrigin() {
        return ComponentChangeFadingAnimation.active(this) || super.isPaintingOrigin();
    }
}
