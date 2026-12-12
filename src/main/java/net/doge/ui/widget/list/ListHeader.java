package net.doge.ui.widget.list;

import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.download.DownloadColumnLayout;
import net.doge.i18n.I18n;
import net.doge.ui.typography.Fonts;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import static net.doge.infra.image.ScaleUtil.scale;

// 表头和多选工具栏共用同一高度，切换选择时不改变滚动位置
public final class ListHeader extends CustomPanel {
    private final CustomList<?> list;
    private final boolean download;
    private final CustomLabel count = new CustomLabel();
    private final List<CustomButton> buttons = new ArrayList<>();
    private final List<String> icons = new ArrayList<>();
    private final CustomLabel[] labels;
    private final CustomButton compact;

    public ListHeader(CustomList<?> list, Runnable density, CustomLabel... labels) {
        this.list = list;
        this.labels = labels;
        download = density == null;
        setLayout(null);
        setPreferredSize(new Dimension(1, scale(36)));
        for (CustomLabel label : labels) {
            label.setHorizontalAlignment(SwingConstants.LEFT);
            label.setFont(Fonts.NORMAL_TINY);
            label.setOpacity(.66f);
            add(label);
        }
        count.setHorizontalAlignment(SwingConstants.LEFT);
        count.setFont(Fonts.NORMAL_TINY);
        add(count);
        if (!download) {
            labels[0].setText("#");
            labels[0].setHorizontalAlignment(SwingConstants.CENTER);
            labels[4].setHorizontalAlignment(SwingConstants.RIGHT);
        }
        compact = download ? null : button("player.queue", "listDensity", density);
        option(ListAction.NEXT, "player.playNext", "nextPlayMenuItem");
        option(ListAction.FAVORITE, "action.favorite", "collectMenuItem");
        option(ListAction.DOWNLOAD, "action.download", "downloadMenuItem");
        option(ListAction.CANCEL, "action.cancelTask", "cancelTaskMenuItem");
        option(ListAction.RETRY, "action.refresh", "restartTaskMenuItem");
        option(ListAction.REMOVE, "action.remove", "removeMenuItem");
        button("action.clear", "listClearSelection", list::clearSelection);
        list.addPropertyChangeListener("fixedCellHeight", e -> {
            revalidate();
            repaint();
        });
        if (download) list.addPropertyChangeListener("taskStatus", e -> updateSelection());
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateSelection();
        });
        updateSelection();
    }

    private void option(ListAction action, String icon, String tip) {
        if (list.supports(action))
            button(icon, tip, () -> list.runAction(action)).putClientProperty("listAction", action);
    }

    private CustomButton button(String icon, String tip, Runnable callback) {
        CustomButton button = new CustomButton();
        button.setToolTipText(I18n.getText(tip));
        button.setFocusable(true);
        button.addActionListener(e -> callback.run());
        buttons.add(button);
        icons.add(icon);
        add(button);
        return button;
    }

    public void updateTheme() {
        Color color = ThemeManager.target().icon;
        count.setForeground(ThemeManager.target().text);
        for (CustomLabel label : labels) label.setForeground(count.getForeground());
        for (int i = 0; i < buttons.size(); i++) {
            CustomButton button = buttons.get(i);
            button.setForeground(color);
            button.setIcon(ThemeIcon.dye(ThemeIcon.load(icons.get(i), 17), color));
        }
    }

    private void updateSelection() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::updateSelection);
            return;
        }
        int n = list.getSelectedIndices().length;
        boolean multi = n > 1;
        for (CustomLabel label : labels) label.setVisible(!multi);
        count.setVisible(multi);
        count.setFormattedText("listSelected", n);
        for (CustomButton button : buttons) {
            button.setVisible(button == compact ? !multi : multi);
            ListAction action = (ListAction) button.getClientProperty("listAction");
            if (multi && action != null) button.setEnabled(list.canRun(action));
        }
        revalidate();
        repaint();
    }

    @Override
    public void doLayout() {
        int w = getWidth(), h = getHeight(), size = scale(30);
        if (count.isVisible()) {
            int x = w - scale(8);
            for (int i = buttons.size() - 1; i >= 0; i--) {
                CustomButton button = buttons.get(i);
                if (button.isVisible()) button.setBounds(x -= size, (h - size) / 2, size, size);
            }
            count.setBounds(scale(12), 0, Math.max(0, x - scale(12)), h);
            return;
        }
        Rectangle[] bounds;
        if (download) {
            DownloadColumnLayout c = new DownloadColumnLayout(w, h);
            Rectangle none = new Rectangle();
            bounds = new Rectangle[]{c.icon, c.title, c.stacked ? none : c.type, c.stacked ? none : c.size,
                    c.stacked ? none : c.progress, c.stacked ? none : c.percent, c.status};
        } else {
            MusicColumnLayout c = new MusicColumnLayout(w, list.getFixedCellHeight());
            bounds = new Rectangle[]{c.number, c.title, c.artist, c.album, c.duration};
            compact.setBounds(w - size - scale(8), (h - size) / 2, size, size);
        }
        for (int i = 0; i < labels.length; i++) labels[i].setBounds(bounds[i].x, 0, bounds[i].width, h);
    }
}
