package net.doge.ui.widget.scrollpane.viewport;

import lombok.Setter;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.widget.base.VerticalEdgeFade;
import net.doge.ui.widget.list.ListLoading;
import net.doge.ui.widget.textarea.CustomTextArea;

import javax.swing.*;
import java.awt.*;

public class CustomViewport extends JViewport {
    @Setter
    private boolean edgeFaded;
    @Setter
    private java.util.function.Supplier<Rectangle> readableArea;
    private final VerticalEdgeFade fade = new VerticalEdgeFade();
    private static final int LYRIC_FADE = ScaleUtil.scale(200);
    private static final int TEXT_FADE = ScaleUtil.scale(14);

    public CustomViewport() {
        setOpaque(false);
        setScrollMode(SIMPLE_SCROLL_MODE);
    }

    // 提示显示时子项重绘需经过容器，防止悬停或滚动将提示局部擦除。
    @Override
    protected boolean isPaintingOrigin() {
        return edgeFaded || ListLoading.visible(this) || super.isPaintingOrigin();
    }

    @Override
    public void paint(Graphics g) {
        Component view = getView();
        int position = getViewPosition().y;
        int edge = Math.min(LYRIC_FADE, getHeight() / 5);
        int top = edgeFaded ? edge : position > 0 ? TEXT_FADE : 0;
        int bottom = edgeFaded ? edge
                : view != null && view.getHeight() > position + getHeight() ? TEXT_FADE : 0;
        // 在跟随阅读时把整段高亮文字留在渐隐区之外。
        Rectangle area = readableArea == null ? null : readableArea.get();
        if (area != null && area.y >= position && area.y + area.height <= position + getHeight()) {
            top = Math.min(top, area.y - position);
            bottom = Math.min(bottom, position + getHeight() - area.y - area.height);
        }
        fade.paint(g, getWidth(), getHeight(), top, bottom, super::paint);
        ListLoading.paint(this, g);
        if (view instanceof CustomTextArea) ((CustomTextArea) view).paintFocusOutline(g, getWidth(), getHeight());
    }
}
