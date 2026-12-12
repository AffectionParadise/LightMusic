package net.doge.ui.playback;

import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.FrostedSurface;
import net.doge.ui.widget.panel.GlobalPanel;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.function.IntConsumer;

/**
 * 将播放控件悬浮在主内容上方，并保留底下页面的可见层次。
 */
public final class FloatingPlaybackBar extends CustomPanel {
    private static final long MORPH_DURATION_NANOS = 280_000_000L;
    private static final int CONTROL_GROUPS = 5;
    private final int sideMargin = ScaleUtil.scale(14);
    private final int bottomMargin = ScaleUtil.scale(9);
    private final int arc = ScaleUtil.scale(44);

    public enum Mode {FULL, COMPACT, SIDEBAR}
    private final GlobalPanel content;
    private final IntConsumer updateClearance;
    private final PlaybackBarLayout playbackLayout = new PlaybackBarLayout();
    private final Timer morph = new Timer(15, e -> reposition());
    private JComponent sidebarSlot;
    private Mode mode = Mode.FULL;
    private Rectangle startBar;
    private Rectangle[] startGroups;
    private float sidebarProgress;
    private float startSidebarProgress;
    private long morphStarted;
    private int lastClearance;
    private final FrostedSurface.ContentBackdrop backdrop;

    public FloatingPlaybackBar(GlobalPanel content, IntConsumer updateClearance) {
        super(null);
        this.content = content;
        this.backdrop = new FrostedSurface.ContentBackdrop(content, this);
        this.updateClearance = updateClearance;
    }

    // 绑定到主窗口浮层，在内容区域变化时跟随底边
    public void install(JLayeredPane layer) {
        layer.add(this, JLayeredPane.PALETTE_LAYER);
        content.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                reposition();
            }
        });
        reposition();
    }

    // 跟随左侧留位，窗口尺寸变化时重新计算动画终点
    public void setSidebarSlot(JComponent slot) {
        sidebarSlot = slot;
        slot.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentMoved(ComponentEvent e) {
                reposition();
            }

            @Override
            public void componentResized(ComponentEvent e) {
                reposition();
            }
        });
    }

    public int getSidebarHeight() {
        return getComponentCount() == CONTROL_GROUPS ? playbackLayout.sidebarHeight(this) : 0;
    }

    public boolean isInSidebar() {
        return mode == Mode.SIDEBAR;
    }

    public boolean isMorphing() {
        return morph.isRunning();
    }

    public boolean hasGlass() {
        return sidebarProgress < 1f;
    }

    FrostedSurface.ContentBackdrop getBackdrop() {
        return backdrop;
    }

    // 从当前各组位置继续移动，快速反向切换时也能接续
    public void setMode(Mode target, boolean animate) {
        if (mode == target && (animate || !morph.isRunning())) return;
        mode = target;
        if (animate && !ThemeManager.reduceMotion && isShowing() && getWidth() > 0 && getComponentCount() == CONTROL_GROUPS) {
            startBar = getBounds();
            startGroups = new Rectangle[CONTROL_GROUPS];
            for (int i = 0; i < CONTROL_GROUPS; i++) startGroups[i] = getComponent(i).getBounds();
            startSidebarProgress = sidebarProgress;
            morphStarted = System.nanoTime();
            morph.restart();
        } else morph.stop();
        reposition();
    }

    // 按实时窗口布局定位，并在三种布局之间逐组插值
    public void reposition() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::reposition);
            return;
        }
        if (getParent() == null || getComponentCount() != CONTROL_GROUPS) return;
        Rectangle contentBounds = SwingUtilities.convertRectangle(content, new Rectangle(content.getSize()), getParent());
        int width = contentBounds.width - 2 * sideMargin;
        if (mode == Mode.COMPACT) width = Math.min(width, playbackLayout.compactWidth(this));
        if (width <= 0 || contentBounds.height <= bottomMargin) return;
        int height = playbackLayout.dockHeight(this, width);
        boolean sidebar = isInSidebar() && sidebarSlot != null && sidebarSlot.getWidth() > 0
                && SwingUtilities.isDescendingFrom(sidebarSlot, content);
        Rectangle target = sidebar
                ? SwingUtilities.convertRectangle(sidebarSlot, new Rectangle(sidebarSlot.getSize()), getParent())
                : new Rectangle(contentBounds.x + (contentBounds.width - width) / 2,
                contentBounds.y + contentBounds.height - bottomMargin - height, width, height);
        Rectangle[] groups = sidebar ? playbackLayout.sidebarBounds(this, target.width) : playbackLayout.dockBounds(this, width, height);
        float targetProgress = sidebar ? 1f : 0f;
        if (morph.isRunning()) {
            float elapsed = Math.min(1f, (float) (System.nanoTime() - morphStarted) / MORPH_DURATION_NANOS);
            float eased = elapsed * elapsed * (3f - 2f * elapsed);
            double travel = Math.abs(target.getCenterX() - startBar.getCenterX());
            target = interpolate(startBar, target, eased);
            for (int i = 0; i < CONTROL_GROUPS; i++) groups[i] = interpolate(startGroups[i], groups[i], eased);
            double crossing = 4 * eased * (1 - eased);
            playbackLayout.separateCrossingGroups(groups, target.width, (int) Math.round(travel * 0.34 * crossing * crossing));
            sidebarProgress = startSidebarProgress + (targetProgress - startSidebarProgress) * eased;
            if (elapsed >= 1f) morph.stop();
        } else sidebarProgress = targetProgress;
        setBounds(target);
        for (int i = 0; i < CONTROL_GROUPS; i++) {
            Component group = getComponent(i);
            group.setBounds(groups[i]);
            if (group instanceof Container) ((Container) group).doLayout();
        }
        // 音量组嵌在留位中，过渡的每一帧都要同步滑块的实际宽度
        Container volumeSlot = (Container) getComponent(CONTROL_GROUPS - 1);
        volumeSlot.setVisible(sidebarProgress >= 0.78f);
        if (volumeSlot.getComponentCount() != 0) ((Container) volumeSlot.getComponent(0)).doLayout();
        repaint();

        int clearance = height + bottomMargin + ScaleUtil.scale(6);
        if (clearance != lastClearance) {
            lastClearance = clearance;
            updateClearance.accept(clearance);
        }
    }

    private Rectangle interpolate(Rectangle from, Rectangle to, float fraction) {
        return new Rectangle(from.x + Math.round((to.x - from.x) * fraction),
                from.y + Math.round((to.y - from.y) * fraction),
                from.width + Math.round((to.width - from.width) * fraction),
                from.height + Math.round((to.height - from.height) * fraction));
    }

    @Override
    public boolean contains(int x, int y) {
        return !morph.isRunning() && (isInSidebar() ? super.contains(x, y)
                : new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), arc, arc).contains(x, y));
    }

    @Override
    public void paintComponent(Graphics g) {
        float remainingOpacity = 1f - sidebarProgress;
        if (remainingOpacity <= 0f) return;
        int round = arc - Math.round(sidebarProgress * ScaleUtil.scale(26));
        backdrop.paint(g, this, round, remainingOpacity);
    }
}
