package net.doge.ui.widget.button;

import lombok.Getter;
import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.button.base.BaseButton;
import net.doge.ui.widget.button.listener.CustomButtonMouseAdapter;

import javax.swing.*;
import java.awt.*;

public class CustomButton extends BaseButton implements ExtendedOpacitySupported {
    private boolean parentHighlight;

    // 连续菜单行由父容器统一绘制移动背景，按钮仍保留图标和前景反馈。
    public void setParentHighlight(boolean parentHighlight) {
        this.parentHighlight = parentHighlight;
        hover.jumpTo(false);
    }

    private final OpacityTransition hover = new OpacityTransition(this);
    @Getter
    private float extendedOpacity = 1f;


    // 创建带本地化说明和无障碍名称的方形图标按钮。
    public static CustomButton icon(String icon, String label, int size) {
        return icon(icon, label, size, 0);
    }

    // 点击区域和图标尺寸独立，工具栏可以复用播放控件的大号矢量素材。
    public static CustomButton icon(String icon, String label, int size, int iconSize) {
        CustomButton button = new CustomButton(ThemeIcon.load(icon, iconSize));
        button.setPreferredSize(new HDDimension(size, size));
        String name = I18n.getText(label);
        button.setToolTipText(name);
        button.getAccessibleContext().setAccessibleName(name);
        return button;
    }

    public CustomButton() {
        this(null, null);
    }

    public CustomButton(String text) {
        this(text, null);
    }

    public CustomButton(Icon icon) {
        this(null, icon);
    }

    public CustomButton(String text, Icon icon) {
        super(text, icon);
        init();
    }

    private void init() {
        addMouseListener(new CustomButtonMouseAdapter(this));

        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing())
                hover.jumpTo(false);
        });
    }

    public void transitionDrawBg(boolean active) {
        if (hover == null || parentHighlight) return;
        if (ThemeManager.reduceMotion || !isShowing()) hover.jumpTo(active && isEnabled() && isShowing());
        else hover.transitionTo(active && isEnabled());
    }

    @Override
    public void setEnabled(boolean b) {
        super.setEnabled(b);
        if (!b) transitionDrawBg(false);
    }

    @Override
    public void setExtendedOpacity(float extendedOpacity) {
        this.extendedOpacity = extendedOpacity;
        repaint();
    }

    @Override
    public void setTreeExtendedOpacity(float extendedOpacity) {
        SwingUtil.setTreeExtendedOpacity(this, extendedOpacity);
    }

    // 允许布局与缩放产生一像素舍入误差，长按钮仍使用圆角矩形。
    static void paintMask(Graphics2D canvas, int width, int height, int radius) {
        if (width <= 0 || height <= 0) return;
        int edge = Math.min(width, height);
        if (Math.abs(width - height) <= 1) canvas.fillOval((width - edge) / 2, (height - edge) / 2, edge, edge);
        else canvas.fillRoundRect(0, 0, width, height, Math.min(radius, edge), Math.min(radius, edge));
    }

    @Override
    public void paintComponent(Graphics g) {
        // 画背景
        if (hover.getProgress() > 0) {
            Graphics2D g2d = GraphicsUtil.setup(g);
            int w = getWidth(), h = getHeight();
            GraphicsUtil.srcOver(g2d, extendedOpacity * .2f * hover.getProgress());
            Color hoverColor = getModel().isPressed() ? ThemeManager.colors().pressedAccent : ThemeManager.colors().hoverAccent;
            g2d.setColor(hoverColor);
            paintMask(g2d, w, h, ScaleUtil.scale(12));
        }
        GraphicsUtil.srcOver(g, extendedOpacity);
        super.paintComponent(g);
    }
}
