package net.doge.ui.library;

import net.doge.i18n.I18n;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListLayoutMetrics;
import net.doge.ui.widget.list.renderer.base.ListCellView;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

import static net.doge.infra.image.ScaleUtil.scale;

// 目录名与完整路径分层显示，磁盘状态在后台检查
public class CatalogListRenderer extends ListCellView {
    private final Map<File, Boolean> available = new HashMap<>();

    @Override
    public ListLayoutMetrics metrics(CustomList<?> list) {
        return ListLayoutMetrics.CATALOG;
    }

    @Override
    protected void paintContent(Graphics2D g) {
        File dir = (File) item;
        if (!available.containsKey(dir)) {
            available.put(dir, true);
            CustomList<?> target = owner;
            new SwingWorker<Boolean, Void>() {
                protected Boolean doInBackground() {
                    return dir.isDirectory();
                }

                protected void done() {
                    try {
                        available.put(dir, get());
                    } catch (Exception ignored) {
                        available.put(dir, false);
                    }
                    target.repaint();
                }
            }.execute();
        }
        int x = scale(54), width = getWidth() - x - scale(12);
        boolean exists = available.get(dir);
        icon(g, exists ? "action.folder" : "action.missingFolder", 23, scale(26), getHeight() / 2, .85f);
        String name = dir.getName().isEmpty() ? dir.getAbsolutePath() : dir.getName();
        text(g, exists ? name : details(I18n.getText("list.missingFolder"), name), x, scale(20), width, Fonts.NORMAL, 1);
        String path = dir.getAbsolutePath();
        FontMetrics fm = g.getFontMetrics(Fonts.NORMAL_TINY);
        if (fm.stringWidth(path) > width && path.length() > 6) {
            int count = path.codePointCount(0, path.length());
            String prefix = path.substring(0, path.offsetByCodePoints(0, 3)) + "...";
            int lo = 3, hi = count;
            while (lo < hi) {
                int mid = (lo + hi) / 2;
                if (fm.stringWidth(prefix + path.substring(path.offsetByCodePoints(0, mid))) > width) lo = mid + 1;
                else hi = mid;
            }
            path = prefix + path.substring(path.offsetByCodePoints(0, lo));
        }
        text(g, path, x, scale(43), width, Fonts.NORMAL_TINY, .66f);
    }
}
