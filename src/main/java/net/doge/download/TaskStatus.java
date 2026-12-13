package net.doge.download;

import net.doge.i18n.I18n;

/**
 * @author Doge
 * @description 任务状态
 * @date 2020/12/7
 */
public class TaskStatus {
    public static final String[] NAMES = I18n.options(() -> new String[]{
            I18n.getText("download.state.downloading"),
            I18n.getText("download.state.completed"),
            I18n.getText("download.state.interrupted"),
            I18n.getText("download.state.failed"),
            I18n.getText("download.state.waiting"),
            I18n.getText("download.state.skipped")
    });

    public static final int RUNNING = 0;
    public static final int FINISHED = 1;
    public static final int INTERRUPTED = 2;
    public static final int FAILED = 3;
    public static final int WAITING = 4;
    public static final int SKIPPED = 5;
}
