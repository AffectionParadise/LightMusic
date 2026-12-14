package net.doge.ui.catalog;

import com.alibaba.fastjson2.JSONObject;
import net.doge.config.SearchHistoryConfig;
import net.doge.i18n.I18n;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.KeywordsPanel;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ContainerAdapter;
import java.awt.event.ContainerEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.function.Consumer;

// 七类历史共用交互和容量规则，直接使用持久化栏目作为索引。
public final class SearchHistories {
    private final EnumMap<SearchHistoryConfig, CustomPanel> sections = new EnumMap<>(SearchHistoryConfig.class);
    private final Consumer<String> search;

    public SearchHistories(Consumer<String> search) {
        this.search = search;
        for (var key : SearchHistoryConfig.values()) sections.put(key, new CustomPanel());
    }

    // 清空只作用于当前分类，最后一个关键词移除后标题与操作同时收起。
    public void install(SearchHistoryConfig key, KeywordsPanel panel) {
        var entries = sections.get(key);
        var heading = new CustomPanel();
        var label = new CustomLabel(I18n.getText("search.history"));
        label.setFont(Fonts.NORMAL_TITLE2);
        var clear = CustomButton.icon("action.clearHistory", "toolbar.clearHistorySearch", 30);
        clear.addActionListener(e -> entries.removeAll());
        heading.add(label);
        heading.add(clear);
        heading.setVisible(entries.getComponentCount() > 0);
        heading.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        entries.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        entries.addContainerListener(new ContainerAdapter() {
            @Override public void componentAdded(ContainerEvent e) { heading.setVisible(true); }
            @Override public void componentRemoved(ContainerEvent e) { heading.setVisible(entries.getComponentCount() > 0); }
        });
        panel.addSection(new CustomPanel(), heading, entries);
    }

    private DialogButton button(String keyword, CustomPanel entries) {
        var item = new DialogButton(keyword, ThemeManager.target().text, true);
        item.addActionListener(e -> search.accept(keyword));
        item.addMouseListener(new MouseAdapter() {
            @Override public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) entries.remove(item);
            }
        });
        item.setToolTipText(I18n.getText("toolbar.removeHistoryKeyword"));
        return item;
    }

    // 同一关键词再次搜索时置顶，保留其他词条的相对顺序。
    public void record(SearchHistoryConfig key, String keyword, int limit) {
        if (limit <= 0 || keyword.isBlank()) return;
        var entries = sections.get(key);
        for (Component c : entries.getComponents()) {
            if (c instanceof DialogButton item && keyword.equals(item.getPlainText())) {
                entries.remove(c);
                break;
            }
        }
        entries.add(button(keyword, entries), 0);
        if (entries.getComponentCount() > limit) entries.remove(entries.getComponentCount() - 1);
    }

    public void trim(int limit) {
        for (var entries : sections.values())
            while (entries.getComponentCount() > Math.max(0, limit)) entries.remove(entries.getComponentCount() - 1);
    }

    public void restore(JSONObject config, int limit) {
        sections.forEach((key, entries) -> {
            entries.removeAll();
            for (String keyword : key.read(config, limit)) entries.add(button(keyword, entries));
        });
    }

    public void save(JSONObject config, int limit) {
        sections.forEach((key, entries) -> {
            var keywords = new ArrayList<String>();
            for (Component c : entries.getComponents())
                if (c instanceof DialogButton item) keywords.add(item.getPlainText());
            key.write(config, keywords, limit);
        });
    }
}
