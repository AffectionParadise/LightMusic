package net.doge.ui.lyrics;

import net.doge.i18n.I18n;

import javax.swing.*;

/**
 * @author Doge
 * @description 歌词对齐方式
 * @date 2020/12/7
 */
public class LyricAlignment {
    public static int lyricAlignmentIndex = 0;
    public static final int[] VALUES = {
            SwingConstants.LEFT,
            SwingConstants.CENTER,
            SwingConstants.RIGHT
    };
    public static final String[] NAMES = I18n.options(() -> new String[]{
            I18n.getText("settings.left"),
            I18n.getText("settings.center"),
            I18n.getText("settings.right")
    });
}
