package net.doge.ui.widget.checkbox;

import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.entity.core.ui.UIStyle;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.util.ui.ColorUtil;
import net.doge.util.ui.GraphicsUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * 为复选框和勾选菜单项绘制同样的胶囊轨道和滑动圆点。
 */
public final class AnimatedCheckBoxIcon implements Icon {
    private static final Shape TRACK = new RoundRectangle2D.Float(0.5f, 0.5f, 43f, 25f, 25f, 25f);
    private static final Shape THUMB = new Ellipse2D.Float(0f, 0f, 18f, 18f);
    private final int width, height;
    private final OpacityTransition selection;
    private Color trackColor;
    private Color selectedTrack;
    private Color thumb;
    private Color selectedThumb;

    public AnimatedCheckBoxIcon(AbstractButton button) {
        boolean compact = button instanceof JMenuItem;
        width = ScaleUtil.scale(compact ? 34 : 44);
        height = ScaleUtil.scale(compact ? 20 : 26);
        selection = new OpacityTransition(button);
        selection.transitionTo(button.isSelected());
        button.addItemListener(e -> selection.transitionTo(button.isSelected()));
        updateStyle();
    }

    // 主题切换时重新着色，保留当前动画进度
    public void updateStyle() {
        UIStyle style = UIStyleStorage.currUIStyle;
        trackColor = style.getTextColor();
        selectedTrack = style.getSelectedColor();
        thumb = style.getIconColor();
        double trackBrightness = ColorUtil.luminance(selectedTrack);
        double thumbBrightness = ColorUtil.luminance(thumb);
        selectedThumb = thumb;
        if (Math.abs(trackBrightness - thumbBrightness) < .42)
            selectedThumb = trackBrightness >= .5 ? ColorUtil.darker(thumb, .85f) : ColorUtil.brighter(thumb, .85f);
    }

    @Override
    public void paintIcon(Component component, Graphics g, int x, int y) {
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        Composite composite = canvas.getComposite();
        float opacity = composite instanceof AlphaComposite ? ((AlphaComposite) composite).getAlpha() : 1f;
        if (!component.isEnabled()) opacity *= 0.5f;
        canvas.translate(x, y);
        canvas.scale(width / 44.0, height / 26.0);
        float progress = selection.getProgress();
        GraphicsUtil.srcOver(canvas, opacity * .24f);
        canvas.setColor(trackColor);
        canvas.fill(TRACK);

        if (progress > 0f) {
            GraphicsUtil.srcOver(canvas, opacity * .84f * progress);
            canvas.setColor(selectedTrack);
            canvas.fill(TRACK);
        }

        // 圆点位置和选中颜色共用同一进度，快速反向切换时平滑接续
        float offset = component.getComponentOrientation().isLeftToRight() ? progress : 1f - progress;
        canvas.translate(4f + 18f * offset, 4f);
        GraphicsUtil.srcOver(canvas, opacity * .94f);
        canvas.setColor(thumbColor(progress));
        canvas.fill(THUMB);
        canvas.dispose();
    }

    @Override
    public int getIconWidth() {
        return width;
    }

    @Override
    public int getIconHeight() {
        return height;
    }

    // 选中时让圆点与主题高亮保持对比
    private Color thumbColor(float progress) {
        if (progress <= 0f) return thumb;
        if (progress >= 1f) return selectedThumb;
        float rest = 1f - progress;
        return new Color(Math.round(thumb.getRed() * rest + selectedThumb.getRed() * progress),
                Math.round(thumb.getGreen() * rest + selectedThumb.getGreen() * progress),
                Math.round(thumb.getBlue() * rest + selectedThumb.getBlue() * progress));
    }
}
