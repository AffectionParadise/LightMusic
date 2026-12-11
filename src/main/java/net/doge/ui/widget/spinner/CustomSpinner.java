package net.doge.ui.widget.spinner;

import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.widget.base.TextSelectionStyle;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.border.InputFocusOutline;
import net.doge.ui.widget.button.CustomButton;
import net.doge.util.ui.ColorUtil;
import net.doge.util.ui.GraphicsUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import javax.swing.plaf.basic.BasicSpinnerUI;
import java.awt.*;
import java.awt.geom.Path2D;

/**
 * 与主界面输入框配色一致的整数微调器。
 */
public final class CustomSpinner extends JSpinner {
    private static final int ARROW_WIDTH = ScaleUtil.scale(24);
    private static final Stroke ARROW_STROKE = new BasicStroke(1.45f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Shape CHEVRON = createChevron();
    private final InputFocusOutline focusOutline;

    public CustomSpinner(int value, int min, int max, int step) {
        super(new SpinnerNumberModel(value, min, max, step));
        setOpaque(false);
        setBorder(new HDEmptyBorder(2, 4, 2, 2));
        NumberEditor editor = new NumberEditor(this, "0");
        editor.setOpaque(false);
        setEditor(editor);
        JFormattedTextField field = editor.getTextField();
        Color textColor = UIStyleStorage.currUIStyle.getTextColor();
        field.setFont(Fonts.NORMAL);
        field.setForeground(textColor);
        field.setCaretColor(textColor);
        TextSelectionStyle.apply(field);
        field.setOpaque(false);
        field.setBorder(new HDEmptyBorder(3, 7, 3, 7));
        focusOutline = new InputFocusOutline(field, this::repaint);

        // 预留整个允许范围的数值宽度，避免高位数字被步进按钮遮挡
        FontMetrics metrics = field.getFontMetrics(field.getFont());
        int digits = Math.max(Integer.toString(min).length(), Integer.toString(max).length());
        int digitWidth = metrics.charWidth('-');
        for (char digit = '0'; digit <= '9'; digit++) digitWidth = Math.max(digitWidth, metrics.charWidth(digit));
        Insets textInsets = field.getInsets(), spinnerInsets = getInsets();
        int width = digitWidth * digits + textInsets.left + textInsets.right + spinnerInsets.left + spinnerInsets.right
                + ARROW_WIDTH;
        setPreferredSize(new Dimension(width, HDDimension.inputHeight(metrics)));
    }

    @Override
    public void updateUI() {
        setUI(new BasicSpinnerUI() {
            @Override
            protected Component createNextButton() {
                CustomButton button = createArrow(true, "Spinner.nextButton");
                installNextButtonListeners(button);
                return button;
            }

            @Override
            protected Component createPreviousButton() {
                CustomButton button = createArrow(false, "Spinner.previousButton");
                installPreviousButtonListeners(button);
                return button;
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        canvas.setColor(ColorUtil.deriveAlpha(UIStyleStorage.currUIStyle.getTextColor(), isEnabled() ? .18f : .08f));
        int arc = ScaleUtil.scale(10);
        canvas.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
        canvas.dispose();
        if (focusOutline != null) focusOutline.paint(g, getWidth(), getHeight(), 1f);
    }

    public int intValue() {
        return ((Number) getValue()).intValue();
    }

    // 保留原生步进、长按与键盘绑定，箭头使用主题色绘制
    private CustomButton createArrow(boolean increase, String name) {
        CustomButton button = new CustomButton() {
            @Override
            public void paintComponent(Graphics g) {
                Graphics2D canvas = GraphicsUtil.setup(g.create());
                Color text = UIStyleStorage.currUIStyle.getTextColor();
                if (getModel().isRollover() && isEnabled()) {
                    canvas.setColor(ColorUtil.deriveAlpha(text, getModel().isPressed() ? .22f : .12f));
                    int gap = ScaleUtil.scale(2), arc = ScaleUtil.scale(6);
                    canvas.fillRoundRect(gap, 0, getWidth() - 2 * gap, getHeight(), arc, arc);
                }
                canvas.setColor(ColorUtil.deriveAlpha(UIStyleStorage.currUIStyle.getIconColor(), isEnabled() ? .95f : .36f));
                double scale = ScaleUtil.scale(10) / 10.0;
                canvas.translate(getWidth() / 2.0, getHeight() / 2.0);
                canvas.scale(scale, increase ? scale : -scale);
                canvas.setStroke(ARROW_STROKE);
                canvas.draw(CHEVRON);
                canvas.dispose();
            }
        };
        button.setName(name);
        button.setRolloverEnabled(true);
        button.setBorder(null);
        button.setPreferredSize(new Dimension(ARROW_WIDTH, ScaleUtil.scale(14)));
        return button;
    }

    // 上下箭头共用一条圆角折线，通过画布翻转切换方向
    private static Shape createChevron() {
        Path2D path = new Path2D.Float();
        path.moveTo(-4f, 1.75f);
        path.lineTo(0f, -2.25f);
        path.lineTo(4f, 1.75f);
        return path;
    }
}
