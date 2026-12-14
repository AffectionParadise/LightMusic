package net.doge.ui.widget.button;

import lombok.Getter;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.IconSizes;
import net.doge.ui.theme.Theme;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.base.BaseButton;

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

    public static NavigationButton create(String title, String iconKey, boolean secondary) {
        int iconSize = secondary ? IconSizes.SECONDARY_NAVIGATION : IconSizes.PRIMARY_NAVIGATION;
        NavigationButton button = new NavigationButton(title, ThemeIcon.load(iconKey, iconSize), secondary);
        button.setFocusable(false);
        button.setIconTextGap(ScaleUtil.scale(secondary ? 7 : 9));
        int vertical = secondary ? 6 : 7;
        int horizontal = secondary ? 9 : 11;
        button.setBorder(new HDEmptyBorder(vertical, horizontal, vertical, horizontal));
        return button;
    }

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
        updateTheme(ThemeManager.displayed());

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
    public void updateTheme(Theme theme) {
        setForeground(theme.getTextColor());
        setBackground(theme.palette().selection);
        Color color = theme.getIconColor();
        if (sourceIcon != null && !color.equals(iconColor)) {
            iconColor = color;
            setIcon(ThemeIcon.dye(sourceIcon, color));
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

    // 容器移动的选中背景与按钮自身的悬停背景共用同一轮廓。
    public void paintSelectionBackground(Graphics2D canvas, int width, int height, float opacity) {
        GraphicsUtil.srcOver(canvas, extendedOpacity * opacity);
        canvas.setColor(getBackground());
        int radius = ScaleUtil.scale(8);
        int gap = ScaleUtil.scale(2);
        if (Math.abs(width - height) <= 1) CustomButton.paintMask(canvas, width, height, radius);
        else canvas.fillRoundRect(0, gap, width, height - 2 * gap, radius, radius);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        float progress = selection.getProgress();
        float hoverProgress = hover.getProgress();
        if (!underline && hoverProgress > 0 && progress < 1f)
            paintSelectionBackground(canvas, getWidth(), getHeight(), .3f * hoverProgress * (1f - progress));
        float brightness = underline ? Math.max(progress, 0.35f * hoverProgress) : progress;
        GraphicsUtil.srcOver(canvas, extendedOpacity * (0.75f + 0.25f * brightness));
        super.paintComponent(canvas);
        canvas.dispose();
    }
}
