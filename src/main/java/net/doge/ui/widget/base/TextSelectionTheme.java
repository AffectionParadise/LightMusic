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
        ThemeColors colors = ThemeManager.target();
        field.setSelectionColor(colors.textSelection);
        field.setSelectedTextColor(colors.selectedText);
    }
}
