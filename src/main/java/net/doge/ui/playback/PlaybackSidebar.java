package net.doge.ui.playback;

import net.doge.util.core.math.MathUtil;
import net.doge.ui.widget.panel.CustomPanel;

import javax.swing.*;
import java.awt.*;
import java.util.function.IntSupplier;

import static net.doge.infra.image.ScaleUtil.scale;

// 先为控件和文字分配空间，再确定封面边长，整组按实际内容高度居中。
public final class PlaybackSidebar extends CustomPanel {
    private final AlbumCoverLabel cover;
    private final JComponent status, collect, more, spectrum, slot;
    private final PlaybackMetadata metadata;
    private final IntSupplier controlsHeight;
    private final Rectangle reading = new Rectangle();
    private boolean stacked;
    private int measuredWidth, measuredAvailable, measuredEdge;

    // 动画结束后重用最终尺寸，避免短窗口每次布局时反复切换两套歌名字号。
    private int measureCover(int limit, int available, int reserved, int action) {
        if (measuredWidth == limit && measuredAvailable == available
                && metadata.measuredFor(Math.max(0, cover.contentWidth(measuredEdge) - reserved))) return measuredEdge;
        int edge = limit;
        for (int i = 0; i < 3; i++) {
            int line = metadata.heightFor(Math.max(0, cover.contentWidth(edge) - reserved));
            int next = Math.max(0, Math.min(edge, available - Math.max(action, line)));
            if (next == edge) break;
            edge = next;
        }
        measuredWidth = limit;
        measuredAvailable = available;
        measuredEdge = edge;
        return edge;
    }

    public PlaybackSidebar(AlbumCoverLabel cover, PlaybackMetadata metadata, JComponent status,
                           JComponent collect, JComponent more, JComponent spectrum,
                           JComponent slot, IntSupplier controlsHeight) {
        super(null);
        this.cover = cover;
        this.metadata = metadata;
        this.status = status;
        this.collect = collect;
        this.more = more;
        this.spectrum = spectrum;
        this.slot = slot;
        this.controlsHeight = controlsHeight;
        add(cover);
        add(metadata);
        add(status);
        add(spectrum);
        add(slot);
    }

    // 与生成封面阴影时的内部留白保持一致。
    public static int shadowInset(int edge) {
        return Math.min(scale(16), edge / 5);
    }

    public int getMetadataWidth() {
        int margin = scale(getWidth() < scale(400) ? 16 : 28);
        return MathUtil.clamp(getWidth() - margin * 2, 0, scale(stacked ? 560 : 440));
    }

    void layoutFor(boolean stacked) {
        this.stacked = stacked;
        doLayout();
    }

    Rectangle readingArea() {
        return new Rectangle(reading);
    }

    @Override
    public void doLayout() {
        int width = getMetadataWidth(), height = getHeight();
        if (width <= 0 || height <= 0) return;
        int margin = scale(height < scale(640) ? 8 : 16);
        int controls = Math.min(height, controlsHeight.getAsInt());
        int bars = spectrum.isVisible() ? spectrum.getPreferredSize().height : 0;
        if (height < scale(640)) bars = Math.round(bars * .72f);
        int gap = scale(6), action = Math.min(scale(34), width / 4);
        int thumb = stacked && width >= scale(380) ? scale(88) : 0;
        int leading = thumb == 0 ? 0 : thumb + gap * 2;
        int reserved = leading + 2 * action + 2 * gap;
        int statusHeight = status.isVisible() ? status.getPreferredSize().height + gap : 0;
        int edge = stacked ? thumb : width;
        // 短窗口的封面受高度约束。按收窄后的文字再测量，兼顾长歌名折行。
        if (!stacked) {
            int available = Math.max(0, height - 2 * margin - controls - bars - statusHeight - gap);
            edge = measureCover(width, available, reserved, action);
            width = cover.contentWidth(edge);
        }
        int x = (getWidth() - width) / 2;
        int textX = x + leading;
        int actionsX = x + width - 2 * action - gap;
        int textWidth = Math.max(0, width - reserved);
        int textHeight = metadata.heightFor(textWidth);
        int rowHeight = Math.max(action, textHeight);
        int info = rowHeight + statusHeight;
        int top = stacked ? margin : (height - edge - info - gap - bars - controls) / 2;
        int infoY = stacked ? top : top + edge;
        cover.setBounds(stacked ? x : (getWidth() - edge) / 2, top, edge, edge);
        int textY = infoY + (rowHeight - textHeight) / 2;
        metadata.setBounds(textX, textY, textWidth, textHeight);
        status.setBounds(textX, infoY + rowHeight + gap, textWidth, Math.max(0, statusHeight - gap));
        int rowY = infoY + (rowHeight - action) / 2;
        if (collect.getParent() == this) collect.setBounds(actionsX, rowY, action, action);
        if (more.getParent() == this) more.setBounds(actionsX + action + gap, rowY, action, action);
        int toolsY = stacked ? height - margin - controls - bars : infoY + info + gap;
        spectrum.setBounds(x, toolsY, width, bars);
        slot.setBounds(x, toolsY + bars, width, controls);
        int start = Math.max(infoY + info, top + thumb) + gap;
        reading.setBounds(scale(20), start, Math.max(0, getWidth() - scale(40)), Math.max(0, toolsY - start));
    }
}
