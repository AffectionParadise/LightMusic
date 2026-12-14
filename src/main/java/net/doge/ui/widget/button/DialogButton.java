package net.doge.ui.widget.button;

import net.doge.ui.typography.SwingText;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.ui.theme.ThemeManager;

import lombok.Getter;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.base.BaseButton;
import net.doge.util.core.text.HtmlUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;

import javax.swing.*;
import javax.swing.plaf.metal.MetalButtonUI;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseEvent;
import java.awt.event.KeyEvent;

/**
 * @author Doge
 * @description 对话框中的按钮自定义 UI
 * @date 2020/12/13
 */
public class DialogButton extends BaseButton implements ExtendedOpacitySupported {
    private static final HDEmptyBorder BORDER = new HDEmptyBorder(4, 15, 4, 15);

    public enum Role { PRIMARY, SECONDARY, LIGHT, DANGER }

    private Role role = Role.SECONDARY;
    private boolean compact;
    private boolean keyboardFocus;
    private final OpacityTransition hover = new OpacityTransition(this, this::repaint, 100, 140);
    private final OpacityTransition press = new OpacityTransition(this, this::repaint, 0, 90);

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
        compact = htmlMode;
        init();
    }

    @Override
    public void updateUI() {
        setUI(new MetalButtonUI() {
            @Override
            protected Color getDisabledTextColor() {
                return ThemeManager.colors().disabled;
            }
        });
    }

    private void init() {
        setRolloverEnabled(true);
        setFocusable(true);
        setRequestFocusEnabled(false);
        setIconTextGap(ScaleUtil.scale(6));
        addChangeListener(e -> {
            ButtonModel model = getModel();
            transitionHighlightBg(model.isRollover());
            if (isShowing() && model.isEnabled() && model.isArmed() && model.isPressed()) press.jumpTo(true);
            else press.transitionTo(false);
        });
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                keyboardFocus = event.getOppositeComponent() != null && !event.isTemporary();
                repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                keyboardFocus = false;
                resetHover();
            }
        });
        setBorder(BORDER);

        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing()) resetHover();
        });
    }

    // 鼠标不主动抢焦点，键盘导航和按键激活才显示焦点环。
    @Override
    protected void processMouseEvent(MouseEvent event) {
        if (event.getID() == MouseEvent.MOUSE_PRESSED) keyboardFocus = false;
        super.processMouseEvent(event);
    }

    @Override
    protected void processKeyEvent(KeyEvent event) {
        if (event.getID() == KeyEvent.KEY_PRESSED) keyboardFocus = true;
        super.processKeyEvent(event);
    }

    // 按操作语义选色，主题切换时随当前过渡帧更新。
    public DialogButton role(Role role) {
        this.role = role;
        if (getIcon() instanceof ThemeIcon)
            setIcon(((ThemeIcon) getIcon()).tint(iconColor(ThemeManager.target())));
        repaint();
        return this;
    }

    // 实底按钮的图标和文字使用相同的对比色。
    public Color iconColor(ThemeColors colors) {
        if (role == Role.PRIMARY) return colors.onAccent;
        if (role == Role.DANGER) return ColorContrast.readable(colors.error);
        return colors.icon;
    }

    public DialogButton compact() {
        compact = true;
        revalidate();
        return this;
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        if (isPreferredSizeSet()) return size;
        int height = ScaleUtil.scale(compact ? 32 : 36);
        if (getIcon() != null && (getText() == null || getText().isEmpty())) {
            int side = Math.max(height, Math.max(getIcon().getIconWidth(), getIcon().getIconHeight()) + ScaleUtil.scale(10));
            return new Dimension(side, side);
        }
        return new Dimension(Math.max(size.width, compact ? 0 : ScaleUtil.scale(76)), Math.max(size.height, height));
    }

    @Override
    public Dimension getMaximumSize() {
        return isMaximumSizeSet() ? super.getMaximumSize() : getPreferredSize();
    }

    @Override
    public Color getForeground() {
        if (role == null) return super.getForeground();
        ThemeColors colors = ThemeManager.colors();
        if (role == Role.PRIMARY) return colors.onAccent;
        if (role == Role.DANGER) return ColorContrast.readable(colors.error);
        return super.getForeground();
    }

    public void transitionHighlightBg(boolean active) {
        hover.transitionTo(active && isEnabled() && isShowing());
    }

    public void setHighlightBg(boolean active) {
        hover.jumpTo(active && isEnabled() && isShowing());
    }

    // 弹层关闭和父组件切换可能没有 mouseExited，主动清除图标和背景的悬停状态。
    private void resetHover() {
        // 先取消武装，避免清除按压时触发一次点击。
        getModel().setArmed(false);
        getModel().setPressed(false);
        getModel().setRollover(false);
        press.jumpTo(false);
        hover.jumpTo(false);
    }

    @Override
    public void setEnabled(boolean enabled) {
        if (!enabled && hover != null) resetHover();
        super.setEnabled(enabled);
        setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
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
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        try {
            ThemeColors colors = ThemeManager.colors();
            float hot = hover.getProgress(), down = press.getProgress();
            boolean solid = role == Role.PRIMARY || role == Role.DANGER;
            Color base = role == Role.DANGER ? colors.error : colors.accent;
            Color fill = solid ? ColorContrast.mix(base, role == Role.DANGER ? Color.WHITE : colors.hoverAccent,
                    hot * (role == Role.DANGER ? .12 : 1)) : ColorContrast.mix(colors.text, colors.hoverAccent, hot);
            fill = ColorContrast.mix(fill, Color.BLACK, .16 * down);
            float alpha = solid ? 1f : (role == Role.LIGHT ? 0f : .11f) + .12f * hot + .12f * down;
            GraphicsUtil.srcOver(canvas, extendedOpacity * (isEnabled() ? alpha : alpha * .32f));
            canvas.setColor(fill);
            int arc = ScaleUtil.scale(18);
            CustomButton.paintMask(canvas, getWidth(), getHeight(), arc);
            if (keyboardFocus && hasFocus() && isEnabled()) {
                GraphicsUtil.srcOver(canvas, extendedOpacity);
                canvas.setColor(solid ? getForeground() : colors.focus);
                int inset = ScaleUtil.scale(2);
                canvas.setStroke(new BasicStroke(ScaleUtil.scale(2)));
                int curve = Math.abs(getWidth() - getHeight()) <= 1 ? getHeight() : arc;
                canvas.drawRoundRect(inset, inset, getWidth() - 2 * inset - 1, getHeight() - 2 * inset - 1, curve, curve);
            }
            GraphicsUtil.srcOver(canvas, extendedOpacity * (isEnabled() ? 1f : .7f));
            super.paintComponent(canvas);
        } finally {
            canvas.dispose();
        }
    }
}
