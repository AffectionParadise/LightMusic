package net.doge.ui.widget.panel;

import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.ui.core.layout.KeywordFlowLayout;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.util.ui.ColorUtil;
import net.doge.util.ui.GraphicsUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;

/**
 * 点击三点按钮，展开可交互的播放辅助工具。
 */
public final class PlaybackActionsPanel extends CustomPanel {
    private final FloatingPlaybackBar dock;
    private final GlobalPanel background;
    private final KeywordFlowLayout toolsLayout;
    private final OpacityTransition reveal;
    private final AWTEventListener dismissalListener = this::dismissOnOutsideEvent;
    private AbstractButton trigger;
    private JPopupMenu[] submenus;
    private boolean open;
    private BufferedImage fadeBuffer;

    public PlaybackActionsPanel(FloatingPlaybackBar dock, GlobalPanel background) {
        this.dock = dock;
        this.background = background;
        toolsLayout = new KeywordFlowLayout();
        toolsLayout.setHgap(ScaleUtil.scale(3));
        toolsLayout.setVgap(ScaleUtil.scale(2));
        setLayout(toolsLayout);
        setBorder(new HDEmptyBorder(3, 9, 3, 9));
        setVisible(false);
        reveal = new OpacityTransition(dock, this::reposition);
    }

    // 将工具弹层绑定到三点按钮，并随播放栏移动和缩放
    public void install(JLayeredPane layer, AbstractButton trigger, JPopupMenu... submenus) {
        this.trigger = trigger;
        this.submenus = submenus;
        layer.add(this, JLayeredPane.PALETTE_LAYER, 0);
        trigger.addActionListener(e -> toggleTools());
        ComponentAdapter followAnchor = new ComponentAdapter() {
            @Override
            public void componentMoved(ComponentEvent e) {
                reposition();
            }

            @Override
            public void componentResized(ComponentEvent e) {
                reposition();
            }
        };
        dock.addComponentListener(followAnchor);
        trigger.addComponentListener(followAnchor);
        dock.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !dock.isShowing()) closeTools();
        });
    }

    // 再次点击按钮会收起弹层，打开后才监听窗口外和弹层外的操作
    private void toggleTools() {
        if (open) {
            closeTools();
            return;
        }
        if (dock.isMorphing() || !trigger.isShowing()) return;
        open = true;
        Toolkit.getDefaultToolkit().addAWTEventListener(dismissalListener,
                AWTEvent.MOUSE_EVENT_MASK | AWTEvent.KEY_EVENT_MASK | AWTEvent.WINDOW_FOCUS_EVENT_MASK);
        reveal.transitionTo(true);
    }

    // 切换页面时收起辅助工具，避免浮层随主控件横穿歌词区
    public void closeTools() {
        if (!open) return;
        open = false;
        Toolkit.getDefaultToolkit().removeAWTEventListener(dismissalListener);
        for (JPopupMenu submenu : submenus) {
            if (submenu.isVisible()) submenu.setVisible(false);
        }
        reveal.transitionTo(false);
        reposition();
    }

    // 子菜单和音量滑块的操作保留弹层，外部点击或离开窗口时收起
    private void dismissOnOutsideEvent(AWTEvent event) {
        if (event.getID() == MouseEvent.MOUSE_PRESSED) {
            Component source = ((MouseEvent) event).getComponent();
            if (SwingUtilities.isDescendingFrom(source, this) || SwingUtilities.isDescendingFrom(source, trigger))
                return;
            for (JPopupMenu submenu : submenus) {
                if (SwingUtilities.isDescendingFrom(source, submenu)) return;
            }
            closeTools();
        } else if (event.getID() == KeyEvent.KEY_PRESSED && ((KeyEvent) event).getKeyCode() == KeyEvent.VK_ESCAPE) {
            for (JPopupMenu submenu : submenus) {
                if (submenu.isVisible()) return;
            }
            closeTools();
        } else if (event.getID() == WindowEvent.WINDOW_LOST_FOCUS) {
            WindowEvent focus = (WindowEvent) event;
            Window owner = SwingUtilities.getWindowAncestor(dock);
            if (focus.getWindow() != owner) return;
            Window opposite = focus.getOppositeWindow();
            if (opposite instanceof JWindow && opposite.getOwner() == owner) return;
            closeTools();
        }
    }

    // 普通模式紧贴信息区按钮的右侧，窗口较窄时仍留在控件上方
    public void reposition() {
        float progress = reveal.getProgress();
        if (progress <= 0f || !trigger.isShowing() || dock.isMorphing() || getParent() == null) {
            setVisible(false);
            return;
        }
        Rectangle anchor = SwingUtilities.convertRectangle(trigger, new Rectangle(trigger.getSize()), getParent());
        Rectangle bar = SwingUtilities.convertRectangle(dock.getParent(), dock.getBounds(), getParent());
        Dimension size = getPreferredSize();
        int gap = ScaleUtil.scale(6);
        int maxWidth = getParent().getWidth() - 2 * gap;
        int right = anchor.x + anchor.width + ScaleUtil.scale(3);
        int room = getParent().getWidth() - right - gap;
        boolean sidebar = dock.isInSidebar();
        boolean openSideways = sidebar && room >= ScaleUtil.scale(130);
        int width = Math.min(openSideways ? room : maxWidth, size.width);
        if (width <= 0) return;
        int height = width < size.width ? toolsLayout.layoutRows(this, width, false).height : size.height;
        int offset = Math.round(ScaleUtil.scale(14) * (1f - progress));
        int x = openSideways ? right + offset : anchor.x + anchor.width - width;
        int y;
        if (sidebar) {
            int anchorY = openSideways ? anchor.y + (anchor.height - height) / 2 : anchor.y - height - gap;
            y = Math.min(anchorY, bar.y - height - gap);
        } else {
            y = bar.y - height - gap + offset;
            if (y < gap) y = bar.y + bar.height + gap - offset;
        }
        x = Math.max(gap, Math.min(x, getParent().getWidth() - width - gap));
        y = Math.max(gap, Math.min(y, getParent().getHeight() - height - gap));
        boolean resized = getWidth() != width || getHeight() != height;
        setBounds(x, y, width, height);
        if (resized) doLayout();
        setVisible(true);
        repaint();
    }

    @Override
    public boolean contains(int x, int y) {
        return open && super.contains(x, y);
    }

    @Override
    protected boolean isPaintingOrigin() {
        return true;
    }

    @Override
    public void paintComponent(Graphics g) {
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        int width = getWidth(), height = getHeight();
        int arc = ScaleUtil.scale(34);
        Color textColor = UIStyleStorage.currUIStyle.getTextColor();
        canvas.setColor(ColorUtil.deriveAlpha(background.getBgDominantColor(), 0.96f));
        canvas.fillRoundRect(0, 0, width, height, arc, arc);
        canvas.setColor(ColorUtil.deriveAlpha(textColor, 0.09f));
        canvas.fillRoundRect(0, 0, width, height, arc, arc);
        canvas.setColor(ColorUtil.deriveAlpha(textColor, 0.24f));
        canvas.drawRoundRect(0, 0, width - 1, height - 1, arc, arc);
        canvas.dispose();
    }

    @Override
    public void paint(Graphics g) {
        float progress = reveal.getProgress();
        int width = getWidth(), height = getHeight();
        if (progress <= 0f || width <= 0 || height <= 0) return;
        if (progress >= 1f) {
            super.paint(g);
            return;
        }
        // 将按钮和滑块连同底色一起渐变，保持整个浮层的透明度一致
        if (fadeBuffer == null || fadeBuffer.getWidth() != width || fadeBuffer.getHeight() != height)
            fadeBuffer = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D layer = fadeBuffer.createGraphics();
        layer.setComposite(AlphaComposite.Clear);
        layer.fillRect(0, 0, width, height);
        layer.setComposite(AlphaComposite.SrcOver);
        super.paint(layer);
        layer.dispose();

        Graphics2D canvas = (Graphics2D) g.create();
        GraphicsUtil.srcOver(canvas, progress);
        canvas.drawImage(fadeBuffer, 0, 0, null);
        canvas.dispose();
    }
}
