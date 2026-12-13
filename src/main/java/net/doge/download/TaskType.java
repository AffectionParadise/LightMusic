package net.doge.download;

import net.doge.i18n.I18n;

/**
 * @author Doge
 * @description 任务类型
 * @date 2020/12/7
 */
public class TaskType {
    public static final String[] NAMES = I18n.options(() -> new String[]{
            I18n.getText("media.track"),
            I18n.getText("media.mv")
    });

    public static final int MUSIC = 0;
    public static final int MV = 1;
}
