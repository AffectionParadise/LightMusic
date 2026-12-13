package net.doge.ui.widget.menu;

import lombok.Getter;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.UiAppearance;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.menu.ui.CustomMenuItemUI;
import net.doge.ui.widget.menu.ui.CustomPopupMenuUI;
import net.doge.ui.widget.tooltip.CustomToolTip;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseEvent;

/**
 * @author Doge
 * @description 自定义菜单项
 * @date 2020/12/13
 */
public class CustomMenuItem extends JMenuItem implements ExtendedOpacitySupported {
    private boolean dangerous;

    public void setDangerous(boolean dangerous) {
        this.dangerous = dangerous;
        repaint();
    }

    @Override
    public Color getForeground() {
        if (dangerous && isEnabled()) return ThemeManager.colors().error;
        if (isEnabled() && isSelected() && !(this instanceof CustomCheckBoxMenuItem))
            return ThemeManager.colors().accent;
        return super.getForeground();
    }

    private final OpacityTransition hover = new OpacityTransition(this);
    private static final int HORIZONTAL_INSET = ScaleUtil.scale(6);
    private static final int VERTICAL_INSET = ScaleUtil.scale(2);
    @Getter
    private float extendedOpacity = 1f;
    static final HDEmptyBorder BORDER = new HDEmptyBorder(6, 10, 6, 10);

    public CustomMenuItem() {
        this(null);
    }

    public CustomMenuItem(String text) {
        super(text);
        init();
    }

    private void init() {
        UiAppearance.track(this);
        setFont(Fonts.NORMAL);
        setIconTextGap(ScaleUtil.scale(10));
        setForeground(ThemeManager.target().text);
        // 菜单模型同时处理鼠标、拖动和键盘导航，避免进入和退出事件独立控制动画。
        addChangeListener(e -> transitionDrawBg(isArmed()));
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing())
                hover.jumpTo(false);
        });
    }

    @Override
    public void updateUI() {
        setUI(new CustomMenuItemUI());
        setBorder(BORDER);
        setOpaque(false);
    }

    public void transitionDrawBg(boolean active) {
        if (CustomPopupMenuUI.animated(this)) return;
        if (!isEnabled() || !isShowing()) hover.jumpTo(false);
        else hover.transitionTo(active);
    }

    @Override
    public void setExtendedOpacity(float extendedOpacity) {
        this.extendedOpacity = extendedOpacity;
        repaint();
    }

    @Override
    public void setTreeExtendedOpacity(float extendedOpacity) {
        SwingUtil.setTreeExtendedOpacity(this, extendedOpacity);
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (!CustomPopupMenuUI.animated(this)) paintHighlight(g, this, extendedOpacity * hover.getProgress());
        GraphicsUtil.srcOver(g, extendedOpacity);
        super.paintComponent(GraphicsUtil.text(g));
    }

    // 普通菜单项和子菜单入口共用同一块悬停背景。
    static void paintHighlight(Graphics g, JMenuItem item, float opacity) {
        if (opacity <= 0f) return;
        Graphics2D background = GraphicsUtil.setup(g.create());
        try {
            background.setColor(item.getModel().isPressed() ? ThemeManager.colors().pressed : ThemeManager.colors().hover);
            GraphicsUtil.srcOver(background, opacity);
            int arc = ScaleUtil.scale(10);
            background.fillRoundRect(HORIZONTAL_INSET, VERTICAL_INSET, item.getWidth() - 2 * HORIZONTAL_INSET,
                    item.getHeight() - 2 * VERTICAL_INSET, arc, arc);
        } finally {
            background.dispose();
        }
    }

    @Override
    protected void processMouseEvent(MouseEvent event) {
        if (!MenuCoordinator.defer(this, event)) super.processMouseEvent(event);
    }

    // 菜单项保留统一点击高度，大字体按实际字高扩展。
    static Dimension rowSize(Dimension size) {
        if (size != null) size.height = Math.max(size.height, ScaleUtil.scale(36));
        return size;
    }

    @Override
    public Dimension getPreferredSize() {
        return rowSize(super.getPreferredSize());
    }

    @Override
    public JToolTip createToolTip() {
        return CustomToolTip.forComponent(this);
    }
}
