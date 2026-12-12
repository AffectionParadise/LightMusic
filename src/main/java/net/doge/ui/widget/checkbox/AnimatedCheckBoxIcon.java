package net.doge.ui.widget.checkbox;

import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.Theme;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.infra.image.GraphicsUtil;

import javax.swing.*;
import java.awt.*;

/**
 * 复选框和菜单共用 SVG 轨道与滑块，按选中进度平移、交叉淡化。
 */
public final class AnimatedCheckBoxIcon implements Icon {
    private final ImageIcon track, thumb;
    private final OpacityTransition selection;
    private ImageIcon idleTrack, activeTrack, idleThumb, activeThumb;

    // 列表渲染器直接传入进度，不为每个条目分配按钮或定时器
    public AnimatedCheckBoxIcon() {
        track = ThemeIcon.load("form.track", 44);
        thumb = ThemeIcon.load("form.circle", 18);
        selection = null;
        updateTheme();
    }

    public AnimatedCheckBoxIcon(AbstractButton button) {
        boolean compact = button instanceof JMenuItem;
        track = ThemeIcon.load("form.track", compact ? 34 : 44);
        thumb = ThemeIcon.load("form.circle", compact ? 14 : 18);
        selection = new OpacityTransition(button);
        selection.transitionTo(button.isSelected());
        button.addItemListener(e -> selection.transitionTo(button.isSelected()));
        updateTheme();
    }

    // 只在主题切换时着色，选中时保持滑块与轨道的对比度
    public void updateTheme() {
        Theme theme = ThemeManager.displayed();
        Color selected = theme.getSelectedColor();
        Color icon = theme.getIconColor();
        idleTrack = ThemeIcon.dye(track, theme.getTextColor());
        activeTrack = ThemeIcon.dye(track, selected);
        idleThumb = ThemeIcon.dye(thumb, icon);
        activeThumb = ThemeIcon.dye(thumb, theme.palette().onAccent);
    }

    @Override
    public void paintIcon(Component component, Graphics g, int x, int y) {
        paintProgress(component, g, x, y, selection == null ? 0 : selection.getProgress());
    }

    public void paintProgress(Component component, Graphics g, int x, int y, float progress) {
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        Composite composite = canvas.getComposite();
        float opacity = composite instanceof AlphaComposite ? ((AlphaComposite) composite).getAlpha() : 1f;
        if (!component.isEnabled()) opacity *= 0.5f;
        GraphicsUtil.srcOver(canvas, opacity * .24f);
        idleTrack.paintIcon(component, canvas, x, y);
        if (progress > 0f) {
            GraphicsUtil.srcOver(canvas, opacity * .84f * progress);
            activeTrack.paintIcon(component, canvas, x, y);
        }

        // 左右布局共用同一个动画进度，端点处保持等距
        float offset = component.getComponentOrientation().isLeftToRight() ? progress : 1f - progress;
        int gap = (getIconHeight() - thumb.getIconHeight()) / 2;
        canvas.translate(x + gap + (getIconWidth() - getIconHeight()) * offset, y + gap);
        canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        float mix = activeThumb == idleThumb ? 0 : progress;
        if (mix < 1) {
            GraphicsUtil.srcOver(canvas, opacity * .94f * (1 - mix));
            idleThumb.paintIcon(component, canvas, 0, 0);
        }
        if (mix > 0) {
            GraphicsUtil.srcOver(canvas, opacity * .94f * mix);
            activeThumb.paintIcon(component, canvas, 0, 0);
        }
        canvas.dispose();
    }

    @Override
    public int getIconWidth() {
        return track.getIconWidth();
    }

    @Override
    public int getIconHeight() {
        return track.getIconHeight();
    }
}
