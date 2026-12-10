package net.doge.ui.widget.button;

import net.doge.ui.widget.base.VerticalEdgeFade;
import net.doge.ui.widget.button.base.BaseButton;
import net.doge.ui.widget.button.listener.ChangePaneButtonMouseAdapter;
import net.doge.ui.widget.button.ui.ChangePaneButtonUI;
import net.doge.util.ui.ScaleUtil;

import java.awt.*;

public class ChangePaneButton extends BaseButton {
    private final VerticalEdgeFade edgeFade = new VerticalEdgeFade();
    public ChangePaneButton() {
        init();
    }

    private void init() {
        addMouseListener(new ChangePaneButtonMouseAdapter(this));
    }

    @Override
    protected void paintComponent(Graphics g) {
        int distance = getUI().getPreferredSize(this).height > getHeight() ? ScaleUtil.scale(8) : 0;
        edgeFade.paint(g, getWidth(), getHeight(), distance, distance, graphics -> super.paintComponent(graphics));
    }

    public void transitionDrawMask(boolean drawMaskIncreasing) {
        ((ChangePaneButtonUI) getUI()).transitionDrawMask(drawMaskIncreasing);
    }
}
