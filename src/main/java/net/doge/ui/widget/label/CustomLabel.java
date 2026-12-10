package net.doge.ui.widget.label;

import lombok.Getter;
import lombok.Setter;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.VerticalEdgeFade;
import net.doge.util.core.StringUtil;
import net.doge.util.core.img.ImageUtil;
import net.doge.util.ui.GraphicsUtil;
import net.doge.util.ui.ScaleUtil;
import net.doge.util.ui.SwingUtil;

import javax.swing.*;
import java.awt.*;

public class CustomLabel extends JLabel implements ExtendedOpacitySupported {
    @Setter
    private boolean drawBg;
    @Setter
    private Color bgColor;
    @Getter
    protected float opacity = 1f;
    private float destOpacity = 1f;
    private final Timer opacityTimer;
    private VerticalEdgeFade edgeFade;
    @Getter
    private float extendedOpacity = 1f;

    public CustomLabel() {
        this(null, null);
    }

    public CustomLabel(String text) {
        this(text, null);
    }

    public CustomLabel(Icon icon) {
        this(null, icon);
    }

    public CustomLabel(String text, Icon icon) {
        super(text, icon, CENTER);
        setFont(Fonts.NORMAL);
        setVerticalAlignment(CENTER);

        opacityTimer = new Timer(0, e -> {
            if (opacity < destOpacity) opacity = Math.min(destOpacity, opacity + 0.005f);
            else if (opacity > destOpacity) opacity = Math.max(destOpacity, opacity - 0.005f);
            else ((Timer) e.getSource()).stop();
            repaint();
        });
    }

    public void transitionOpacity(float opacity) {
        this.destOpacity = opacity;
        if (opacityTimer.isRunning()) return;
        opacityTimer.start();
    }

    public void setOpacity(float opacity) {
        // 设置透明度时打断透明度动画
        if (opacityTimer.isRunning()) opacityTimer.stop();
        this.opacity = opacity;
    }

    // 根据主题色更新图标
    public void updateIconStyle() {
        Icon icon = getIcon();
        if (icon == null) return;
        setIcon(ImageUtil.dye((ImageIcon) icon, UIStyleStorage.currUIStyle.getIconColor()));
    }

    // 是否为空文本
    public boolean isTextEmpty() {
        return StringUtil.isEmpty(getText());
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

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        // 画背景
        if (drawBg) {
            canvas.setColor(bgColor);
            GraphicsUtil.srcOver(canvas, extendedOpacity * 0.1f);
            int arc = ScaleUtil.scale(10);
            canvas.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
        }
        GraphicsUtil.srcOver(canvas);
        if (!isTextEmpty() && getUI().getPreferredSize(this).height > getHeight()) {
            int distance = ScaleUtil.scale(8);
            int alignment = getVerticalAlignment();
            if (edgeFade == null) edgeFade = new VerticalEdgeFade();
            edgeFade.paint(canvas, getWidth(), getHeight(), alignment == TOP ? 0 : distance,
                    alignment == BOTTOM ? 0 : distance, this::paintContent);
        } else paintContent(canvas);
        canvas.dispose();
    }

    // 离屏绘制文字时保留标签原有的透明度
    private void paintContent(Graphics g) {
        GraphicsUtil.srcOver(g, extendedOpacity * opacity);
        super.paintComponent(g);
    }
}
