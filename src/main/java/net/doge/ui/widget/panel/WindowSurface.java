package net.doge.ui.widget.panel;

import net.doge.infra.image.ScaleUtil;
import net.doge.platform.window.WindowEffects;
import net.doge.ui.theme.Colors;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

// 透明主窗口的最外层。只处理四角和窄边，不复制整个窗口或截取桌面。
public final class WindowSurface extends JRootPane {
    private boolean translucent, composited;
    private int radius, inset;
    private BufferedImage mask, shadow;
    private int tile;
    private Rectangle region;

    // 迷你窗口贴边时按实际可见区域定位四角，整窗展开时仍允许局部刷新。
    public void setRoundedRegion(Rectangle visible, int corner) {
        if (visible.equals(region) && radius == Math.min(corner, Math.min(visible.width, visible.height) / 2)) return;
        region = new Rectangle(visible);
        setEdges(0, Math.min(corner, Math.min(visible.width, visible.height) / 2));
        repaint();
    }

    public WindowSurface() {
        setOpaque(true);
    }

    // 在创建原生句柄之前选用支持 alpha 的图形配置。
    public void prepare(JFrame frame) {
        if (!frame.isUndecorated() || !WindowEffects.supportsEdges(frame)) return;
        try {
            frame.setBackground(Colors.TRANSPARENT);
            translucent = composited = !frame.isOpaque();
        } catch (IllegalComponentStateException | UnsupportedOperationException unavailable) {
            translucent = composited = false;
        }
    }

    // Linux 运行过程中可能停用或重启合成器。失去合成时收起透明留白。
    public boolean refreshCompositor(JFrame frame) {
        if (!translucent || !WindowEffects.linux()) return false;
        boolean available = WindowEffects.supportsEdges(frame);
        if (composited == available) return false;
        composited = available;
        return true;
    }

    public boolean updateOutline(boolean maximized) {
        return updateOutline(maximized, true, 9);
    }

    public boolean updateOutline(boolean maximized, boolean shadow, int corner) {
        if (!composited) {
            setEdges(0, 0);
            return false;
        }
        boolean mac = WindowEffects.mac();
        if (mac) {
            putClientProperty("Window.shadow", shadow && !maximized);
            putClientProperty("apple.awt.windowShadow.revalidateNow", System.nanoTime());
        }
        setEdges(maximized || mac || !shadow ? 0 : ScaleUtil.scale(12), maximized ? 0 : ScaleUtil.scale(corner));
        return true;
    }

    public static boolean applyGlass(JFrame frame, boolean enable) {
        JRootPane pane = frame.getRootPane();
        WindowSurface surface = pane instanceof WindowSurface ? (WindowSurface) pane : null;
        return WindowEffects.applyGlass(frame, enable, surface == null ? 0 : surface.inset,
                surface == null ? 0 : surface.radius);
    }

    void setEdges(int padding, int corner) {
        if (inset == padding && radius == corner) return;
        inset = padding;
        radius = corner;
        mask = shadow = null;
        setBorder(inset == 0 ? null : BorderFactory.createEmptyBorder(inset, inset, inset, inset));
        revalidate();
        repaint();
    }

    @Override
    protected boolean isPaintingOrigin() {
        return radius > 0 || super.isPaintingOrigin();
    }

    @Override
    public void paint(Graphics g) {
        if (region == null) {
            super.paint(g);
            paintEdges(g, getWidth(), getHeight());
            return;
        }
        Graphics2D visible = (Graphics2D) g.create();
        try {
            visible.setComposite(AlphaComposite.Clear);
            visible.fillRect(0, 0, getWidth(), getHeight());
            visible.setComposite(AlphaComposite.SrcOver);
            visible.clip(region);
            super.paint(visible);
            visible.translate(region.x, region.y);
            paintEdges(visible, region.width, region.height);
        } finally {
            visible.dispose();
        }
    }

    private void paintEdges(Graphics g, int w, int h) {
        int n = radius + inset;
        if (radius == 0 || w < 2 * n || h < 2 * n) return;
        if (!g.hitClip(0, 0, w, n) && !g.hitClip(0, h - n, w, n)
                && !g.hitClip(0, n, n, h - 2 * n) && !g.hitClip(w - n, n, n, h - 2 * n)) return;
        Graphics2D canvas = (Graphics2D) g.create();
        try {
            double density = canvas.getTransform().getScaleX();
            int scale = Math.max(1, (int) Math.ceil(density));
            if (density != scale)
                canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            if (mask == null || tile != n * scale) prepareTiles(scale);
            corner(canvas, 0, 0, n, n);
            corner(canvas, w, 0, w - n, n);
            corner(canvas, 0, h, n, h - n);
            corner(canvas, w, h, w - n, h - n);
            if (shadow != null) {
                // 直边完全在内容区外，只需复制阴影，不做逐像素混合。
                int edge = inset * scale;
                canvas.setComposite(AlphaComposite.Src);
                canvas.drawImage(shadow, n, 0, w - n, inset, tile, 0, tile + 1, edge, null);
                canvas.drawImage(shadow, n, h, w - n, h - inset, tile, 0, tile + 1, edge, null);
                canvas.drawImage(shadow, 0, n, inset, h - n, 0, tile, edge, tile + 1, null);
                canvas.drawImage(shadow, w, n, w - inset, h - n, 0, tile, edge, tile + 1, null);
            }
        } finally {
            canvas.dispose();
        }
    }

    private void corner(Graphics2D canvas, int x, int y, int right, int bottom) {
        if (!canvas.hitClip(Math.min(x, right), Math.min(y, bottom), radius + inset, radius + inset)) return;
        canvas.setComposite(AlphaComposite.DstIn);
        canvas.drawImage(mask, x, y, right, bottom, 0, 0, tile, tile, null);
        if (shadow == null) return;
        canvas.setComposite(AlphaComposite.DstOver);
        canvas.drawImage(shadow, x, y, right, bottom, 0, 0, tile, tile, null);
    }

    // 每个缩放比例仅生成一次，像素中心到圆角轮廓的距离同时决定覆盖率与阴影衰减。
    private void prepareTiles(int scale) {
        tile = (radius + inset) * scale;
        int side = tile + 1;
        mask = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB_PRE);
        if (inset != 0) shadow = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB_PRE);
        for (int y = 0; y < side; y++) {
            for (int x = 0; x < side; x++) {
                double dx = Math.max(0, tile - x - .5), dy = Math.max(0, tile - y - .5);
                double distance = Math.hypot(dx, dy) - radius * scale;
                int coverage = (int) Math.round(255 * Math.max(0, Math.min(1, .5 - distance)));
                mask.setRGB(x, y, coverage << 24);
                if (shadow != null && distance > 0) {
                    double strength = Math.max(0, 1 - distance / (inset * scale));
                    shadow.setRGB(x, y, (int) Math.round(65 * strength * strength) << 24);
                }
            }
        }
    }
}
