package net.doge.ui.catalog;

import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.panel.CustomPanel;

import javax.swing.*;
import java.awt.*;

// 给歌单 ID 选项同时过渡占位宽度和透明度
public final class PlaylistIdSlot extends CustomPanel {
    private final int gap = ScaleUtil.scale(10);
    private final OpacityTransition reveal = new OpacityTransition(this, this::refreshReveal);
    private boolean revealed;

    private final AbstractButton netPlaylistIdCheckBox;

    public PlaylistIdSlot(AbstractButton checkBox) {
        super(null);
        netPlaylistIdCheckBox = checkBox;
        add(netPlaylistIdCheckBox);
        setVisible(false);
    }

    public void setRevealed(boolean visible) {
        revealed = visible;
        netPlaylistIdCheckBox.setEnabled(visible);
        if (visible) setVisible(true);
        reveal.transitionTo(visible);
    }

    private void refreshReveal() {
        if (!revealed && reveal.getProgress() == 0) setVisible(false);
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = netPlaylistIdCheckBox.getPreferredSize();
        return new Dimension(Math.round((size.width + gap) * reveal.getProgress()), size.height);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(0, getPreferredSize().height);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    public void doLayout() {
        Dimension size = netPlaylistIdCheckBox.getPreferredSize();
        netPlaylistIdCheckBox.setBounds(gap, (getHeight() - size.height) / 2, size.width, size.height);
    }

    @Override
    protected void paintChildren(Graphics g) {
        Graphics2D canvas = (Graphics2D) g.create();
        GraphicsUtil.srcOver(canvas, reveal.getProgress());
        super.paintChildren(canvas);
        canvas.dispose();
    }
}
