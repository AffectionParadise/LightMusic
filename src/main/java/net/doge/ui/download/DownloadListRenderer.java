package net.doge.ui.download;

import net.doge.catalog.model.base.NetResource;
import net.doge.download.Task;
import net.doge.download.TaskStatus;
import net.doge.infra.io.FileUtil;
import net.doge.ui.catalog.renderer.TrackBadges;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.widget.list.ListLayoutMetrics;
import net.doge.ui.widget.list.renderer.base.ListCellView;
import net.doge.util.core.math.MathUtil;

import java.awt.*;
import java.io.File;
import javax.accessibility.AccessibleContext;

import static net.doge.infra.image.ScaleUtil.scale;

// 下载状态决定可执行的主操作，不为不支持断点续传的任务显示暂停
public class DownloadListRenderer extends ListCellView {
    // 旧下载记录缺少格式时，从已完成的目标文件名读取扩展名。
    private static String format(Task task) {
        String value = task.getFormat();
        if ((value == null || value.isEmpty()) && task.isFinished() && task.getDest() != null)
            return FileUtil.getSuffix(new File(task.getDest()));
        return value;
    }

    // 将图标含义保留给读屏工具，随列表单元格复用更新。
    @Override
    public AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) accessibleContext = new AccessibleJLabel() {
            @Override
            public String getAccessibleName() {
                if (!(item instanceof Task)) return super.getAccessibleName();
                Task task = (Task) item;
                return details(task.toString(), format(task));
            }
        };
        return accessibleContext;
    }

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
        NetResource source = task.getResource() instanceof NetResource ? (NetResource) task.getResource() : null;
        String state = TaskStatus.NAMES[task.getStatus()];
        double value = task.isFinished() ? 100 : MathUtil.clamp(task.getPercent(), 0, 100);
        button(g, c.icon, task.isFinished() && hover > .1f ? "player.play" : task.isMv() ? "media.video" : "media.track", 1);
        text(g, task.getName(), c.title.x, top, c.title.width, Fonts.NORMAL, 1);
        ThemeColors colors = ThemeManager.colors();
        Color status = task.isFinished() ? colors.success : task.getStatus() == TaskStatus.FAILED ? colors.error
                : task.getStatus() == TaskStatus.INTERRUPTED ? colors.warning : task.isProcessing() ? colors.info : colors.secondary;
        line(g, state, c.status.x, top, c.status.width, Fonts.NORMAL_TINY, status, 1, LEFT);
        ink(g, textColor, 1);
        int start = c.stacked ? c.title.x : c.type.x;
        int space = c.stacked ? c.progress.x - start - scale(8) : c.type.width;
        int after = TrackBadges.paintDownload(g, source, format(task), start, bottom, space);
        int sizeX = c.stacked ? after : c.size.x;
        int sizeWidth = c.progress.x - sizeX - scale(8);
        if (sizeWidth > 0) {
            String size = FileUtil.getUnitString(task.getFinished());
            FontMetrics metrics = g.getFontMetrics(Fonts.NORMAL_TINY);
            if (task.getTotal() > 0) {
                String total = FileUtil.getUnitString(task.getTotal());
                String progress = size + " / " + total;
                size = metrics.stringWidth(progress) <= sizeWidth ? progress : total;
            }
            if (metrics.stringWidth(size) <= sizeWidth)
                text(g, size, sizeX, bottom, sizeWidth, Fonts.NORMAL_TINY, .76f);
        }
        int h = scale(5);
        ink(g, textColor, .18f);
        g.fillRoundRect(c.progress.x, bottom - h / 2, c.progress.width, h, h, h);
        ink(g, status, .92f);
        g.fillRoundRect(c.progress.x, bottom - h / 2, (int) (c.progress.width * value / 100), h, h, h);
        text(g, task.getTotal() > 0 || task.isFinished() ? Math.round(value) + "%" : "—", c.percent.x, bottom, c.percent.width, Fonts.NORMAL_TINY, .8f);
        button(g, c.primary, task.isProcessing() ? "action.cancelTask" : task.isFinished() ? "action.locateFile" : "action.retryDownload", .75f + .25f * hover);
        button(g, c.more, "player.more", .64f + .36f * hover);
    }
}
