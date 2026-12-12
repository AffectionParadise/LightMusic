package net.doge.ui.download;

import net.doge.ui.theme.*;
import net.doge.download.TaskStatus;
import net.doge.download.TaskType;
import net.doge.ui.typography.Fonts;
import net.doge.download.Task;
import net.doge.ui.widget.list.*;
import net.doge.ui.widget.list.renderer.base.ListCellView;
import net.doge.infra.io.FileUtil;

import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 下载状态决定可执行的主操作，不为不支持断点续传的任务显示暂停
public class DownloadListRenderer extends ListCellView {
    @Override
    public ListLayoutMetrics metrics(CustomList<?> list) {
        return ListLayoutMetrics.DOWNLOAD;
    }

    @Override
    public ListAction actionAt(CustomList<?> list, int index, Object value, Point point) {
        Task task = (Task) value;
        DownloadColumnLayout c = new DownloadColumnLayout(list.getFixedCellWidth(), list.getFixedCellHeight());
        if (c.more.contains(point)) return ListAction.MORE;
        if (c.primary.contains(point))
            return task.isProcessing() ? ListAction.CANCEL : task.isFinished() ? ListAction.LOCATE : ListAction.RETRY;
        if (task.isFinished() && c.icon.contains(point)) return ListAction.PLAY;
        return null;
    }

    @Override
    protected void paintContent(Graphics2D g) {
        Task task = (Task) item;
        DownloadColumnLayout c = new DownloadColumnLayout(getWidth(), getHeight());
        int y = getHeight() / 2, top = c.stacked ? y - scale(13) : y, bottom = c.stacked ? y + scale(13) : y;
        String size = FileUtil.getUnitString(task.getFinished()) + (task.getTotal() > 0 ? " / " + FileUtil.getUnitString(task.getTotal()) : "");
        String type = task.getFormat() != null && !task.getFormat().isEmpty() ? task.getFormat() : TaskType.NAMES[task.getType()];
        String state = TaskStatus.NAMES[task.getStatus()];
        double value = task.isFinished() ? 100 : Math.max(0, Math.min(100, task.getPercent()));
        button(g, c.icon, task.isFinished() && hover > .1f ? "player.play" : task.isMv() ? "media.video" : "media.track", 1);
        text(g, task.getName(), c.title.x, top, c.title.width, Fonts.NORMAL, 1);
        ThemeColors colors = ThemeManager.colors();
        Color status = task.isFinished() ? colors.success : task.getStatus() == TaskStatus.FAILED ? colors.error
                : task.getStatus() == TaskStatus.INTERRUPTED ? colors.warning : task.isProcessing() ? colors.info : colors.secondary;
        line(g, state, c.status.x, top, c.status.width, Fonts.NORMAL_TINY, status, 1, LEFT);
        if (c.stacked)
            text(g, details(type, size), c.title.x, bottom, c.progress.x - c.title.x - scale(8), Fonts.NORMAL_TINY, .7f);
        else {
            text(g, type, c.type.x, bottom, c.type.width, Fonts.NORMAL_TINY, .76f);
            text(g, size, c.size.x, bottom, c.size.width, Fonts.NORMAL_TINY, .76f);
        }
        int h = scale(5);
        ink(g, textColor, .18f);
        g.fillRoundRect(c.progress.x, bottom - h / 2, c.progress.width, h, h, h);
        ink(g, status, .92f);
        g.fillRoundRect(c.progress.x, bottom - h / 2, (int) (c.progress.width * value / 100), h, h, h);
        text(g, task.getTotal() > 0 || task.isFinished() ? Math.round(value) + "%" : "—", c.percent.x, bottom, c.percent.width, Fonts.NORMAL_TINY, .8f);
        button(g, c.primary, task.isProcessing() ? "action.cancelTask" : task.isFinished() ? "action.locateFile" : "action.refresh", .75f + .25f * hover);
        button(g, c.more, "player.more", .64f + .36f * hover);
    }
}
