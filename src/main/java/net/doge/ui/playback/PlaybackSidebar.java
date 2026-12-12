package net.doge.ui.playback;

import net.doge.ui.widget.panel.CustomPanel;

import javax.swing.*;
import java.awt.*;
import java.util.function.IntSupplier;

import static net.doge.infra.image.ScaleUtil.scale;

// 先为控件和文字分配空间，再确定封面边长，整组按实际内容高度居中。
public final class PlaybackSidebar extends CustomPanel {
    private final JComponent cover, status, collect, more, spectrum, slot;
    private final PlaybackMetadata metadata;
    private final IntSupplier controlsHeight;
    private final Rectangle reading = new Rectangle();
    private boolean stacked;

    public PlaybackSidebar(JComponent cover, PlaybackMetadata metadata, JComponent status,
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

    public int getMetadataWidth() {
        int margin = scale(getWidth() < scale(400) ? 16 : 28);
        return Math.max(0, Math.min(scale(stacked ? 560 : 440), getWidth() - margin * 2));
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
        int x = (getWidth() - width) / 2, margin = scale(height < scale(640) ? 8 : 16);
        int controls = Math.min(height, controlsHeight.getAsInt());
        int bars = spectrum.isVisible() ? spectrum.getPreferredSize().height : 0;
        if (height < scale(640)) bars = Math.round(bars * .72f);
        int gap = scale(6), action = Math.min(scale(34), width / 4);
        int thumb = stacked && width >= scale(380) ? scale(88) : 0;
        int textWidth = width - thumb, textHeight = metadata.heightFor(textWidth);
        int info = textHeight + gap + action;
        int available = Math.max(0, height - 2 * margin - controls - bars - info - gap);
        int edge = stacked ? thumb : Math.min(width, available);
        int top = stacked ? margin : (height - edge - info - gap - bars - controls) / 2;
        int infoY = stacked ? top : top + edge;
        cover.setBounds(stacked ? x : (getWidth() - edge) / 2, top, edge, edge);
        metadata.setBounds(x + thumb, infoY, textWidth, textHeight);
        int rowY = infoY + textHeight + gap;
        int actionsX = x + width - 2 * action - gap;
        if (collect.getParent() == this) collect.setBounds(actionsX, rowY, action, action);
        if (more.getParent() == this) more.setBounds(actionsX + action + gap, rowY, action, action);
        status.setBounds(x + thumb, rowY, Math.max(0, actionsX - x - thumb - gap), action);
        int toolsY = stacked ? height - margin - controls - bars : rowY + action + gap;
        int inset = scale(8);
        spectrum.setBounds(x + inset, toolsY, Math.max(0, width - 2 * inset), bars);
        slot.setBounds(x, toolsY + bars, width, controls);
        int start = Math.max(rowY + action, top + thumb) + gap;
        reading.setBounds(scale(20), start, Math.max(0, getWidth() - scale(40)), Math.max(0, toolsY - start));
    }
}
