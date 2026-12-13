package net.doge.ui.catalog.detail;

import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.scrollpane.CustomScrollPane;

import javax.swing.*;
import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 资料、操作栏、列头和原生列表处于同一视口，列表仍只绘制可见的单元格。
final class DetailContent extends CustomPanel implements Scrollable {
    private final ResourcePage page;
    private final CustomScrollPane owner;
    private final JComponent actions, message;
    private boolean borrowed;
    private Component columns;
    private CustomList<?> rows;
    private int clearance;

    DetailContent(ResourcePage page, CustomScrollPane owner, JComponent actions, JComponent message) {
        super(null);
        this.page = page;
        this.owner = owner;
        this.actions = actions;
        this.message = message;
        add(page.summary());
        add(actions);
        add(message);
    }

    // 只有曲目分类借用搜索页的列表和列头，离开时完整归还。
    void showRows(CustomList<?> list, boolean music) {
        if (rows == list) return;
        if (rows != null) {
            remove(rows);
            if (columns != null) {
                remove(columns);
                owner.setColumnHeaderView(columns);
                columns = null;
            }
            rows.setVisible(true);
            if (borrowed && owner.getViewportView() == null) owner.setViewportView(rows);
        }
        borrowed = music;
        rows = list;
        if (rows != null) {
            if (music && owner.getColumnHeader() != null) {
                columns = owner.getColumnHeader().getView();
                if (columns != null) add(columns);
            }
            add(rows);
        }
        revalidate();
        repaint();
    }

    void setClearance(int pixels) {
        clearance = pixels;
        revalidate();
    }

    @Override
    public Dimension getPreferredSize() {
        int height = page.summary().getPreferredSize().height + scale(6) + actions.getPreferredSize().height;
        if (message.isVisible()) height += message.getPreferredSize().height + scale(6);
        if (columns != null) height += columns.getPreferredSize().height;
        height += rows == null || rows.getModel().getSize() == 0 ? clearance : rows.getPreferredSize().height;
        return new Dimension(1, height);
    }

    @Override
    public void doLayout() {
        int width = getWidth();
        page.prepareSummary(width);
        int y = place(page.summary(), 0) + scale(6);
        y = place(actions, y);
        if (message.isVisible()) y = place(message, y + scale(6));
        if (columns != null) y = place(columns, y);
        if (rows != null) {
            rows.setVisible(rows.getModel().getSize() > 0);
            rows.setBounds(0, y, width, Math.max(0, getHeight() - y));
        }
    }

    private int place(Component component, int y) {
        int height = component.getPreferredSize().height;
        component.setBounds(0, y, getWidth(), height);
        return y + height;
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        return scale(24);
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        return Math.max(scale(24), visible.height - scale(36));
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
