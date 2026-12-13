package net.doge.ui.playback;

import net.doge.ui.core.animation.ComponentChangeFadingAnimation;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.util.core.math.MathUtil;

import javax.swing.*;
import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 普通播放页按工作区分栏。窄窗将歌词放在信息和传输控制之间，Folia 独占背景层。
public final class PlaybackPage extends CustomPanel {
    private final PlaybackSidebar sidebar;
    private final JComponent lyrics;
    private final CustomPanel reading = new CustomPanel(null);
    private final RoundedCard floatingComments = new RoundedCard(.94f, true, new BorderLayout());
    private final OpacityTransition slide = new OpacityTransition(this, this::positionReading);
    private JComponent comments;
    private boolean commentsOpen;
    private boolean stacked;

    public PlaybackPage(PlaybackSidebar sidebar, JComponent lyrics) {
        super(null);
        this.sidebar = sidebar;
        this.lyrics = lyrics;
        reading.add(lyrics);
        add(reading);
        add(sidebar);
    }

    // 评论与歌词共用阅读区域，Folia 模式保留背景并为底部播放栏留出空间。
    public void openComments(JComponent content) {
        comments = content;
        commentsOpen = true;
        doLayout();
        slide.transitionTo(true);
    }

    public boolean commentsOpen() {
        return commentsOpen;
    }

    // 离开播放页面时立即归还评论视图，页内关闭则反向播放过渡。
    public void closeComments(boolean animate) {
        commentsOpen = false;
        if (animate) slide.transitionTo(false);
        else slide.jumpTo(false);
        if (!animate || slide.getProgress() == 0) positionReading();
    }

    // 子组件保持最终宽度，只改变位置，避免评论文字在每帧重新折行。
    private void positionReading() {
        int width = reading.getWidth(), height = reading.getHeight();
        int offset = Math.round(width * slide.getProgress());
        lyrics.setBounds(-offset, 0, width, height);
        lyrics.setVisible(sidebar.isVisible() && offset < width);
        if (comments != null) {
            if (!commentsOpen && slide.getProgress() == 0) {
                if (comments.getParent() == reading || comments.getParent() == floatingComments)
                    comments.getParent().remove(comments);
                reading.remove(floatingComments);
                comments = null;
            } else {
                JComponent layer = sidebar.isVisible() ? comments : floatingComments;
                if (layer.getParent() != reading) {
                    reading.remove(floatingComments);
                    if (layer == floatingComments) floatingComments.add(comments, BorderLayout.CENTER);
                    reading.add(layer);
                    reading.revalidate();
                }
                layer.setBounds(width - offset, 0, width, height);
            }
        }
        reading.setVisible(sidebar.isVisible() || comments != null);
        reading.repaint();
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
        int width = getWidth(), height = getHeight();
        if (!sidebar.isVisible()) {
            int pad = scale(16);
            int column = Math.min(scale(760), Math.max(0, width - 2 * pad));
            reading.setBounds(width - pad - column, pad, column, Math.max(0, height - scale(130)));
            positionReading();
            return;
        }
        stacked = width < scale(stacked ? 868 : 844);
        int left = stacked ? width : Math.max(scale(350), Math.round(.40f * width));
        sidebar.setBounds(0, 0, left, height);
        sidebar.layoutFor(stacked);
        if (stacked) {
            Rectangle area = sidebar.readingArea();
            reading.setBounds(area);
        } else {
            int pad = scale(width >= scale(1440) ? 40 : width >= scale(1100) ? 28 : 16);
            int right = Math.max(0, width - left);
            int column = MathUtil.clamp(right - 2 * pad, 0, scale(760 + 90));
            reading.setBounds(left + (right - column) / 2, 0, column, height);
        }
        positionReading();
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
