package net.doge.ui.widget.base;

import net.doge.ui.theme.*;

import javax.swing.text.JTextComponent;

/**
 * 统一编辑器和文本框的选区底色与文字对比度。
 */
public final class TextSelectionTheme {
    private TextSelectionTheme() {
    }

    public static void apply(JTextComponent field) {
        apply(field, ThemeManager.target());
    }

    // 使用本次刷新传入的目标色，避免取到过渡中的旧选区色。
    public static void apply(JTextComponent field, ThemeColors colors) {
        field.setSelectionColor(colors.textSelection);
        field.setSelectedTextColor(colors.selectedText);
    }
}
