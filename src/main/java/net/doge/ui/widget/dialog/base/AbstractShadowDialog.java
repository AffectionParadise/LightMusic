package net.doge.ui.widget.dialog.base;

import net.doge.ui.theme.ThemeIcon;
import net.doge.i18n.I18n;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * @author Doge
 * @description 抽象阴影对话框
 * @date 2021/1/5
 */
public abstract class AbstractShadowDialog<W extends Window> extends BaseDialog {
    // 最大阴影透明度
    private final int TOP_OPACITY = Math.min(100, ScaleUtil.scale(30));
    // 阴影大小像素
    protected final int pixels = ScaleUtil.scale(10);

    protected final DialogPanel globalPanel = new DialogPanel();
    protected final W f;
    private final DialogHost host;

    protected AbstractShadowDialog(W owner) {
        this(owner, false);
    }

    protected AbstractShadowDialog(W owner, boolean modal) {
        this(owner, owner, modal);
    }

    // 视频窗口可以持有弹层，背景和登记仍归所属主窗口。
    protected AbstractShadowDialog(Window owner, W context, boolean modal) {
        super(owner, modal);
        f = context;
        host = context instanceof DialogHost ? (DialogHost) context : null;
        init();
    }

    protected final void trackVisibility(boolean visible) {
        if (host != null) host.dialogVisibilityChanged(this, visible);
    }

    private void init() {
        getRootPane().setOpaque(false);
        getLayeredPane().setOpaque(false);
        globalPanel.setLayout(new BorderLayout());
        setContentPane(globalPanel);
    }

    // 复用背景管理器已经完成的静态帧，首帧与后续绘制使用同一张底图。
    public void updateBgImg() {
        if (host != null) globalPanel.setBgImg(host.dialogBackground());
    }

    // 使用固定尺寸的关闭按钮，留位随标题栏高度垂直居中
    protected final CustomPanel createCloseSlot(CustomButton button) {
        button.setPreferredSize(new HDDimension(34, 34));
        button.setThemedIcon(ThemeIcon.load("window.close"));
        button.setToolTipText(I18n.getText("closeWindowTip"));
        button.getAccessibleContext().setAccessibleName(button.getToolTipText());
        button.addActionListener(e -> close());
        CustomPanel slot = new CustomPanel(new GridBagLayout());
        slot.add(button);
        return slot;
    }

    protected void close() {
        trackVisibility(false);
        dispose();
    }

    protected class DialogPanel extends JPanel {
        private volatile BufferedImage bgImg;

        private DialogPanel() {
            setOpaque(false);
            initBorder();
        }

        public void initBorder() {
            // 阴影边框
            setBorder(new EmptyBorder(pixels, pixels, pixels, pixels));
        }

        public void eraseBorder() {
            setBorder(null);
        }

        private void setBgImg(BufferedImage bgImg) {
            if (this.bgImg == bgImg) return;
            this.bgImg = bgImg;
            repaint();
        }

        private BufferedImage surface;
        private BufferedImage source;
        private Color fallback;
        private int inset;

        // 缓存的是静态底图和阴影，滚动内容、焦点及按钮仍由 Swing 独立重绘。
        @Override
        protected void paintComponent(Graphics graphics) {
            int w = getWidth(), h = getHeight(), p = getBorder() == null ? 0 : pixels;
            if (w <= 2 * p || h <= 2 * p) return;
            BufferedImage image = bgImg;
            Color color = image == null ? ThemeManager.target().background : null;
            if (surface == null || surface.getWidth() != w || surface.getHeight() != h
                    || source != image || inset != p || !java.util.Objects.equals(fallback, color)) {
                surface = renderSurface(w, h, p, image, color);
                source = image;
                fallback = color;
                inset = p;
            }
            Graphics2D canvas = (Graphics2D) graphics.create();
            try {
                // 直接替换脏区像素，四角透明度和阴影不会在多次滚动后累加。
                canvas.setComposite(AlphaComposite.Src);
                canvas.drawImage(surface, 0, 0, null);
            } finally {
                canvas.dispose();
            }
        }

        @Override
        public void removeNotify() {
            surface = source = null;
            super.removeNotify();
        }

        // 只有窗口尺寸、边框或背景变化时才重新裁切和绘制抗锯齿圆角。
        private BufferedImage renderSurface(int w, int h, int p, BufferedImage image, Color color) {
            int dw = w - 2 * p, dh = h - 2 * p;
            BufferedImage buffer = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D canvas = buffer.createGraphics();
            try {
                canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int arc = p == 0 ? 0 : ScaleUtil.scale(14);
                for (int i = 1; i < p; i++) {
                    int alpha = Math.round(TOP_OPACITY * i * i / (float) (p * p));
                    canvas.setColor(new Color(0, 0, 0, alpha));
                    int radius = arc + 2 * (p - i);
                    canvas.drawRoundRect(i, i, w - 2 * i - 1, h - 2 * i - 1, radius, radius);
                }
                if (image == null) canvas.setColor(color);
                else {
                    double k = Math.max(dw / (double) image.getWidth(), dh / (double) image.getHeight());
                    double iw = image.getWidth() * k, ih = image.getHeight() * k;
                    canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    canvas.setPaint(new TexturePaint(image, new java.awt.geom.Rectangle2D.Double((w - iw) / 2, (h - ih) / 2, iw, ih)));
                }
                canvas.fillRoundRect(p, p, dw, dh, arc, arc);
                return buffer;
            } finally {
                canvas.dispose();
            }
        }
    }
}
