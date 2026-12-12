package net.doge.ui.settings;

import net.doge.i18n.I18n;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.NavigationButton;
import net.doge.util.core.text.HtmlUtil;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Locale;

// 就地过滤导航、卡片与设置行，保留表单中尚未应用的输入值。
final class SettingsSearch {
    // 返回首个有结果的页面，具体显示哪一页由对话框决定。
    static SettingsPage filter(String input, List<SettingsPage> pages, List<CustomBox> navigationGroups) {
        String query = input.trim().toLowerCase(Locale.ROOT);
        SettingsPage firstMatch = null;
        for (SettingsPage page : pages) {
            boolean pageMatches = false;
            boolean wholePage = containsSettingText(page.button.getText(), query);
            for (SettingsCard card : page.cards) {
                boolean wholeCard = wholePage || containsSettingText(I18n.localize(card.title), query);
                boolean hasRows = false;
                for (Component row : card.rows.getComponents()) {
                    boolean visible = wholeCard || matchesSettingRow(row, query);
                    row.setVisible(visible);
                    hasRows |= visible;
                }
                card.setVisible(hasRows);
                pageMatches |= hasRows;
            }
            page.button.setVisible(pageMatches);
            if (pageMatches && firstMatch == null) firstMatch = page;
        }
        for (CustomBox group : navigationGroups) {
            boolean hasPage = false;
            for (Component component : group.getComponents()) {
                if (component instanceof NavigationButton && component.isVisible()) hasPage = true;
            }
            group.setVisible(hasPage);
        }
        return firstMatch;
    }

    // 匹配设置项的标签和开关名称
    private static boolean matchesSettingRow(Component component, String query) {
        if (component instanceof SettingHeading)
            return containsSettingText(((SettingHeading) component).getTitle(), query);
        if (component instanceof JLabel) return containsSettingText(((JLabel) component).getText(), query);
        if (component instanceof AbstractButton)
            return containsSettingText(((AbstractButton) component).getText(), query);
        if (component instanceof Container) {
            for (Component child : ((Container) component).getComponents()) {
                if (matchesSettingRow(child, query)) return true;
            }
        }
        return false;
    }

    // 设置标签可能使用 Swing HTML 做字体回退
    private static boolean containsSettingText(String value, String query) {
        if (value == null) return false;
        if (value.startsWith("<html>")) value = HtmlUtil.strip(value);
        return value.toLowerCase(Locale.ROOT).contains(query);
    }
}
