package net.doge.ui.widget.button;

import net.doge.ui.typography.SwingText;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.ui.theme.ThemeManager;

import lombok.Getter;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.base.BaseButton;
import net.doge.ui.widget.button.listener.DialogButtonMouseAdapter;
import net.doge.util.core.text.HtmlUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;

/**
 * @author Doge
 * @description 对话框中的按钮自定义 UI
 * @date 2020/12/13
 */
public class DialogButton extends BaseButton implements ExtendedOpacitySupported {
    private static final HDEmptyBorder BORDER = new HDEmptyBorder(4, 15, 4, 15);

    private final OpacityTransition hover = new OpacityTransition(this);

    @Getter
    private float extendedOpacity = 1f;

    public DialogButton() {
        this(null, null);
    }

    public DialogButton(String text, Color foreground) {
        this(text, foreground, false);
    }

    // 常规按钮
    public DialogButton(String text, Color foreground, boolean htmlMode) {
        super(htmlMode ? SwingText.renderFontFallback(text) : text);
        setForeground(foreground == null ? ThemeManager.target().text : foreground);
        init();
    }

    private void init() {
        setRolloverEnabled(true);
        addMouseListener(new DialogButtonMouseAdapter(this));
        setBorder(BORDER);

        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing()) resetHover();
        });
    }

    public void transitionHighlightBg(boolean active) {
        hover.transitionTo(active && isEnabled() && isShowing());
    }

    public void setHighlightBg(boolean active) {
        hover.jumpTo(active && isEnabled() && isShowing());
    }

    // 弹层关闭和父组件切换可能没有 mouseExited，主动清除图标和背景的悬停状态。
    private void resetHover() {
        getModel().setRollover(false);
        hover.jumpTo(false);
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        if (!enabled && hover != null) resetHover();
    }

    public String getPlainText() {
        return HtmlUtil.strip(getText());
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
        Graphics2D g2d = GraphicsUtil.setup(g);
        // 使用当前过渡色绘制悬停层，按钮文字始终由主题或调用方管理。
        ThemeColors colors = ThemeManager.colors();
        float progress = hover.getProgress();
        float bgAlpha = .2f + .2f * progress;
        g2d.setColor(isEnabled() && getModel().isArmed() && getModel().isPressed() ? colors.pressedAccent
                : ColorContrast.mix(getForeground(), colors.hoverAccent, progress));
        GraphicsUtil.srcOver(g2d, extendedOpacity * (isEnabled() ? bgAlpha : bgAlpha * 0.5f));
        int arc = ScaleUtil.scale(8);
        CustomButton.paintMask(g2d, getWidth(), getHeight(), arc);
        GraphicsUtil.srcOver(g2d, extendedOpacity);
        super.paintComponent(g);
    }
}
