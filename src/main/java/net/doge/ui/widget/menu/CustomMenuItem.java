package net.doge.ui.widget.menu;

import net.doge.ui.UiAppearance;
import lombok.Getter;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.menu.ui.CustomMenuItemUI;
import net.doge.ui.widget.tooltip.CustomToolTip;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;

/**
 * @author Doge
 * @description 自定义菜单项
 * @date 2020/12/13
 */
public class CustomMenuItem extends JMenuItem implements ExtendedOpacitySupported {
    private final OpacityTransition hover = new OpacityTransition(this);
    private static final int HORIZONTAL_INSET = ScaleUtil.scale(6);
    private static final int VERTICAL_INSET = ScaleUtil.scale(2);
    @Getter
    private float extendedOpacity = 1f;
    static final HDEmptyBorder BORDER = new HDEmptyBorder(6, 4, 6, 4);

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
        paintHighlight(g, this, extendedOpacity * hover.getProgress());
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
    public JToolTip createToolTip() {
        return CustomToolTip.forComponent(this);
    }
}
