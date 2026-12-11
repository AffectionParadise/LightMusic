package net.doge.ui.widget.base;

import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.entity.core.ui.UIStyle;

import javax.swing.text.JTextComponent;
import java.awt.*;

/**
 * 统一编辑器和文本框的选区底色与文字对比度。
 */
public final class TextSelectionStyle {
    private TextSelectionStyle() {
    }

    public static void apply(JTextComponent field) {
        UIStyle style = UIStyleStorage.currUIStyle;
        Color background = new Color(style.getSelectedColor().getRGB());
        Color text = style.getTextColor();
        double brightness = luminance(background);
        if (contrast(brightness, luminance(text)) < 4.5) {
            Color accent = style.getHighlightColor();
            text = contrast(brightness, luminance(accent)) >= 4.5 ? accent
                    : brightness > 0.179 ? Color.BLACK : Color.WHITE;
        }
        field.setSelectionColor(background);
        field.setSelectedTextColor(text);
    }

    private static double contrast(double first, double second) {
        return (Math.max(first, second) + .05) / (Math.min(first, second) + .05);
    }

    private static double luminance(Color color) {
        return .2126 * linear(color.getRed()) + .7152 * linear(color.getGreen()) + .0722 * linear(color.getBlue());
    }

    private static double linear(int channel) {
        double value = channel / 255.0;
        return value <= .04045 ? value / 12.92 : Math.pow((value + .055) / 1.055, 2.4);
    }
}
