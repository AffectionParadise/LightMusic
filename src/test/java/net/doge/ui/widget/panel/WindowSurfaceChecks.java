package net.doge.ui.widget.panel;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;

// 在离屏透明表面上验证四角、渐变阴影、局部重绘与最大化，不读取桌面。
public final class WindowSurfaceChecks {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (double scale : new double[]{1, 1.25, 1.5, 2}) miniCorners(scale);
            for (int scale : new int[]{1, 2}) {
                check(scale, 0, 255);
                check(scale, 12, 255);
                check(scale, 12, 32);
            }
        });
    }

    // 收起时只有把手可见，展开后清空旧区域并在四角保留中间透明度。
    private static void miniCorners(double scale) {
        WindowSurface pane = new WindowSurface();
        pane.setOpaque(false);
        JPanel content = new JPanel();
        content.setBackground(Color.WHITE);
        pane.setContentPane(content);
        pane.setSize(192, 80);
        pane.doLayout();
        BufferedImage image = new BufferedImage((int) (192 * scale), (int) (80 * scale), BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        try {
            g.scale(scale, scale);
            for (int offset : new int[]{0, 180, 0}) {
                pane.setRoundedRegion(new Rectangle(offset, 0, 192 - offset, 80), 18);
                pane.paint(g);
                int left = (int) (offset * scale);
                if ((image.getRGB(0, 0) >>> 24) != 0 || (image.getRGB(left + 4, 40) >>> 24) != 255
                        || offset > 0 && image.getRGB(40, 40) != 0)
                    throw new AssertionError("mini region " + offset);
                int partial = 0;
                for (int x = left; x < image.getWidth(); x++)
                    for (int y = 0; y < 18 * scale; y++) {
                        int alpha = image.getRGB(x, y) >>> 24;
                        if (alpha > 0 && alpha < 255) partial++;
                    }
                if (partial < 4) throw new AssertionError("mini corner " + scale);
            }
        } finally {
            g.dispose();
        }
    }

    private static void check(int scale, int pad, int alpha) {
        WindowSurface pane = new WindowSurface();
        pane.setOpaque(false);
        pane.setContentPane(new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setComposite(AlphaComposite.Src);
                g.setColor(new Color(255, 255, 255, alpha));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.dispose();
            }
        });
        pane.setSize(192, 128);
        pane.setEdges(pad, 9);
        pane.doLayout();
        int w = pane.getWidth() * scale, h = pane.getHeight() * scale;
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        try {
            g.scale(scale, scale);
            pane.paint(g);
            if (image.getRGB(w / 2, h / 2) >>> 24 != alpha) throw new AssertionError("content opacity");
            if (pad > 0) {
                int last = 0;
                for (int y = 0; y < pad * scale; y++) {
                    int a = image.getRGB(w / 2, y) >>> 24;
                    if (a < last || a > 65) throw new AssertionError("shadow gradient");
                    last = a;
                }
                if (last < 40) throw new AssertionError("shadow missing");
            }
            for (int corner = 0; corner < 4; corner++) {
                int partial = 0;
                for (int y = pad * scale; y < (pad + 9) * scale; y++) {
                    for (int x = pad * scale; x < (pad + 9) * scale; x++) {
                        int value = image.getRGB((corner & 1) == 0 ? x : w - 1 - x, corner < 2 ? y : h - 1 - y);
                        int intensity = (value >>> 24) * (value & 255) / 255;
                        if (intensity > 0 && intensity < alpha) partial++;
                    }
                }
                if (partial < 4) throw new AssertionError("aliased corner " + corner);
            }
            int[] expected = image.getRGB(0, 0, w, h, null, 0, w);
            g.setClip(1, 1, pad + 16, pad + 16);
            for (int i = 0; i < 5; i++) pane.paint(g);
            if (!Arrays.equals(expected, image.getRGB(0, 0, w, h, null, 0, w)))
                throw new AssertionError("repaint accumulated alpha");
            g.setClip(null);
            pane.setEdges(0, 0);
            pane.doLayout();
            pane.paint(g);
            if (image.getRGB(0, 0) >>> 24 != alpha || pane.getLayeredPane().getX() != 0)
                throw new AssertionError("maximized corner");
        } finally {
            g.dispose();
        }
    }
}
