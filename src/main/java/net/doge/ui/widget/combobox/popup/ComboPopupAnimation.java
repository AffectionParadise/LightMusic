package net.doge.ui.widget.combobox.popup;

import net.doge.ui.widget.popup.PopupMotion;

import javax.swing.*;
import java.awt.*;

// 下拉框将列表坐标和箭头重绘适配到公共弹层动画。
final class ComboPopupAnimation {
    private final CustomComboPopup popup;
    private final PopupMotion motion;
    private int row = -1;

    ComboPopupAnimation(CustomComboPopup popup) {
        this.popup = popup;
        motion = new PopupMotion(() -> {
            popup.repaint();
            if (popup.getInvoker() != null) popup.getInvoker().repaint();
        }, open -> popup.getController().animationFinished(open));
    }

    void run(boolean open) {
        motion.run(open);
    }

    float progress() {
        return motion.progress();
    }

    void highlight(int index) {
        if (row == index) return;
        row = index;
        motion.highlight(bounds(popup.getList().getWidth()), true);
    }

    private Rectangle bounds(int width) {
        JList<?> list = popup.getList();
        Rectangle cell = row < 0 || row >= list.getModel().getSize() ? null : list.getCellBounds(row, row);
        return cell == null ? null : new Rectangle(0, cell.y, width, cell.height);
    }

    void paintHighlight(Graphics2D canvas, int width) {
        motion.highlight(bounds(width), false);
        motion.paintHighlight(canvas, false);
    }

    void paint(Graphics g, boolean above, java.util.function.Consumer<Graphics> painter) {
        motion.paint(g, popup.getWidth(), popup.getHeight(), 0, above ? 1 : -1, painter);
    }

    void reset() {
        motion.reset();
        row = -1;
    }
}
