package net.doge.ui.widget.button;

import lombok.Getter;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.entity.core.ui.UIStyle;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.base.BaseButton;
import net.doge.util.core.img.ImageUtil;
import net.doge.util.ui.ColorUtil;
import net.doge.util.ui.GraphicsUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.HierarchyEvent;

public final class NavigationButton extends BaseButton implements ExtendedOpacitySupported {
    @Getter
    private final boolean underline;
    private final ImageIcon sourceIcon;
    private final OpacityTransition selection = new OpacityTransition(this);
    private final OpacityTransition hover = new OpacityTransition(this);
    private Color iconColor;
    @Getter
    private float extendedOpacity = 1f;

    public NavigationButton(String text, ImageIcon icon, boolean underline) {
        super(text, icon);
        this.underline = underline;
        sourceIcon = icon;
        setFocusable(true);
        setRolloverEnabled(true);
        setFont(Fonts.NAVIGATION);
        setHorizontalAlignment(SwingConstants.LEADING);
        setIconTextGap(ScaleUtil.scale(8));
        int verticalPadding = underline ? 7 : 9;
        setBorder(new HDEmptyBorder(verticalPadding, 9, verticalPadding, 9));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        updateStyle(UIStyleStorage.currUIStyle);

        addItemListener(e -> selection.transitionTo(isSelected()));
        addChangeListener(e -> updateHover());
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                updateHover();
            }

            @Override
            public void focusLost(FocusEvent e) {
                updateHover();
            }
        });
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing()) {
                getModel().setRollover(false);
                hover.transitionTo(false);
            }
        });
    }

    // 使用主题颜色绘制文字、图标和选中标记
    public void updateStyle(UIStyle style) {
        setForeground(style.getTextColor());
        setBackground(ColorUtil.deriveAlpha(style.getSelectedColor(), 0.32f));
        Color color = style.getIconColor();
        if (sourceIcon != null && !color.equals(iconColor)) {
            iconColor = color;
            setIcon(ImageUtil.dye(sourceIcon, color));
        }
    }

    // 鼠标悬停和键盘焦点使用同一种渐变反馈
    private void updateHover() {
        hover.transitionTo(isShowing() && (getModel().isRollover() || isFocusOwner()));
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    public void setExtendedOpacity(float extendedOpacity) {
        this.extendedOpacity = extendedOpacity;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        float progress = selection.getProgress();
        float hoverProgress = hover.getProgress();
        if (!underline) {
            float backgroundOpacity = progress + 0.3f * hoverProgress * (1f - progress);
            if (backgroundOpacity > 0f) {
                GraphicsUtil.srcOver(canvas, extendedOpacity * backgroundOpacity);
                canvas.setColor(getBackground());
                int radius = ScaleUtil.scale(8);
                int gap = ScaleUtil.scale(2);
                canvas.fillRoundRect(0, gap, getWidth(), getHeight() - 2 * gap, radius, radius);
            }
        }
        float brightness = underline ? Math.max(progress, 0.35f * hoverProgress) : progress;
        GraphicsUtil.srcOver(canvas, extendedOpacity * (0.75f + 0.25f * brightness));
        super.paintComponent(canvas);
        canvas.dispose();
    }
}
