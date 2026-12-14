package net.doge.ui.widget.toolbar;

import net.doge.ui.UiAppearance;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

public class CustomToolBar extends JToolBar {
    public CustomToolBar() {
        init();
    }

    private void init() {
        UiAppearance.track(this);
        setOpaque(false);
        setFloatable(false);
        setBorder(null);
        bindDirection(KeyEvent.VK_LEFT, -1);
        bindDirection(KeyEvent.VK_RIGHT, 1);
    }

    // 方向键只在可见的命令间移动，文本框和下拉框保留原来的方向键语义。
    private void bindDirection(int key, int direction) {
        String name = "toolbar.move." + direction;
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key, 0), name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                Component focus = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
                if (!(focus instanceof AbstractButton) || focus.getParent() != CustomToolBar.this) return;
                var buttons = java.util.Arrays.stream(getComponents())
                        .filter(c -> c instanceof AbstractButton && c.isShowing() && c.isEnabled() && c.getWidth() > 0)
                        .sorted(java.util.Comparator.comparingInt((Component c) -> c.getY() + c.getHeight() / 2)
                                .thenComparingInt(Component::getX))
                        .toList();
                int start = buttons.indexOf(focus);
                if (start < 0) return;
                for (int i = 1; i < buttons.size(); i++)
                    if (buttons.get(Math.floorMod(start + i * direction, buttons.size())).requestFocusInWindow()) return;
            }
        });
    }

    @Override
    protected void addImpl(Component c, Object constraints, int index) {
        super.addImpl(c, constraints, index);
        if (c instanceof AbstractButton button) {
            button.setFocusable(true);
            button.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "toolbar.activate");
            button.getActionMap().put("toolbar.activate", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (button.isEnabled() && button.isShowing() && button.getWidth() > 0) button.doClick(0);
                }
            });
        }
    }
}
