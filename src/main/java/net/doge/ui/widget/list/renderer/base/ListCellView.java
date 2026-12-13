package net.doge.ui.widget.list.renderer.base;

import lombok.Setter;
import net.doge.infra.image.ImageUtil;
import net.doge.infra.resources.manager.LMIconManager;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.widget.list.ListLayoutMetrics;

import javax.swing.*;
import java.awt.*;
import java.awt.font.TextLayout;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

import static net.doge.infra.image.ScaleUtil.scale;

// 渲染器只保存当前绘制参数，选择、悬停和动作的生命周期属于列表
public abstract class ListCellView extends CustomListCellRenderer implements ExtendedOpacitySupported {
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
    protected Point pointer;
    private static final ListArtworkCache ARTWORK = new ListArtworkCache();
    private BufferedImage artworkBuffer;
    private final ListText typography = new ListText();
    private final Map<String, BufferedImage> icons = new HashMap<>();

    public abstract ListLayoutMetrics metrics(CustomList<?> list);

    protected abstract void paintContent(Graphics2D g);

    public ListAction actionAt(CustomList<?> list, int index, Object value, Point p) {
        return null;
    }

    public void expand(CustomList<?> list, int index) {
    }

    public void artworkChanged(CustomList<?> list, Object item) {
        list.repaintVisibleRows(row -> row == item);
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
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int pad = scale(2), arc = scale(16);
            int width = getWidth() - 2 * pad, height = getHeight() - 2 * pad;
            float on = owner.selection(row, selected);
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
        g.setComposite(AlphaComposite.SrcOver.derive(Math.min(1, Math.max(0, alpha * extendedOpacity))));
        g.setColor(color);
    }

    protected void text(Graphics2D g, String s, int x, int center, int width, Font font, float alpha) {
        line(g, s, x, center, width, font, textColor, alpha, LEFT);
    }

    protected void line(Graphics2D g, String s, int x, int center, int width, Font font, Color color, float alpha, int alignment) {
        TextLayout layout = typography.fit(g, s, font, width);
        if (layout == null) return;
        ink(g, color == textColor ? rowText : color, alpha);
        float space = width - layout.getAdvance();
        float left = x + (alignment == RIGHT ? space : alignment == CENTER ? space / 2 : 0);
        layout.draw(g, Math.round(left), Math.round(center + (layout.getAscent() - layout.getDescent()) / 2));
    }

    // 图标只从外部 SVG 资源加载
    protected void icon(Graphics2D g, String key, int size, int cx, int cy, float alpha) {
        Color tint = "action.favorited".equals(key) ? ThemeManager.target().favorite : iconColor == null ? textColor : iconColor;
        icon(g, key, size, cx, cy, alpha, tint);
    }

    // 深色封面徽标使用固定对比色，仍复用 SVG 和着色缓存。
    protected void icon(Graphics2D g, String key, int size, int cx, int cy, float alpha, Color tint) {
        BufferedImage img = icons.computeIfAbsent(key + size + tint.getRGB(),
                k -> ImageUtil.dye(LMIconManager.getImage(key, size), tint));
        ink(g, tint, alpha);
        g.drawImage(img, cx - img.getWidth() / 2, cy - img.getHeight() / 2, null);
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

    protected void artwork(Graphics2D g, Rectangle box, BufferedImage image, String placeholder, boolean round, float zoom) {
        if (box.width <= 0 || box.height <= 0 || !g.hitClip(box.x, box.y, box.width, box.height)) return;
        int arc = round ? box.width : Math.min(scale(20), box.height / 3);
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
        int bw = (int) Math.ceil(box.width * sx), bh = (int) Math.ceil(box.height * sy);
        BufferedImage cached = zoom == 1 ? ARTWORK.get(image, bw, bh, arc) : null;
        if (cached != null) {
            g.setComposite(AlphaComposite.SrcOver.derive(extendedOpacity));
            g.drawImage(cached, box.x, box.y, box.width, box.height, null);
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
            layer.setRenderingHint(RenderingHints.KEY_INTERPOLATION, zoom == 1
                    ? RenderingHints.VALUE_INTERPOLATION_BICUBIC : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            layer.drawImage(image, (bw - width) / 2, (bh - height) / 2, width, height, null);
        } finally {
            layer.dispose();
        }
        g.setComposite(AlphaComposite.SrcOver.derive(extendedOpacity));
        g.drawImage(artworkBuffer, box.x, box.y, box.width, box.height, null);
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
