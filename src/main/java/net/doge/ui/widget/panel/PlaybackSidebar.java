package net.doge.ui.widget.panel;

import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;
import java.util.function.IntSupplier;

/**
 * 在播放页左侧为封面、曲目信息和悬浮控制预留位置。
 */
public final class PlaybackSidebar extends CustomPanel {
    private final JComponent cover;
    private final JComponent metadata;
    private final JComponent collectButton;
    private final JComponent moreButton;
    private final JComponent spectrum;
    private final JComponent controlsSlot;
    private final IntSupplier controlsHeight;
    private final int sideMargin = ScaleUtil.scale(24);
    private final int verticalMargin = ScaleUtil.scale(16);
    private final int buttonGap = ScaleUtil.scale(6);

    public PlaybackSidebar(JComponent cover, JComponent metadata, JComponent collectButton, JComponent moreButton,
                           JComponent spectrum, JComponent controlsSlot, IntSupplier controlsHeight) {
        super(null);
        this.cover = cover;
        this.metadata = metadata;
        this.collectButton = collectButton;
        this.moreButton = moreButton;
        this.spectrum = spectrum;
        this.controlsSlot = controlsSlot;
        this.controlsHeight = controlsHeight;
        add(cover);
        add(metadata);
        add(spectrum);
        add(controlsSlot);
    }

    // 文字在信息区的固定宽度内居中折行
    public int getMetadataWidth() {
        return Math.min(ScaleUtil.scale(440), Math.max(0, getWidth() - 2 * sideMargin));
    }

    // 封面按剩余高度收缩，再用整组的高度计算上下留白
    @Override
    public void doLayout() {
        int width = getMetadataWidth();
        int x = (getWidth() - width) / 2;
        int available = Math.max(0, getHeight() - 2 * verticalMargin);
        int controls = Math.min(controlsHeight.getAsInt(), available);
        int spectrumHeight = spectrum.isVisible() ? Math.min(spectrum.getPreferredSize().height, available - controls) : 0;
        int toolsHeight = controls + spectrumHeight;
        int toolsGap = Math.min(ScaleUtil.scale(9), available - toolsHeight);
        Dimension collectSize = collectButton.getPreferredSize(), moreSize = moreButton.getPreferredSize();
        int actionGap = Math.min(buttonGap, width / 4);
        int actionsWidth = Math.min(width, collectSize.width + actionGap + moreSize.width);
        int infoSpace = available - toolsHeight - toolsGap;
        int actionsHeight = Math.min(infoSpace, Math.max(collectSize.height, moreSize.height));
        int rowGap = Math.min(ScaleUtil.scale(3), infoSpace - actionsHeight);
        int textHeight = Math.min(metadata.getPreferredSize().height, infoSpace - actionsHeight - rowGap);
        int infoHeight = textHeight + rowGap + actionsHeight;
        int coverSpace = infoSpace - infoHeight;
        int coverGap = Math.min(ScaleUtil.scale(3), coverSpace);
        int edge = Math.round(Math.min(width, coverSpace - coverGap) * 0.9f);
        int y = (getHeight() - edge - coverGap - infoHeight - toolsGap - toolsHeight) / 2;
        cover.setBounds((getWidth() - edge) / 2, y, edge, edge);
        int infoY = y + edge + coverGap;
        metadata.setBounds(x, infoY, width, textHeight);
        int actionsX = x + width - actionsWidth;
        int actionsY = infoY + infoHeight - actionsHeight;
        int collectWidth = Math.min(collectSize.width, (actionsWidth - actionGap) / 2);
        layoutInfoButton(collectButton, actionsX, actionsY, collectWidth, actionsHeight);
        layoutInfoButton(moreButton, actionsX + collectWidth + actionGap, actionsY,
                actionsWidth - collectWidth - actionGap, actionsHeight);
        int toolsY = infoY + infoHeight + toolsGap;
        int spectrumInset = Math.min(ScaleUtil.scale(8), width / 2);
        spectrum.setBounds(x + spectrumInset, toolsY, width - 2 * spectrumInset, spectrumHeight);
        controlsSlot.setBounds(x, toolsY + spectrumHeight, width, controls);
    }

    // 让收藏和三点按钮对齐在同一行
    private void layoutInfoButton(JComponent button, int x, int y, int width, int rowHeight) {
        if (button.getParent() != this) return;
        int height = Math.min(rowHeight, button.getPreferredSize().height);
        button.setBounds(x, y + (rowHeight - height) / 2, width, height);
    }
}
