package net.doge.ui.widget.slider.ui;

import net.doge.infra.image.ImageSampling;
import net.doge.infra.image.ImageUtil;
import net.doge.infra.resources.manager.LMIconManager;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import javax.swing.event.ChangeListener;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.Objects;

/**
 * 统一滑块的焦点外观，同时保留键盘操作。
 */
public class FocuslessSliderUI extends BasicSliderUI {
    private BufferedImage thumb;
    private Color fillColor, outlineColor;
    private int initial;
    private boolean dragging, pointerFocus;
    private Window window;
    private final WindowAdapter lost = new WindowAdapter() {
        @Override
        public void windowLostFocus(WindowEvent event) {
            if (slider instanceof CustomSlider) ((CustomSlider) slider).cancelDrag();
            else cancelDrag();
        }
    };

    public FocuslessSliderUI(JSlider slider) {
        super(slider);
    }

    @Override
    protected Dimension getThumbSize() {
        int size = ScaleUtil.scale(20);
        return new Dimension(size, size);
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        Dimension size = super.getPreferredSize(c);
        if (slider.getOrientation() == JSlider.HORIZONTAL) size.height = Math.max(size.height, ScaleUtil.scale(32));
        else size.width = Math.max(size.width, ScaleUtil.scale(32));
        return size;
    }

    public void repaintThumb() {
        if (thumbRect == null) return;
        int pad = ScaleUtil.scale(4);
        slider.repaint(thumbRect.x - pad, thumbRect.y - pad, thumbRect.width + 2 * pad, thumbRect.height + 2 * pad);
    }

    // 只刷新旧、新滑块之间的轨道和光晕，避免每次进度变化重绘整个控件。
    @Override
    protected ChangeListener createChangeListener(JSlider bar) {
        return e -> {
            Rectangle dirty = new Rectangle(thumbRect);
            calculateThumbLocation();
            dirty.add(thumbRect);
            int pad = ScaleUtil.scale(4);
            dirty.grow(pad, pad);
            bar.repaint(dirty);
        };
    }

    // 吸附间隔以滑条最小值为起点，横纵方向共用相同的边界规则。
    private int valueAt(MouseEvent e) {
        int value = slider.getOrientation() == JSlider.VERTICAL ? valueForYPosition(e.getY()) : valueForXPosition(e.getX());
        int min = slider.getMinimum();
        int step = slider.getSnapToTicks() ? Math.max(1, slider.getMinorTickSpacing()) : 1;
        return Math.max(min, Math.min(slider.getMaximum(), min + Math.round((value - min) / (float) step) * step));
    }

    protected void preview(MouseEvent event, int value, boolean adjusting) {}
    protected void hidePreview() {}

    private void hover(boolean active) {
        if (slider instanceof CustomSlider) ((CustomSlider) slider).hover(active);
    }

    // 统一捕获拖动，只有发起拖动的控件可以结束共享音量模型上的操作。
    @Override
    protected TrackListener createTrackListener(JSlider bar) {
        return new TrackListener() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!bar.isEnabled() || !SwingUtilities.isLeftMouseButton(e) || bar.getValueIsAdjusting()) return;
                pointerFocus = true;
                bar.requestFocusInWindow();
                if (e.getClickCount() == 2 && bar instanceof CustomSlider) {
                    Integer neutral = ((CustomSlider) bar).neutral();
                    if (neutral != null && thumbRect.contains(e.getPoint())) {
                        bar.setValue(neutral);
                        return;
                    }
                }
                initial = bar.getValue();
                dragging = true;
                window = SwingUtilities.getWindowAncestor(bar);
                if (window != null) window.addWindowFocusListener(lost);
                bar.setToolTipText(null);
                bar.setValueIsAdjusting(true);
                move(e);
            }

            private void move(MouseEvent e) {
                if (!dragging || !bar.isEnabled()) return;
                bar.setValue(valueAt(e));
                preview(e, bar.getValue(), true);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                move(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (!dragging || !SwingUtilities.isLeftMouseButton(e)) return;
                move(e);
                finishDrag(false);
                hover(bar.contains(e.getPoint()));
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                hover(true);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                if (bar.isEnabled() && !dragging) preview(e, valueAt(e), false);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover(false);
                if (!dragging) hidePreview();
            }
        };
    }

    private void finishDrag(boolean cancel) {
        if (!dragging) return;
        dragging = false;
        if (window != null) window.removeWindowFocusListener(lost);
        window = null;
        if (cancel) slider.setValue(initial);
        slider.setValueIsAdjusting(false);
        hidePreview();
        repaintThumb();
    }

    public void cancelDrag() {
        finishDrag(true);
        hover(false);
        hidePreview();
    }

    @Override
    protected FocusListener createFocusListener(JSlider bar) {
        return new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                repaintThumb();
            }

            @Override
            public void focusLost(FocusEvent event) {
                pointerFocus = false;
                repaintThumb();
            }
        };
    }

    @Override
    public void uninstallUI(JComponent c) {
        if (dragging && c instanceof CustomSlider) ((CustomSlider) c).cancelDrag();
        else finishDrag(true);
        super.uninstallUI(c);
    }

    // 三层低透明度外晕，无需为每帧分配模糊位图。
    protected final void paintFilledTrack(Graphics2D canvas, Color color, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        int arc = Math.min(width, height);
        canvas.setColor(color);
        if (slider.isEnabled()) {
            for (int i = 3; i > 0; i--) {
                int spread = ScaleUtil.scale(i);
                GraphicsUtil.srcOver(canvas, .12f / i);
                canvas.fillRoundRect(x - spread, y - spread, width + spread * 2, height + spread * 2,
                        arc + spread * 2, arc + spread * 2);
            }
        }
        GraphicsUtil.srcOver(canvas, slider.isEnabled() ? 1f : .32f);
        canvas.fillRoundRect(x, y, width, height, arc, arc);
    }

    // 视觉直径独立于命中范围，时间条与音量条可以使用更小的圆点。
    protected int restingDiameter() {
        return 14;
    }

    // 悬停和拖动时仅改变直径，圆心始终对齐当前值。
    protected final int thumbDiameter() {
        float hover = slider instanceof CustomSlider control ? control.hoverProgress() : 0;
        return restingDiameter() + (dragging ? 4 : Math.round(2 * hover));
    }

    protected record Thumb(double x, double y, double diameter, int pixels) {}

    // 先确定唯一的设备像素直径，再分别对齐两轴的左上边界，奇数直径落在半像素圆心。
    protected final Thumb thumbBounds(Graphics2D canvas) {
        var tx = canvas.getTransform();
        double x = thumbRect.getCenterX(), y = thumbRect.getCenterY();
        int size = ScaleUtil.scale(thumbDiameter());
        double scale = tx.getScaleX();
        if (scale <= 0 || scale > 4 || tx.getShearX() != 0 || tx.getShearY() != 0
                || Math.abs(tx.getScaleY() - scale) > 1e-6) return new Thumb(x, y, size, size);
        int pixels = ImageSampling.pixels(size, scale);
        double radius = pixels / 2d;
        x = (Math.round(x * scale + tx.getTranslateX() - radius) + radius - tx.getTranslateX()) / scale;
        y = (Math.round(y * scale + tx.getTranslateY() - radius) + radius - tx.getTranslateY()) / scale;
        return new Thumb(x, y, pixels / scale, pixels);
    }

    // 禁用态圆点半透明，先从轨道裁掉其内部，避免填充和零刻度透出。
    protected final Graphics2D trackCanvas(Graphics graphics) {
        Graphics2D canvas = GraphicsUtil.setup(graphics.create());
        if (!slider.isEnabled()) {
            Thumb dot = thumbBounds(canvas);
            double r = (dot.pixels - 1) * dot.diameter / (2 * dot.pixels);
            Area visible = new Area(new Rectangle(0, 0, slider.getWidth(), slider.getHeight()));
            visible.subtract(new Area(new Ellipse2D.Double(dot.x - r, dot.y - r, r * 2, r * 2)));
            canvas.clip(visible);
        }
        return canvas;
    }

    // 在同一张高分辨率 SVG 遮罩内合成填充和描边，避免边缘像素被两次叠加。
    private BufferedImage thumbImage(int pixels, Color fill, Color border) {
        if (thumb != null && thumb.getWidth() == pixels && fill.equals(fillColor)
                && Objects.equals(border, outlineColor)) return thumb;
        int size = pixels * (pixels <= 32 ? 4 : 2);
        BufferedImage layer = ImageUtil.dye(LMIconManager.raster("form.circle", size), fill);
        if (border != null) {
            Graphics2D g = layer.createGraphics();
            try {
                g.setComposite(AlphaComposite.SrcAtop);
                g.drawImage(ImageUtil.dye(LMIconManager.raster("form.ring", size), border), 0, 0, null);
            } finally {
                g.dispose();
            }
        }
        thumb = ImageSampling.resize(layer, pixels, pixels);
        fillColor = fill;
        outlineColor = border;
        return thumb;
    }

    protected final void paintThumbIcon(Graphics g, Color fill, Color border, float opacity) {
        paintThumbIcon(g, fill, border, opacity, thumbBounds((Graphics2D) g));
    }

    // 回放条的辉光、禁用时的镂空和实际圆点共用同一组坐标。
    protected final void paintThumbIcon(Graphics g, Color fill, Color border, float opacity, Thumb dot) {
        if (slider.hasFocus() && !pointerFocus) border = ThemeManager.colors().focus;
        Graphics2D canvas = GraphicsUtil.srcOver(g.create(), slider.isEnabled() ? opacity : .32f);
        try {
            canvas.translate(dot.x - dot.diameter / 2, dot.y - dot.diameter / 2);
            canvas.scale(dot.diameter / dot.pixels, dot.diameter / dot.pixels);
            canvas.drawImage(thumbImage(dot.pixels, fill, border), 0, 0, null);
        } finally {
            canvas.dispose();
        }
    }

    @Override
    public final void paintFocus(Graphics g) {
        // 轨道和滑块已经提供状态反馈，无须额外绘制焦点框。
    }
}
