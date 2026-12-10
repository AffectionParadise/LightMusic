package net.doge.ui.widget.dialog;

import lombok.Setter;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.ui.MainFrame;
import net.doge.ui.widget.dialog.base.AbstractShadowDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.util.core.StringUtil;
import net.doge.util.core.text.HtmlUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description 自定义淡入淡出 Toast 式对话框
 * @date 2021/1/5
 */
public class TipDialog extends AbstractShadowDialog {
    private static final int TOP_MARGIN = ScaleUtil.scale(64);
    private static final int SLIDE_DISTANCE = ScaleUtil.scale(18);
    private static final long FADE_IN_DURATION_NANOS = 190_000_000L;
    private static final long FADE_OUT_DURATION_NANOS = 150_000_000L;

    private final Font font = Fonts.NORMAL_MEDIUM;
    @Setter
    private int ms;
    private boolean closing;
    private boolean useDefaultLocation;
    private long animationStart;
    private float startProgress;
    private float progress;

    private String message = "";
    private final CustomLabel messageLabel = new CustomLabel(message);

    private final Timer animationTimer = new Timer(15, e -> updateAnimation());
    private final Timer closeTimer = new Timer(0, e -> transitionClose());

    public TipDialog(MainFrame f, int ms) {
        this(f, null, ms);
    }

    public TipDialog(MainFrame f, String message) {
        this(f, message, false);
    }

    public TipDialog(MainFrame f, String message, boolean onTop) {
        this(f, message, 2000, onTop);
    }

    public TipDialog(MainFrame f, String message, int ms) {
        this(f, message, ms, false);
    }

    public TipDialog(MainFrame f, String message, int ms, boolean onTop) {
        super(f);
        setMessage(message);
        this.ms = ms;
        initView();
        closeTimer.setRepeats(false);
        setAlwaysOnTop(onTop);
    }

    public boolean notEmpty() {
        return StringUtil.notEmpty(HtmlUtil.strip(message));
    }

    public void setMessage(String message) {
        this.message = message;
        messageLabel.setText(message);
        repaint();
    }

    public void updateSize() {
        String text = message != null && message.startsWith("<html>") ? HtmlUtil.strip(message) : message;
        int available = f.getWidth() - ScaleUtil.scale(80) - 2 * pixels;
        int width = Math.min(ScaleUtil.scale(460), Math.max(ScaleUtil.scale(140), available));
        messageLabel.setText(HtmlUtil.renderFontFallback(HtmlUtil.wrapLineByWidth(text, width, font.getSize())));
        Dimension textSize = messageLabel.getPreferredSize();
        setSize(new Dimension(textSize.width + ScaleUtil.scale(60) + 2 * pixels,
                textSize.height + ScaleUtil.scale(40) + 2 * pixels));
    }

    private void initView() {
        Color textColor = UIStyleStorage.currUIStyle.getTextColor();
        messageLabel.setForeground(textColor);
        messageLabel.setFont(font);
        globalPanel.add(messageLabel, BorderLayout.CENTER);
    }

    // 从当前进度继续动画，快速关闭或重新弹出时保持位置连续
    private void startAnimation(boolean closing) {
        this.closing = closing;
        startProgress = progress;
        animationStart = System.nanoTime();
        animationTimer.start();
    }

    // 按实际耗时推进进出场动画，完全出现后开始计算停留时间
    private void updateAnimation() {
        long duration = closing ? FADE_OUT_DURATION_NANOS : FADE_IN_DURATION_NANOS;
        float elapsed = (float) (System.nanoTime() - animationStart) / duration;
        progress = closing ? Math.max(0f, startProgress - elapsed) : Math.min(1f, startProgress + elapsed);
        applyAnimationFrame();
        if (closing ? progress > 0f : progress < 1f) return;

        animationTimer.stop();
        if (closing) close();
        else if (ms > 0) {
            closeTimer.setInitialDelay(ms);
            closeTimer.restart();
        }
    }

    // 默认提示相对主窗口上沿滑动，手动定位的提示只更新透明度
    private void applyAnimationFrame() {
        float eased = progress * progress * (3f - 2f * progress);
        if (useDefaultLocation) {
            int x = f.getX() + (f.getWidth() - getWidth()) / 2;
            int y = f.getY() + TOP_MARGIN - Math.round((1f - eased) * SLIDE_DISTANCE);
            if (x != getX() || y != getY()) setLocation(x, y);
        }
        setOpacity(eased);
    }

    public void showDialog() {
        showDialog(true);
    }

    public void showDialog(boolean resetLocation) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> showDialog(resetLocation));
            return;
        }
        if (isVisible()) {
            if (closing) startAnimation(false);
            else if (closeTimer.isRunning()) closeTimer.restart();
            return;
        }

        updateSize();
        updateBgImg();
        useDefaultLocation = resetLocation;
        progress = 0f;
        applyAnimationFrame();
        f.currDialogs.add(this);
        setVisible(true);
        startAnimation(false);
    }

    public void transitionClose() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::transitionClose);
            return;
        }
        if (!isVisible() || closing) return;
        closeTimer.stop();
        startAnimation(true);
    }
}
