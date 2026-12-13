package net.doge.ui.background.animation;

import net.doge.util.core.math.MathUtil;
import net.doge.ui.background.BackgroundSettings;
import net.doge.ui.background.BackgroundScene;

import java.awt.*;
import java.awt.image.BufferedImage;

import static net.doge.ui.background.BackgroundSettings.Param.*;

// 增量推进相位，暂停、恢复和调速不会从头开始。
public final class BackgroundAnimator {
    public final AudioReactive audio = new AudioReactive();
    private long last;
    private double phase, textureTime, speed, x, y;

    // 预览使用独立时钟，取消后暂停中的主窗口仍停在原来的画面。
    public BackgroundAnimator preview() {
        BackgroundAnimator copy = new BackgroundAnimator();
        copy.phase = phase;
        copy.textureTime = textureTime;
        copy.speed = speed;
        copy.x = x;
        copy.y = y;
        return copy;
    }

    public void suspend() {
        last = 0;
    }

    public double phase() {
        return phase;
    }

    public double textureTime() {
        return textureTime;
    }

    public boolean settled() {
        return speed < .002;
    }

    public Pose advance(BackgroundSettings s, BackgroundScene scene, long now, boolean playing, double px, double py) {
        double dt = last == 0 ? 0 : MathUtil.clamp((now - last) / 1e9, 0, .12);
        last = now;
        double amount = scene.motion * s.get(STRENGTH) / 100d;
        double smoothing = 1 - Math.exp(-dt * 4);
        speed += ((playing ? 1 : 0) - speed) * smoothing;
        x += (px - x) * smoothing;
        y += (py - y) * smoothing;
        boolean reactive = s.motion == BackgroundSettings.Motion.AUDIO;
        if (reactive) audio.advance(now, dt, playing);
        // 强度只作用于本帧增量，长时间播放后调节也不会跳转到其他相位。
        double step = dt * speed * s.get(SPEED) / 100d * scene.motion * (reactive ? audio.speed() : 1);
        phase += step;
        textureTime += step * s.get(STRENGTH) / 100d;
        if (amount == 0) return Pose.STILL;
        switch (s.motion) {
            case ROTATE:
                return new Pose(1, 0, 0, textureTime * Math.PI / (90 * .65), 0, 0);
            case BREATHE:
                return new Pose(1 + .01 * amount * (1 - Math.cos(phase * Math.PI / 6)), 0, 0, 0, 0, 0);
            case PARALLAX:
                return offset(amount, x, y);
            case AUDIO:
                return audio.pose(amount);
            case FLOW:
                if (s.style.animated()) return Pose.STILL;
                // 静态素材用平移呈现缓慢流动。
            case DRIFT:
                return offset(amount, Math.sin(phase * .21), Math.cos(phase * .16));
            default:
                return Pose.STILL;
        }
    }

    private Pose offset(double amount, double x, double y) {
        return new Pose(1 + .065 * amount, .03 * amount * x, .03 * amount * y, 0, 0, 0);
    }

    // 基于中心的等比覆盖，旋转时补足长边，四个角始终有内容。
    public static final class Pose {
        public static final Pose STILL = new Pose(1, 0, 0, 0, 0, 0);
        private final double zoom, dx, dy, angle, light, glow;

        Pose(double zoom, double dx, double dy, double angle, double light, double glow) {
            this.zoom = zoom;
            this.dx = dx;
            this.dy = dy;
            this.angle = angle;
            this.light = light;
            this.glow = glow;
        }

        // 指针静止时不重复重绘主窗口。
        public boolean samePosition(Pose other) {
            return zoom == other.zoom && angle == other.angle && light == other.light && glow == other.glow
                    && Math.abs(dx - other.dx) < .00001 && Math.abs(dy - other.dy) < .00001;
        }

        public void paint(Graphics2D canvas, BufferedImage image, int w, int h) {
            if (image == null || w <= 0 || h <= 0) return;
            Graphics2D g = (Graphics2D) canvas.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            double sin = Math.abs(Math.sin(angle)), cos = Math.abs(Math.cos(angle));
            double k = Math.max((w * cos + h * sin) / image.getWidth(), (h * cos + w * sin) / image.getHeight()) * zoom;
            g.translate(w * (.5 + dx), h * (.5 + dy));
            g.rotate(angle);
            g.scale(k, k);
            g.translate(-image.getWidth() * .5, -image.getHeight() * .5);
            g.drawImage(image, 0, 0, null);
            g.dispose();
            if (light > .002) {
                canvas.setColor(new Color(1f, 1f, 1f, (float) light));
                canvas.fillRect(0, 0, w, h);
            }
            if (glow > .002) {
                canvas.setPaint(new RadialGradientPaint(w * .4f, h * .45f, .6f * Math.max(w, h), new float[]{0, 1},
                        new Color[]{new Color(1f, 1f, 1f, (float) glow), new Color(1f, 1f, 1f, 0f)}));
                canvas.fillRect(0, 0, w, h);
            }
        }
    }
}
