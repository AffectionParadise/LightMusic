package net.doge.ui.widget.button;

import net.doge.ui.typography.SwingText;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.ui.theme.ThemeManager;

import lombok.Getter;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.base.BaseButton;
import net.doge.ui.widget.button.listener.DialogButtonMouseAdapter;
import net.doge.util.core.text.HtmlUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;

import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description 对话框中的按钮自定义 UI
 * @date 2020/12/13
 */
public class DialogButton extends BaseButton implements ExtendedOpacitySupported {
    private static final HDEmptyBorder BORDER = new HDEmptyBorder(4, 15, 4, 15);

    private boolean highlightBgIncreasing;
    private Timer highlightBgTimer;
    private final float startBgAlpha = 0.2f;
    private final float destBgAlpha = 0.4f;
    private float bgAlpha = startBgAlpha;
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

        highlightBgTimer = new Timer(2, e -> {
            if (highlightBgIncreasing) bgAlpha = Math.min(destBgAlpha, bgAlpha + 0.005f);
            else bgAlpha = Math.max(startBgAlpha, bgAlpha - 0.005f);
            if (bgAlpha <= startBgAlpha || bgAlpha >= destBgAlpha) highlightBgTimer.stop();
            repaint();
        });
    }

    public void transitionHighlightBg(boolean drawBgIncreasing) {
        if (!isEnabled()) return;
        this.highlightBgIncreasing = drawBgIncreasing;
        if (highlightBgTimer.isRunning()) return;
        highlightBgTimer.start();
    }

    public void setHighlightBg(boolean highlightBg) {
        if (!isEnabled()) return;
        highlightBgTimer.stop();
        bgAlpha = highlightBg ? destBgAlpha : startBgAlpha;
        repaint();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        if (!enabled && highlightBgTimer != null) {
            highlightBgTimer.stop();
            bgAlpha = startBgAlpha;
            repaint();
        }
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
        double progress = (bgAlpha - startBgAlpha) / (destBgAlpha - startBgAlpha);
        g2d.setColor(isEnabled() && getModel().isPressed() ? colors.pressedAccent
                : ColorContrast.mix(getForeground(), colors.hoverAccent, progress));
        GraphicsUtil.srcOver(g2d, extendedOpacity * (isEnabled() ? bgAlpha : bgAlpha * 0.5f));
        int arc = ScaleUtil.scale(8);
        g2d.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
        GraphicsUtil.srcOver(g2d, extendedOpacity);
        super.paintComponent(g);
    }
}
