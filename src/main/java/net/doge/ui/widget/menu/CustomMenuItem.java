package net.doge.ui.widget.menu;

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
    private final int HORIZONTAL_INSET = ScaleUtil.scale(6);
    private final int VERTICAL_INSET = ScaleUtil.scale(2);
    @Getter
    private float extendedOpacity = 1f;
    private static final HDEmptyBorder BORDER = new HDEmptyBorder(6, 4, 6, 4);

    public CustomMenuItem() {
        this(null);
    }

    public CustomMenuItem(String text) {
        super(text);
        init();
    }

    private void init() {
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
        float progress = hover.getProgress();
        if (progress > 0f) {
            // 背景抗锯齿和分数度量只作用在副本上，文字始终使用相同的字形位置。
            Graphics2D background = GraphicsUtil.setup(g.create());
            try {
                background.setColor(getModel().isPressed() ? ThemeManager.colors().pressed : ThemeManager.colors().hover);
                GraphicsUtil.srcOver(background, extendedOpacity * progress);
                int arc = ScaleUtil.scale(10);
                background.fillRoundRect(HORIZONTAL_INSET, VERTICAL_INSET, getWidth() - 2 * HORIZONTAL_INSET,
                        getHeight() - 2 * VERTICAL_INSET, arc, arc);
            } finally {
                background.dispose();
            }
        }
        GraphicsUtil.srcOver(g, extendedOpacity);
        super.paintComponent(g);
    }

    @Override
    public JToolTip createToolTip() {
        return CustomToolTip.forComponent(this);
    }
}
