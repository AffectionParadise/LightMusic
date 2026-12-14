package net.doge.ui.widget.list.renderer.base;

import lombok.Setter;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ImageSampling;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.widget.list.ListLayoutMetrics;
import net.doge.util.core.collection.MapUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.font.TextLayout;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.Set;

import static net.doge.infra.image.ScaleUtil.scale;

// 渲染器只保存当前绘制参数，选择、悬停和动作的生命周期属于列表
public abstract class ListCellView extends CustomListCellRenderer implements ExtendedOpacitySupported {
    private static final Color MALE_LIGHT = new Color(0x67C5FF), MALE_DARK = new Color(0x0867BB);
    private static final Color FEMALE_LIGHT = new Color(0xFF8EB9), FEMALE_DARK = new Color(0xBE2764);
    @lombok.Getter
    @Setter
    private float extendedOpacity = 1;
    @Setter
    protected Color foreColor = Color.WHITE, selectedColor = Color.WHITE, textColor = Color.WHITE;
    protected Color iconColor;
    protected CustomList<?> owner;
    protected int row;
    protected Object item;
    protected boolean selected, focused;
    protected float hover;
    private Color rowText;
    private float selectionProgress;
    protected Point pointer;
    private static final ListArtworkCache ARTWORK = new ListArtworkCache();
    private BufferedImage artworkBuffer;
    private final ListText typography = new ListText();
    private final Map<String, ThemeIcon> icons = MapUtil.lruCache(192);

    public abstract ListLayoutMetrics metrics(CustomList<?> list);

    protected abstract void paintContent(Graphics2D g);

    public ListAction actionAt(CustomList<?> list, int index, Object value, Point p) {
        return null;
    }

    public void expand(CustomList<?> list, int index) {
    }

    public void artworkChanged(CustomList<?> list, Set<Object> items) {
        list.repaintVisibleRows(items::contains);
    }

    public void modelChanged() {
    }

    public void setIconColor(Color color) {
        iconColor = color;
        icons.clear();
    }

    @Override
    public Component getRootComponent() {
        return this;
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        owner = (CustomList<?>) list;
        row = index;
        item = value;
        selected = isSelected;
        focused = cellHasFocus;
        hover = owner.hover(index);
        pointer = owner.pointer(index);
        return this;
    }

    @Override
    public Dimension getPreferredSize() {
        return owner == null ? new Dimension() : new Dimension(owner.getFixedCellWidth(), owner.getFixedCellHeight());
    }

    @Override
    protected final void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            GraphicsUtil.text(g);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int pad = scale(2), arc = scale(16);
            int width = getWidth() - 2 * pad, height = getHeight() - 2 * pad;
            float on = owner.selection(row, selected);
            selectionProgress = on;
            Color selectedText = ThemeManager.colors().selectionText;
            rowText = on <= 0 || textColor.equals(selectedText) ? textColor
                    : on >= 1 ? selectedText : ColorContrast.mix(textColor, selectedText, on);
            if (hover > 0) {
                ink(g, ThemeManager.colors().hover, hover);
                g.fillRoundRect(pad, pad, width, height, arc, arc);
            }
            if (on > 0) {
                ink(g, ThemeManager.colors().selection, on);
                g.fillRoundRect(pad, pad, width, height, arc, arc);
            }
            float focus = owner.focus(row, focused);
            if (focus > 0) {
                ink(g, ThemeManager.colors().focus, .85f * focus);
                g.drawRoundRect(pad, pad, width, height, arc, arc);
            }
            paintContent(g);
        } finally {
            g.dispose();
        }
    }

    protected void ink(Graphics2D g, Color color, float alpha) {
        GraphicsUtil.srcOver(g, alpha * extendedOpacity);
        g.setColor(color);
    }

    protected void text(Graphics2D g, String s, int x, int center, int width, Font font, float alpha) {
        line(g, s, x, center, width, font, textColor, alpha, LEFT);
    }

    protected void line(Graphics2D g, String s, int x, int center, int width, Font font, Color color, float alpha, int alignment) {
        line(g, s, x, center, width, font, color, alpha, alignment, null);
    }

    // 为行尾图标预留宽度，标题截断与居中都按文字和图标的总宽度计算。
    protected void line(Graphics2D g, String s, int x, int center, int width, Font font, Color color, float alpha,
                        int alignment, String suffixIcon) {
        int size = 15, gap = scale(4);
        if (suffixIcon != null) width -= scale(size) + gap;
        TextLayout layout = typography.fit(g, s, font, width);
        if (layout == null) return;
        // 文字透明度合并到颜色，使 Java2D 可直接批量提交抗锯齿字形。
        Color foreground = color == textColor ? rowText : color;
        int opacity = Math.clamp(Math.round(foreground.getAlpha() * alpha * extendedOpacity), 0, 255);
        g.setComposite(AlphaComposite.SrcOver);
        g.setColor(opacity == foreground.getAlpha() ? foreground : new Color(
                foreground.getRGB() & 0xffffff | opacity << 24, true));
        float space = width - layout.getAdvance();
        float left = x + (alignment == RIGHT ? space : alignment == CENTER ? space / 2 : 0);
        layout.draw(g, Math.round(left), Math.round(center + (layout.getAscent() - layout.getDescent()) / 2));
        if (suffixIcon != null) {
            Color background = ThemeManager.colors().background;
            if (hover > 0) background = over(ThemeManager.colors().hover, background, hover);
            if (selectionProgress > 0)
                background = over(ThemeManager.colors().selection, background, selectionProgress);
            icon(g, suffixIcon, size, Math.round(left + layout.getAdvance()) + gap + scale(size) / 2, center, alpha,
                    suffixColor(suffixIcon, background, rowText));
        }
    }

    // 按绘制顺序叠加悬停和选中底色，保留动画中间帧的透明度。
    private static Color over(Color layer, Color base, float progress) {
        return ColorContrast.mix(base, layer, progress * layer.getAlpha() / 255d);
    }

    // 性别标识保留独立色相，其他标题图标继续跟随文字颜色。
    static Color suffixColor(String key, Color background, Color fallback) {
        boolean male = "social.male".equals(key);
        if (!male && !"social.female".equals(key)) return fallback;
        boolean light = Color.BLACK.equals(ColorContrast.readable(background));
        Color tint = male ? (light ? MALE_DARK : MALE_LIGHT) : (light ? FEMALE_DARK : FEMALE_LIGHT);
        return ColorContrast.ensure(tint, background, 3);
    }

    // 图标只从外部 SVG 资源加载
    protected void icon(Graphics2D g, String key, int size, int cx, int cy, float alpha) {
        Color tint = "action.favorited".equals(key) ? ThemeManager.target().favorite : iconColor == null ? textColor : iconColor;
        icon(g, key, size, cx, cy, alpha, tint);
    }

    // 深色封面徽标使用固定对比色，仍复用 SVG 和着色缓存。
    protected void icon(Graphics2D g, String key, int size, int cx, int cy, float alpha, Color tint) {
        ThemeIcon icon = icons.computeIfAbsent(key + ":" + size + ":" + tint.getRGB(),
                ignored -> ThemeIcon.load(key, size).tint(tint));
        ink(g, tint, alpha);
        icon.paintIcon(this, g, cx - icon.getIconWidth() / 2, cy - icon.getIconHeight() / 2);
    }

    protected void button(Graphics2D g, Rectangle bounds, String key, float opacity) {
        boolean hot = pointer != null && bounds.contains(pointer);
        int x = (int) bounds.getCenterX(), y = (int) bounds.getCenterY();
        if (hot) {
            int size = scale(26);
            ink(g, textColor, .14f * opacity);
            g.fillRoundRect(x - size / 2, y - size / 2, size, size, scale(12), scale(12));
        }
        icon(g, key, 17, x + Math.round(scale(4) * (1 - opacity)), y, (hot ? 1f : .8f) * opacity);
    }

    // 收放方形封面时可以固定缓存尺寸，默认跟随绘制区域。
    protected int artworkCacheEdge() {
        return 0;
    }

    protected void artwork(Graphics2D g, Rectangle box, BufferedImage image, String placeholder, boolean round, float zoom) {
        if (box.width <= 0 || box.height <= 0 || !g.hitClip(box.x, box.y, box.width, box.height)) return;
        int edge = image == null ? 0 : artworkCacheEdge();
        int w = edge > 0 ? edge : box.width, h = edge > 0 ? edge : box.height;
        int arc = round ? w : Math.min(scale(20), h / 3);
        if (image == null) {
            ink(g, textColor, .09f);
            g.fill(new RoundRectangle2D.Float(box.x, box.y, box.width, box.height, arc, arc));
            if (placeholder != null) icon(g, placeholder, box.width < scale(60) ? 19 : 40,
                    (int) box.getCenterX(), (int) box.getCenterY(), .68f);
            return;
        }
        // Swing 可能附带额外的设备缩放，按物理像素生成蒙版，避免再次拉伸整块缓冲。
        double sx = Math.max(1, Math.abs(g.getTransform().getScaleX()));
        double sy = Math.max(1, Math.abs(g.getTransform().getScaleY()));
        int bw = ImageSampling.pixels(w, sx), bh = ImageSampling.pixels(h, sy);
        BufferedImage cached = zoom == 1 ? ARTWORK.get(image, bw, bh, arc) : null;
        if (cached != null) {
            g.setComposite(AlphaComposite.SrcOver.derive(extendedOpacity));
            ImageSampling.draw(g, cached, box.x, box.y, box.width, box.height);
            return;
        }
        double ratio = zoom * Math.max((double) bw / image.getWidth(), (double) bh / image.getHeight());
        int width = (int) Math.ceil(image.getWidth() * ratio), height = (int) Math.ceil(image.getHeight() * ratio);
        // Graphics2D.clip 的边界是二值的。先绘制带覆盖率的蒙版，再按像素透明度合成封面。
        if (artworkBuffer == null || artworkBuffer.getWidth() != bw || artworkBuffer.getHeight() != bh)
            artworkBuffer = new BufferedImage(bw, bh, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D layer = artworkBuffer.createGraphics();
        try {
            layer.setComposite(AlphaComposite.Clear);
            layer.fillRect(0, 0, bw, bh);
            layer.setComposite(AlphaComposite.Src);
            layer.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            layer.fill(new RoundRectangle2D.Double(0, 0, bw, bh, arc * sx, arc * sy));
            layer.setComposite(AlphaComposite.SrcIn);
            layer.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            if (zoom == 1 && ratio < .5)
                layer.drawImage(ImageSampling.cover(image, bw, bh), 0, 0, null);
            else layer.drawImage(image, (bw - width) / 2, (bh - height) / 2, width, height, null);
        } finally {
            layer.dispose();
        }
        g.setComposite(AlphaComposite.SrcOver.derive(extendedOpacity));
        ImageSampling.draw(g, artworkBuffer, box.x, box.y, box.width, box.height);
        if (zoom == 1 && ARTWORK.put(image, artworkBuffer, arc)) artworkBuffer = null;
    }

    protected String details(String... parts) {
        StringBuilder result = new StringBuilder();
        for (String part : parts) {
            if (part == null || part.isEmpty()) continue;
            if (result.length() != 0) result.append("  ·  ");
            result.append(part);
        }
        return result.toString();
    }
}
