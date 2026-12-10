package net.doge.ui.widget.panel;

import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.ui.core.layout.PlaybackBarLayout;
import net.doge.util.ui.ColorUtil;
import net.doge.util.ui.GraphicsUtil;
import net.doge.util.ui.ScaleUtil;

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
    private static final float SURFACE_OPACITY = 0.76f;
    private static final long MORPH_DURATION_NANOS = 360_000_000L;
    private static final int CONTROL_GROUPS = 5;
    private final int sideMargin = ScaleUtil.scale(14);
    private final int bottomMargin = ScaleUtil.scale(9);
    private final int arc = ScaleUtil.scale(44);
    private final int maximumWidth = ScaleUtil.scale(824);
    private final GlobalPanel content;
    private final IntConsumer updateClearance;
    private final PlaybackBarLayout playbackLayout = new PlaybackBarLayout();
    private final Timer morph = new Timer(15, e -> reposition());
    private JComponent sidebarSlot;
    private boolean inSidebar;
    private Rectangle startBar;
    private Rectangle[] startGroups;
    private float sidebarProgress;
    private float startSidebarProgress;
    private long morphStarted;
    private int lastClearance;

    public FloatingPlaybackBar(GlobalPanel content, IntConsumer updateClearance) {
        super(null);
        this.content = content;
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
        return inSidebar;
    }

    public boolean isMorphing() {
        return morph.isRunning();
    }

    // 从当前各组位置继续移动，快速反向切换时也能接续
    public void showInSidebar(boolean show, boolean animate) {
        if (inSidebar == show && (animate || !morph.isRunning())) return;
        inSidebar = show;
        if (animate && isShowing() && getWidth() > 0 && getComponentCount() == CONTROL_GROUPS) {
            startBar = getBounds();
            startGroups = new Rectangle[CONTROL_GROUPS];
            for (int i = 0; i < CONTROL_GROUPS; i++) startGroups[i] = getComponent(i).getBounds();
            startSidebarProgress = sidebarProgress;
            morphStarted = System.nanoTime();
            morph.restart();
        } else morph.stop();
        reposition();
    }

    // 按实时窗口布局定位，并在两种布局之间逐组插值
    public void reposition() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::reposition);
            return;
        }
        if (getParent() == null || getComponentCount() != CONTROL_GROUPS) return;
        Rectangle contentBounds = SwingUtilities.convertRectangle(content, new Rectangle(content.getSize()), getParent());
        int width = Math.min(contentBounds.width - 2 * sideMargin, maximumWidth);
        if (width <= 0 || contentBounds.height <= bottomMargin) return;
        int height = playbackLayout.dockHeight(this, width);
        boolean sidebar = inSidebar && sidebarSlot != null && sidebarSlot.isShowing() && sidebarSlot.getWidth() > 0;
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
        return !morph.isRunning() && (inSidebar ? super.contains(x, y)
                : new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), arc, arc).contains(x, y));
    }

    @Override
    public void paintComponent(Graphics g) {
        int width = getWidth(), height = getHeight();
        float remainingOpacity = 1f - sidebarProgress;
        if (remainingOpacity <= 0f || width <= 0 || height <= 0) return;
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        Color text = UIStyleStorage.currUIStyle.getTextColor();
        Color tint = content.getBgDominantColor();
        // 依据主题文字明暗选择底色，混入背景色相后用 SrcOver 叠加
        int base = ColorUtil.luminance(text) >= 0.46 ? 18 : 242;
        Color surface = new Color((3 * base + tint.getRed()) / 4,
                (3 * base + tint.getGreen()) / 4, (3 * base + tint.getBlue()) / 4);
        int round = arc - Math.round(sidebarProgress * ScaleUtil.scale(26));
        GraphicsUtil.srcOver(canvas, SURFACE_OPACITY * remainingOpacity);
        canvas.setColor(surface);
        canvas.fillRoundRect(0, 0, width, height, round, round);
        GraphicsUtil.srcOver(canvas, 0.23f * remainingOpacity);
        canvas.setColor(text);
        canvas.drawRoundRect(0, 0, width - 1, height - 1, round, round);
        canvas.dispose();
    }
}
