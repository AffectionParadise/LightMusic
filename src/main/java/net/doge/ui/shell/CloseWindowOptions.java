package net.doge.ui.shell;

import net.doge.i18n.I18n;

/**
 * @author Doge
 * @description 关闭窗口操作
 * @date 2020/12/7
 */
public class CloseWindowOptions {
    public static final int ASK = 0;
    public static final int DISPOSE = 1;
    public static final int EXIT = 2;

    public static final String[] NAMES = I18n.options(() -> new String[]{
            I18n.getText("window.close.ask"),
            I18n.getText("window.close.hide"),
            I18n.getText("window.close.exit")
    });
}
