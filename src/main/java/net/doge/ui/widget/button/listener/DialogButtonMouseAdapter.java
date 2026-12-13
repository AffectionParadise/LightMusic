package net.doge.ui.widget.button.listener;

import net.doge.ui.widget.button.DialogButton;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

// 监听器只控制悬停进度，主题切换后不再把之前的前景色写回按钮。
public class DialogButtonMouseAdapter extends MouseAdapter {
    private final DialogButton button;

    public DialogButtonMouseAdapter(DialogButton button) {
        this.button = button;
    }

    @Override
    public void mouseEntered(MouseEvent e) {
        button.transitionHighlightBg(true);
    }

    @Override
    public void mouseExited(MouseEvent e) {
        button.transitionHighlightBg(false);
    }
}
