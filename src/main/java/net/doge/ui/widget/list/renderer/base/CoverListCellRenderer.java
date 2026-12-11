package net.doge.ui.widget.list.renderer.base;

import net.doge.constant.core.ui.list.RendererConstants;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.util.core.StringUtil;
import net.doge.util.core.text.HtmlUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;
import java.util.StringJoiner;

/**
 * 为横向网格列表提供定宽文字和等比例封面区域。
 */
public abstract class CoverListCellRenderer extends CustomListCellRenderer {
    protected static final int SQUARE_ARTWORK_SIZE = ScaleUtil.scale(112);
    protected static final int WIDE_ARTWORK_WIDTH = ScaleUtil.scale(136);
    protected static final int WIDE_ARTWORK_HEIGHT = ScaleUtil.scale(86);
    private final ArtworkIcon artwork;

    protected CoverListCellRenderer() {
        this(SQUARE_ARTWORK_SIZE, SQUARE_ARTWORK_SIZE, SQUARE_ARTWORK_SIZE);
    }

    protected CoverListCellRenderer(int artworkWidth, int artworkHeight, int slotHeight) {
        artwork = new ArtworkIcon(artworkWidth, artworkHeight, slotHeight);
    }

    // 统一封面、标题和可选信息的间距，空的副文案不占高度
    protected final void layoutCard(CustomPanel panel, CustomLabel cover, CustomLabel title, CustomLabel... details) {
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        int padding = ScaleUtil.scale(9);
        panel.setBorder(BorderFactory.createEmptyBorder(padding, 0, padding, 0));
        cover.setIcon(artwork);
        cover.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        panel.add(cover);
        panel.add(CustomBox.createVerticalStrut(ScaleUtil.scale(7)));
        panel.add(title);
        for (CustomLabel detail : details) {
            detail.setAlignmentX(Component.CENTER_ALIGNMENT);
            detail.setBorder(BorderFactory.createEmptyBorder(ScaleUtil.scale(3), 0, 0, 0));
            panel.add(detail);
        }
    }

    // 按当前字重和回退字体测量文字，将换行统一为空格后按卡片实际宽度截断
    protected final void setCardText(CustomLabel label, String text) {
        String line = StringUtil.shortenBlank(text);
        String fitted = HtmlUtil.shortenLineToWidth(line == null ? "" : line.trim(), RendererConstants.TEXT_WIDTH, label);
        label.setText(HtmlUtil.renderFontFallback(fitted, true, true));
        label.setVisible(!fitted.isEmpty());
    }

    // 将同类的简短信息排在同一行，缺失的字段不显示分隔符
    protected final void setCardDetails(CustomLabel label, String... details) {
        StringJoiner line = new StringJoiner(" · ");
        for (String detail : details) if (!detail.isEmpty()) line.add(detail);
        setCardText(label, line.toString());
    }

    // 加载封面和占位图共用同一个固定区域
    protected final void setArtwork(Image image, ImageIcon placeholder) {
        artwork.image = image != null || placeholder == null ? image : placeholder.getImage();
    }

    private static final class ArtworkIcon implements Icon {
        private final int width, height, slotHeight;
        private Image image;

        private ArtworkIcon(int width, int height, int slotHeight) {
            this.width = width;
            this.height = height;
            this.slotHeight = slotHeight;
        }

        @Override
        public int getIconWidth() {
            return width;
        }

        @Override
        public int getIconHeight() {
            return slotHeight;
        }

        // 在固定区域内居中绘制封面，保持原比例并避免为每次列表重绘创建位图
        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            if (image == null) return;
            int sourceWidth = image.getWidth(component), sourceHeight = image.getHeight(component);
            if (sourceWidth <= 0 || sourceHeight <= 0) return;
            double scale = Math.min((double) width / sourceWidth, (double) height / sourceHeight);
            int drawWidth = Math.max(1, (int) Math.round(sourceWidth * scale));
            int drawHeight = Math.max(1, (int) Math.round(sourceHeight * scale));
            Graphics2D canvas = (Graphics2D) graphics.create();
            canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            canvas.drawImage(image, x + (width - drawWidth) / 2, y + (slotHeight - drawHeight) / 2, drawWidth, drawHeight, component);
            canvas.dispose();
        }
    }
}
