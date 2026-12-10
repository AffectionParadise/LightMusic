package net.doge.ui.widget.checkbox;

import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.util.core.img.ImageUtil;
import net.doge.util.lmdata.manager.LMIconManager;
import net.doge.util.ui.GraphicsUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;

/**
 * 在固定边框内淡入淡出勾号，供设置、普通对话框和菜单共用。
 */
public final class AnimatedCheckBoxIcon implements Icon {
    private static final ImageIcon UNCHECKED_ICON = LMIconManager.getIcon("dialog.unchecked");
    private static final ImageIcon CHECKED_ICON = LMIconManager.getIcon("dialog.checked");

    private final OpacityTransition selection;
    private Icon unchecked;
    private Icon checked;

    public AnimatedCheckBoxIcon(AbstractButton button) {
        selection = new OpacityTransition(button);
        selection.transitionTo(button.isSelected());
        button.addItemListener(e -> selection.transitionTo(button.isSelected()));
        updateStyle();
    }

    // 主题切换时重新着色，保留当前动画进度
    public void updateStyle() {
        Color color = UIStyleStorage.currUIStyle.getIconColor();
        unchecked = ImageUtil.dye(UNCHECKED_ICON, color);
        checked = ImageUtil.dye(CHECKED_ICON, color);
    }

    @Override
    public void paintIcon(Component component, Graphics g, int x, int y) {
        Graphics2D canvas = (Graphics2D) g.create();
        Composite composite = canvas.getComposite();
        float opacity = composite instanceof AlphaComposite ? ((AlphaComposite) composite).getAlpha() : 1f;
        if (!component.isEnabled()) opacity *= 0.5f;
        GraphicsUtil.srcOver(canvas, opacity);
        unchecked.paintIcon(component, canvas, x, y);

        float progress = selection.getProgress();
        if (progress > 0f) {
            int inset = ScaleUtil.scale(3);
            canvas.clipRect(x + inset, y + inset, getIconWidth() - 2 * inset, getIconHeight() - 2 * inset);
            GraphicsUtil.srcOver(canvas, opacity * progress);
            checked.paintIcon(component, canvas, x, y);
        }
        canvas.dispose();
    }

    @Override
    public int getIconWidth() {
        return unchecked.getIconWidth();
    }

    @Override
    public int getIconHeight() {
        return unchecked.getIconHeight();
    }
}
