package net.doge.ui.playback.video;

import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.panel.CustomPanel;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

import static net.doge.infra.image.ScaleUtil.scale;

// 在同一不透明画布中绘制画面和字幕，控制栏和轻量菜单始终在画面之上。
final class VideoCanvas extends CustomPanel {
    private BufferedImage cover, frame;
    private VideoFrames video;
    private JComponent controls;
    private final Timer slide = new Timer(15, e -> animateControls());
    private long slideStart;
    private double progress = 1, from, target = 1;
    private boolean fill, preparing = true;
    private String message = "", subtitle = "";
    private int fontSize = 20, wrapWidth;
    private String[] lines;
    private Font subtitleFont;
    private long started, firstFrame, sampleStart, lastPaint;
    private int painted;
    private double fps;

    VideoCanvas(BufferedImage cover) {
        super(null);
        this.cover = cover;
        setBackground(Color.BLACK);
        setOpaque(true);
    }

    void reset(BufferedImage image) {
        detach();
        cover = image;
        subtitle = "";
        preparing = true;
        repaint();
    }

    void detach() {
        if (video != null) video.onFrame(null);
        video = null;
        frame = null;
        firstFrame = lastPaint = sampleStart = painted = 0;
        fps = 0;
    }

    void attach(VideoFrames next) {
        detach();
        video = next;
        started = System.nanoTime();
        preparing = true;
        next.onFrame(this::repaint);
        repaint();
    }

    void overlay(JComponent component) {
        slide.stop();
        if (controls != null) remove(controls);
        controls = component;
        progress = target = 1;
        if (component != null) {
            add(component);
            component.setVisible(true);
        }
        revalidate();
        repaint();
    }

    // 仅移动覆盖层，视频画幅和视频管线都不随之调整。
    void showControls(boolean show) {
        double end = show ? 1 : 0;
        if (controls == null || end == target) return;
        target = end;
        from = progress;
        slideStart = System.nanoTime();
        controls.setVisible(true);
        slide.start();
    }

    private void animateControls() {
        double t = Math.min(1, (System.nanoTime() - slideStart) / 185_000_000d);
        progress = from + (target - from) * t * t * (3 - 2 * t);
        positionControls();
        if (t >= 1) {
            slide.stop();
            controls.setVisible(target > 0);
        }
        repaint();
    }

    private void positionControls() {
        if (controls == null) return;
        int height = controls.getPreferredSize().height;
        controls.setBounds(0, getHeight() - (int) Math.round(height * progress), getWidth(), height);
    }

    @Override
    public void doLayout() {
        positionControls();
    }

    void fill(boolean enabled) {
        fill = enabled;
        repaint();
    }

    void status(String text, boolean pending) {
        if (pending == preparing && text.equals(message)) return;
        preparing = pending;
        message = text;
        repaint();
    }

    void subtitles(String text, int size) {
        if (text.equals(subtitle) && fontSize == size) return;
        subtitle = text;
        fontSize = size;
        lines = null;
        repaint();
    }

    long firstPaintMillis() {
        return firstFrame;
    }

    // 只统计实际绘制的新画面，鼠标悬停、字幕和菜单引发的重绘不计入帧率。
    double paintedFps() {
        return System.nanoTime() - lastPaint > 1_000_000_000L ? 0 : fps;
    }

    private void recordPaint() {
        long now = System.nanoTime();
        if (firstFrame == 0) firstFrame = Math.max(1, (now - started) / 1_000_000);
        if (now - lastPaint > 1_000_000_000L || sampleStart == 0) {
            sampleStart = now;
            painted = 0;
            fps = 0;
        } else {
            painted++;
            if (now - sampleStart >= 1_000_000_000L) {
                fps = painted * 1_000_000_000d / (now - sampleStart);
                painted = 0;
                sampleStart = now;
            }
        }
        lastPaint = now;
    }

    @Override
    public void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            int width = getWidth(), height = getHeight();
            int bottom = controls == null ? 0 : Math.max(0, height - controls.getY());
            BufferedImage next = video == null ? null : video.take(frame);
            if (next != null) frame = next;
            BufferedImage image = frame != null ? frame : preparing ? cover : null;
            paintImage(g, image, width, height);
            if (next != null) recordPaint();
            if (message.isEmpty() && (subtitle.isEmpty() || preparing)) return;
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (!message.isEmpty()) {
                g.setFont(Fonts.NORMAL);
                draw(g, message, width, scale(30));
            }
            if (subtitle.isEmpty() || preparing) return;
            if (lines == null || wrapWidth != width) {
                wrapWidth = width;
                int size = scale(fontSize);
                subtitleFont = Fonts.NORMAL.deriveFont(Font.BOLD, (float) size);
                lines = SwingText.wrapLineByWidth(subtitle, Math.max(1, width - scale(60)), size, Font.BOLD).split("\\n");
            }
            g.setFont(subtitleFont);
            int step = g.getFontMetrics().getHeight() + scale(4), count = Math.min(3, lines.length);
            for (int i = 0; i < count; i++)
                draw(g, lines[i], width, height - bottom - scale(24) - step * (count - i - 1));
        } finally {
            g.dispose();
        }
    }

    private void paintImage(Graphics2D g, BufferedImage image, int width, int height) {
        g.setColor(Color.BLACK);
        if (image == null) {
            g.fillRect(0, 0, width, height);
            return;
        }
        double sx = (double) width / image.getWidth(), sy = (double) height / image.getHeight();
        double factor = fill && frame != null ? Math.max(sx, sy) : Math.min(sx, sy);
        int w = (int) Math.round(image.getWidth() * factor), h = (int) Math.round(image.getHeight() * factor);
        int x = (width - w) / 2, y = (height - h) / 2;
        if (w < width) {
            g.fillRect(0, 0, x, height);
            g.fillRect(x + w, 0, width - x - w, height);
        }
        if (h < height) {
            g.fillRect(0, 0, width, y);
            g.fillRect(0, y + h, width, height - y - h);
        }
        if (factor != 1)
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, x, y, w, h, null);
    }

    private static void draw(Graphics2D g, String text, int width, int y) {
        FontMetrics m = g.getFontMetrics();
        int w = m.stringWidth(text), x = (width - w) / 2;
        g.setColor(new Color(0, 0, 0, 172));
        g.fillRoundRect(x - scale(8), y - m.getAscent() - scale(2), w + scale(16), m.getHeight() + scale(4), scale(8), scale(8));
        g.setColor(Color.WHITE);
        g.drawString(text, x, y);
    }
}
