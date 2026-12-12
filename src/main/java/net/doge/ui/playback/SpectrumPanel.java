package net.doge.ui.playback;

import net.doge.ui.theme.*;
import net.doge.ui.theme.color.ColorContrast;

import lombok.Getter;
import net.doge.playback.audio.SpectrumConstants;
import net.doge.playback.MusicPlayer;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.panel.base.BasePanel;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;

import java.awt.*;
import java.awt.geom.GeneralPath;

public class SpectrumPanel extends BasePanel implements ExtendedOpacitySupported {
    private final Stroke STROKE = new BasicStroke(ScaleUtil.scale(2));

    @Getter
    private float extendedOpacity = 1f;
    @Getter
    private boolean drawSpectrum;

    private final MainFrame f;
    private final Runnable onVisibilityChanged;
    private final OpacityTransition reveal = new OpacityTransition(this, this::updateReveal);
    private boolean revealed;
    private int expandedHeight;

    public SpectrumPanel(MainFrame f, Runnable onVisibilityChanged) {
        this.f = f;
        this.onVisibilityChanged = onVisibilityChanged;
        setPreferredSize(new Dimension());
        setMinimumSize(new Dimension());
        setVisible(false);
    }

    // 同步过渡频谱的布局高度和绘制透明度
    public void setRevealed(boolean revealed, boolean animate) {
        this.revealed = revealed;
        if (revealed && !isVisible()) {
            setVisible(true);
        }
        if (animate && !ThemeManager.reduceMotion) reveal.transitionTo(revealed);
        else reveal.jumpTo(revealed);
        updateReveal();
    }

    private void updateReveal() {
        float progress = reveal.getProgress();
        int height = Math.round(SpectrumConstants.VIEW_HEIGHT * progress);
        boolean visible = revealed || progress > 0f;
        if (expandedHeight != height || isVisible() != visible) {
            if (expandedHeight != height) {
                expandedHeight = height;
                Dimension size = new Dimension(0, height);
                setMinimumSize(size);
                setPreferredSize(size);
            }
            setVisible(visible);
            onVisibilityChanged.run();
        }
        repaint();
    }

    // 频段数量随时间条宽度变化，并与频谱处理器使用同一个值
    public int getBarCount() {
        int count = (getWidth() + SpectrumConstants.BAR_GAP) / (SpectrumConstants.BAR_WIDTH + SpectrumConstants.BAR_GAP);
        return Math.min(count, SpectrumConstants.NUM_BANDS);
    }

    public void setDrawSpectrum(boolean drawSpectrum) {
        this.drawSpectrum = drawSpectrum;
        repaint();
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
        float progress = reveal.getProgress();
        if (!drawSpectrum || progress <= 0f || getHeight() == 0) return;
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        try {
            canvas.scale(1, getHeight() / (double) SpectrumConstants.VIEW_HEIGHT);
            paintSpectrum(canvas, progress);
        } finally {
            canvas.dispose();
        }
    }

    private void paintSpectrum(Graphics2D g2d, float progress) {
        MusicPlayer player = f.player;
        double[] barHeights = player.getBarHeights();
        int pw = getWidth(), ph = SpectrumConstants.VIEW_HEIGHT;
        if (pw == 0 || ph == 0) return;
        int barNum = getBarCount(), barWidth = SpectrumConstants.BAR_WIDTH, barGap = SpectrumConstants.BAR_GAP;
        int viewX = (pw - barWidth * barNum - barGap * (barNum - 1)) / 2;
        GraphicsUtil.srcOver(g2d, extendedOpacity * f.specOpacity * progress);
        ThemeColors colors = ThemeManager.colors();
        Color spectrumColor = colors.spectrum;
        if (ThemeManager.spectrum == 1 && ThemeManager.albumColor() != null)
            spectrumColor = ColorContrast.ensure(ThemeManager.albumColor(), colors.background, 3);
        else if (ThemeManager.spectrum == 3) spectrumColor = colors.text;
        Paint spectrumPaint = ThemeManager.spectrum == 2
                ? new GradientPaint(0, 0, spectrumColor, pw, 0, colors.favorite) : spectrumColor;
        boolean gradient = f.specGradient && ThemeManager.spectrum < 2;

        // 频谱渐变
        Color transparentColor = ColorUtil.deriveAlpha(spectrumColor, 0);
        GradientPaint groundGP = new GradientPaint(0, 0, spectrumColor, 0, ph, transparentColor);
        LinearGradientPaint aboveGP = new LinearGradientPaint(0, 0, 0, ph, new float[]{0, 0.5f, 1f},
                new Color[]{spectrumColor, transparentColor, ColorUtil.deriveAlpha(spectrumColor, 0.3f)});

        switch (f.currSpecStyle) {
            case SpectrumConstants.GROUND:
                if (gradient) g2d.setPaint(groundGP);
                else g2d.setPaint(spectrumPaint);
                for (int i = 0; i < barNum; i++) {
                    // 得到频谱高度并绘制
                    int barHeight = (int) Math.round(barHeights[i]), arc = ScaleUtil.scale(4);
                    g2d.fillRoundRect(viewX + i * (barWidth + barGap), ph - barHeight,
                            barWidth, barHeight, arc, arc);
                }
                break;
            case SpectrumConstants.ABOVE:
                if (gradient) g2d.setPaint(aboveGP);
                else g2d.setPaint(spectrumPaint);
                for (int i = 0; i < barNum; i++) {
                    // 得到频谱高度并绘制
                    int barHeight = (int) Math.round(barHeights[i]), arc = ScaleUtil.scale(4);
                    g2d.fillRoundRect(viewX + i * (barWidth + barGap), (ph - barHeight) / 2,
                            barWidth, barHeight, arc, arc);
                }
                break;
            case SpectrumConstants.LINE:
                // 设置画笔粗细，画线段时需要
                g2d.setStroke(STROKE);
                if (gradient) g2d.setPaint(groundGP);
                else g2d.setPaint(spectrumPaint);
                for (int i = 0; i < barNum; i++) {
                    // 得到频谱高度并绘制
                    int barHeight = (int) Math.round(barHeights[i]);
                    if (i + 1 >= barNum) return;
                    int x1 = viewX + barWidth / 2 + i * (barWidth + barGap);
                    int y1 = ph - barHeight;
                    int x2 = x1 + barWidth + barGap;
                    int y2 = ph - (int) Math.round(barHeights[i + 1]);
                    if (y1 == ph && y2 == ph) continue;
                    g2d.drawLine(x1, y1, x2, y2);
                }
                break;
            case SpectrumConstants.CURVE:
                // 设置画笔粗细，画线段时需要
                g2d.setStroke(STROKE);
                if (gradient) g2d.setPaint(groundGP);
                else g2d.setPaint(spectrumPaint);
                for (int i = 0; i < barNum; i++) {
                    // 得到频谱高度并绘制
                    int barHeight = (int) Math.round(barHeights[i]);
                    if (i + 1 >= barNum) return;
                    int p1x = viewX + barWidth / 2 + i * (barWidth + barGap);
                    int p1y = ph - barHeight;
                    int p2x = p1x + barWidth + barGap;
                    int p2y = ph - (int) Math.round(barHeights[i + 1]);
                    int p3x = (p1x + p2x) / 2;
                    if (p1y == ph && p2y == ph) continue;
                    GeneralPath path = new GeneralPath();
                    path.moveTo(p1x, p1y);
                    path.curveTo(p3x, p1y, p3x, p2y, p2x, p2y);
                    g2d.draw(path);
                }
                break;
            case SpectrumConstants.HILL:
                if (gradient) g2d.setPaint(groundGP);
                else g2d.setPaint(spectrumPaint);
                for (int i = 0; i < barNum; i++) {
                    // 得到频谱高度并绘制
                    int barHeight = (int) Math.round(barHeights[i]);
                    if (i + 1 >= barNum) return;
                    int p1x = viewX + barWidth / 2 + i * (barWidth + barGap);
                    int p1y = ph - barHeight;
                    int p2x = p1x + barWidth + barGap;
                    int p2y = ph - (int) Math.round(barHeights[i + 1]);
                    Polygon polygon = new Polygon(new int[]{p1x, p1x, p2x, p2x}, new int[]{p1y, ph, ph, p2y}, 4);
                    g2d.fill(polygon);
                }
                break;
            case SpectrumConstants.WAVE:
                if (gradient) g2d.setPaint(groundGP);
                else g2d.setPaint(spectrumPaint);
                for (int i = 0; i < barNum; i++) {
                    // 得到频谱高度并绘制
                    int barHeight = (int) Math.round(barHeights[i]);
                    if (i + 1 >= barNum) return;
                    int p1x = viewX + barWidth / 2 + i * (barWidth + barGap);
                    int p1y = ph - barHeight;
                    int p2x = p1x + barWidth + barGap;
                    int p2y = ph - (int) Math.round(barHeights[i + 1]);
                    int p3x = (p1x + p2x) / 2;
                    GeneralPath path = new GeneralPath();
                    path.moveTo(p1x, p1y);
                    path.curveTo(p3x, p1y, p3x, p2y, p2x, p2y);
                    path.lineTo(p2x, ph);
                    path.lineTo(p1x, ph);
                    path.closePath();
                    g2d.fill(path);
                }
                break;
            case SpectrumConstants.SYM_HILL:
                if (gradient) g2d.setPaint(aboveGP);
                else g2d.setPaint(spectrumPaint);
                for (int i = 0; i < barNum; i++) {
                    // 得到频谱高度并绘制
                    int barHeight = (int) Math.round(barHeights[i]);
                    if (i + 1 >= barNum) return;
                    // 上半部分
                    int p1x = viewX + barWidth / 2 + i * (barWidth + barGap);
                    int p1y = (ph - barHeight) / 2;
                    int p2x = p1x + barWidth + barGap;
                    int p2y = (ph - (int) Math.round(barHeights[i + 1])) / 2;
                    Polygon polygon = new Polygon(new int[]{p1x, p1x, p2x, p2x}, new int[]{p1y, ph / 2, ph / 2, p2y}, 4);
                    g2d.fill(polygon);
                    // 下半部分
                    p1y = (ph + barHeight) / 2;
                    p2y = (ph + (int) Math.round(barHeights[i + 1])) / 2;
                    polygon = new Polygon(new int[]{p1x, p1x, p2x, p2x}, new int[]{p1y, ph / 2, ph / 2, p2y}, 4);
                    g2d.fill(polygon);
                }
                break;
            case SpectrumConstants.SYM_WAVE:
                if (gradient) g2d.setPaint(aboveGP);
                else g2d.setPaint(spectrumPaint);
                for (int i = 0; i < barNum; i++) {
                    // 得到频谱高度并绘制
                    int barHeight = (int) Math.round(barHeights[i]);
                    if (i + 1 >= barNum) return;
                    // 上半部分
                    int p1x = viewX + barWidth / 2 + i * (barWidth + barGap);
                    int p1y = (ph - barHeight) / 2;
                    int p2x = p1x + barWidth + barGap;
                    int p2y = (ph - (int) Math.round(barHeights[i + 1])) / 2;
                    int p3x = (p1x + p2x) / 2;
                    GeneralPath path = new GeneralPath();
                    path.moveTo(p1x, p1y);
                    path.curveTo(p3x, p1y, p3x, p2y, p2x, p2y);
                    path.lineTo(p2x, ph / 2);
                    path.lineTo(p1x, ph / 2);
                    path.closePath();
                    g2d.fill(path);
                    // 下半部分
                    p1y = (ph + barHeight) / 2;
                    p2y = (ph + (int) Math.round(barHeights[i + 1])) / 2;
                    p3x = (p1x + p2x) / 2;
                    path.reset();
                    path.moveTo(p1x, p1y);
                    path.curveTo(p3x, p1y, p3x, p2y, p2x, p2y);
                    path.lineTo(p2x, ph / 2);
                    path.lineTo(p1x, ph / 2);
                    path.closePath();
                    g2d.fill(path);
                }
                break;
        }
    }
}
