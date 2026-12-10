package net.doge.ui.widget.scrollpane.viewport;

import lombok.Setter;
import net.doge.ui.widget.base.VerticalEdgeFade;
import net.doge.ui.widget.textarea.CustomTextArea;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;

public class CustomViewport extends JViewport {
    @Setter
    private boolean edgeFaded;
    private final VerticalEdgeFade fade = new VerticalEdgeFade();
    private static final int LYRIC_FADE = ScaleUtil.scale(200);
    private static final int TEXT_FADE = ScaleUtil.scale(14);

    public CustomViewport() {
        setOpaque(false);
        setScrollMode(SIMPLE_SCROLL_MODE);
    }

    @Override
    public void paint(Graphics g) {
        Component view = getView();
        int position = getViewPosition().y;
        int top = edgeFaded ? LYRIC_FADE : position > 0 ? TEXT_FADE : 0;
        int bottom = edgeFaded ? LYRIC_FADE
                : view != null && view.getHeight() > position + getHeight() ? TEXT_FADE : 0;
        fade.paint(g, getWidth(), getHeight(), top, bottom, super::paint);
        if (view instanceof CustomTextArea) ((CustomTextArea) view).paintFocusOutline(g, getWidth(), getHeight());
    }
}
