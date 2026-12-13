package net.doge.ui.theme.editor;

import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.panel.CustomPanel;

import java.awt.*;
import java.awt.image.BufferedImage;

import static net.doge.i18n.I18n.getText;

// 使用同一份草稿预览列表选中、歌词、悬浮底栏及其文字层次
public final class ThemePreviewPanel extends CustomPanel {
    public ThemeColors colors;
    public BufferedImage cover;
    private double opacity;

    public void update(ThemeColors palette, double opacity) {
        colors = palette;
        this.opacity = opacity;
        repaint();
    }

    @Override
    public void paintComponent(Graphics graphics) {
        if (colors == null) return;
        Graphics2D g = GraphicsUtil.text(graphics.create());
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int w = getWidth(), h = getHeight(), p = ScaleUtil.scale(16);
            g.clip(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, p * 2, p * 2));
            g.setColor(colors.background);
            g.fillRect(0, 0, w, h);
            if (cover != null) {
                g.drawImage(cover, 0, 0, w, h, null);
                g.setColor(ColorContrast.alpha(colors.background, .52));
                g.fillRect(0, 0, w, h);
            }
            g.setFont(Fonts.NORMAL.deriveFont(Font.BOLD));
            g.setColor(colors.border);
            g.drawRoundRect(0, 0, w - 1, h - 1, p * 2, p * 2);
            g.setColor(colors.text);
            g.drawString("LightMusic", p, 2 * p);
            g.setColor(colors.surface);
            g.fillRoundRect(p, 3 * p, w - 2 * p, 5 * p, p, p);
            g.setColor(colors.selection);
            g.fillRoundRect(p + 5, 3 * p + 5, w - 2 * p - 10, 2 * p, p, p);
            g.setColor(colors.playing);
            g.drawString(getText("theme.nowPlaying"), 2 * p, 3 * p + 5 + p * 4 / 3);
            g.setFont(Fonts.NORMAL);
            g.setColor(colors.secondary);
            g.drawString("02    Afterglow", 2 * p, 7 * p);
            g.setColor(colors.lyric);
            g.drawString("Every shade of blue", p, h / 2);
            g.setColor(colors.highlight);
            g.setFont(Fonts.NORMAL.deriveFont(Font.BOLD, Fonts.NORMAL.getSize() * 1.18f));
            g.drawString("A song for you", p, h / 2 + 2 * p);
            g.setColor(colors.subLyric);
            g.setFont(Fonts.NORMAL);
            g.drawString(getText("theme.sample"), p, h / 2 + 4 * p);
            g.setColor(ColorContrast.alpha(colors.overlay, opacity));
            g.fillRoundRect(p, h - 5 * p, w - 2 * p, 4 * p, p * 2, p * 2);
            g.setColor(colors.border);
            g.drawRoundRect(p, h - 5 * p, w - 2 * p, 4 * p, p * 2, p * 2);
            g.setColor(colors.text);
            g.drawString("01:28    /    03:54", p * 2, h - 3 * p);
            g.setColor(colors.track);
            g.fillRoundRect(2 * p, h - 2 * p, w - 4 * p, 4, 4, 4);
            g.setColor(colors.played);
            g.fillRoundRect(2 * p, h - 2 * p, (w - 4 * p) * 3 / 8, 4, 4, 4);
        } finally {
            g.dispose();
        }
    }
}
