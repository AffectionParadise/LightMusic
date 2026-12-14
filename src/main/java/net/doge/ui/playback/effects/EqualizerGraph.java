package net.doge.ui.playback.effects;

import java.util.Locale;

import net.doge.playback.audio.AudioEffectSettings;
import net.doge.playback.audio.AudioEffectSettings.Equalizer;
import net.doge.playback.audio.EqualizerResponse;
import net.doge.ui.theme.Theme;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;

import java.awt.*;
import java.awt.geom.Path2D;

import static net.doge.playback.audio.AudioEffectSettings.Parameter.*;

// 在对数频轴上绘制均衡器组合响应，图表只读取音效参数。
public final class EqualizerGraph extends CustomPanel {
    private final AudioEffectSettings settings;
    private int activeBand = -1;

    // 拖动十段均衡器时强调对应频点。
    public void setActiveBand(int band) {
        activeBand = band;
        repaint();
    }

    public EqualizerGraph(AudioEffectSettings settings) {
        this.settings = settings;
    }

    @Override
    public void paintComponent(Graphics g) {
        Theme theme = ThemeManager.displayed();
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        canvas.setFont(Fonts.NORMAL_TINY);
        canvas.setColor(ColorUtil.deriveAlpha(theme.getTextColor(), .07f));
        int arc = ScaleUtil.scale(9);
        canvas.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
        int left = ScaleUtil.scale(42), right = getWidth() - ScaleUtil.scale(16);
        int top = ScaleUtil.scale(13), bottom = getHeight() - ScaleUtil.scale(23);
        Equalizer eq = settings.getEqualizer();
        EqualizerResponse response = new EqualizerResponse(eq, eq.parametric);
        double[] gains = new double[161];
        double range = 12;
        for (int i = 0; i < gains.length; i++) {
            gains[i] = response.gainAt(EqualizerResponse.frequencyAt(i / (gains.length - 1.0)));
            range = Math.max(range, Math.abs(gains[i]));
        }
        int limit = (int) Math.ceil(range / 6) * 6;
        for (int db : new int[]{limit, limit / 2, 0, -limit / 2, -limit}) {
            int y = gainY(db, top, bottom, limit);
            canvas.setColor(ColorUtil.deriveAlpha(theme.getTextColor(), db == 0 ? .45f : .17f));
            canvas.drawLine(left, y, right, y);
            canvas.setColor(ColorUtil.deriveAlpha(theme.getTextColor(), .75f));
            canvas.drawString(signed(db) + (db == 0 ? " dB" : ""), ScaleUtil.scale(7), y + ScaleUtil.scale(4));
        }
        for (int hz : new int[]{20, 100, 1000, 10000}) {
            int x = frequencyX(hz, left, right);
            canvas.setColor(ColorUtil.deriveAlpha(theme.getTextColor(), .17f));
            canvas.drawLine(x, top, x, bottom);
            canvas.setColor(ColorUtil.deriveAlpha(theme.getTextColor(), .75f));
            canvas.drawString(frequency(hz), x, getHeight() - ScaleUtil.scale(6));
        }
        canvas.setColor(ColorUtil.deriveAlpha(theme.getSliderColor(), settings.enabled(ENABLED) && settings.enabled(EQUALIZER) ? 1 : .55f));
        canvas.setStroke(new BasicStroke(ScaleUtil.scale(2)));
        Path2D line = new Path2D.Double();
        line.moveTo(left, gainY(gains[0], top, bottom, limit));
        for (int i = 1; i < gains.length; i++)
            line.lineTo(left + (right - left) * i / (gains.length - 1.0), gainY(gains[i], top, bottom, limit));
        canvas.draw(line);
        for (int i = 0; i < (eq.parametric ? eq.parametricGains.length : eq.gains.length); i++) {
            int x = frequencyX(eq.parametric ? eq.frequencies[i] : AudioEffectSettings.GRAPHIC_FREQUENCIES[i], left, right);
            int y = gainY(eq.parametric ? eq.parametricGains[i] : eq.gains[i], top, bottom, limit);
            boolean active = !eq.parametric && i == activeBand;
            canvas.setColor(active ? ThemeManager.colors().accent : ColorUtil.deriveAlpha(theme.getSliderColor(), .57f));
            int radius = ScaleUtil.scale(active ? 5 : 2);
            if (active) canvas.fillOval(x - radius, y - radius, 2 * radius, 2 * radius);
            else canvas.drawOval(x - radius, y - radius, 2 * radius, 2 * radius);
        }
        canvas.dispose();
    }

    private int gainY(double gain, int top, int bottom, int limit) {
        return top + (int) Math.round((limit - gain) * (bottom - top) / (2 * limit));
    }

    private int frequencyX(double hz, int left, int right) {
        return left + (int) Math.round(Math.log(hz / 20.0) / Math.log(1000) * (right - left));
    }

    // 为正增益或升调标上正号。
    public static String signed(int value) {
        return value > 0 ? "+" + value : Integer.toString(value);
    }

    // 频率轴和滑杆沿用相同的千赫兹标记。
    public static String frequency(int hz) {
        return hz >= 1000 ? String.format(Locale.ROOT, "%.1fk", hz / 1000.0) : Integer.toString(hz);
    }
}
