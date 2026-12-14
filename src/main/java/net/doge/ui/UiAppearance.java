package net.doge.ui;

import net.doge.ui.typography.SwingText;
import net.doge.ui.theme.*;
import net.doge.ui.widget.base.TextSelectionTheme;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.button.NavigationButton;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.list.renderer.base.ListCellView;
import net.doge.ui.widget.menu.*;
import net.doge.ui.widget.menu.ui.CustomMenuItemUI;
import net.doge.i18n.I18n;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.lyrics.folia.FoliaLyricPanel;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.settings.SettingHeading;
import net.doge.ui.settings.SettingExplanation;
import net.doge.ui.widget.textfield.CustomTextField;

import javax.swing.*;
import java.awt.*;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.WeakHashMap;

// 原地更新 Swing 控件，保留播放实例、选区、滚动位置和对话框输入
public final class UiAppearance {
    private static final Set<JComponent> ROOTS = Collections.newSetFromMap(new WeakHashMap<>());
    private final Set<Component> visited = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Font previous;
    private ThemeColors colors;
    private ThemeColors previousPalette;

    // 未展示的页面、弹出菜单可能暂时不在窗口树上，弱引用不延长其生命周期
    public static synchronized void track(JComponent component) {
        ROOTS.add(component);
    }

    private UiAppearance(Font previous) {
        this.previous = previous;
    }

    public static void refresh(Font previous, Component... roots) {
        UiAppearance change = new UiAppearance(previous);
        change.walk(roots);
    }

    public static void applyTheme(ThemeColors colors, Component... roots) {
        changeTheme(ThemeManager.target(), colors, roots);
    }

    // 仅对上一次调色板中的颜色实例保留其角色，相同 RGB 的独立颜色仍按正文处理。
    public static void changeTheme(ThemeColors before, ThemeColors colors, Component... roots) {
        UiAppearance change = new UiAppearance(null);
        change.previousPalette = before;
        change.colors = colors;
        change.walk(roots);
    }

    private void walk(Component... roots) {
        for (Component root : roots) visit(root);
        for (Window window : Window.getWindows())
            if (window.isDisplayable()) visit(window);
        JComponent[] detached;
        synchronized (UiAppearance.class) {
            detached = ROOTS.toArray(new JComponent[0]);
        }
        for (JComponent root : detached) visit(root);
        for (Component root : roots) {
            if (!(root instanceof Window)) continue;
            root.validate();
            root.repaint();
        }
    }

    // 区分正文、说明、强调和错误提示，避免一次通用刷新抹掉文字层级。
    private Color foreground(Component c) {
        Color previous = c.getForeground();
        if (previous == previousPalette.secondary) return colors.secondary;
        if (previous == previousPalette.tertiary) return colors.tertiary;
        if (previous == previousPalette.accent) return colors.accent;
        if (previous == previousPalette.error) return colors.error;
        if (previous == previousPalette.disabled) return colors.disabled;
        if (previous == previousPalette.icon) return colors.icon;
        return colors.text;
    }

    private void recolor(Component c) {
        if (c instanceof JLabel || c instanceof AbstractButton || c instanceof JComboBox || c instanceof JToolTip || c instanceof JSlider)
            c.setForeground(foreground(c));
        if (c instanceof JLabel) {
            JLabel label = (JLabel) c;
            if (label.getIcon() instanceof ThemeIcon) label.setIcon(((ThemeIcon) label.getIcon()).tint(colors.icon));
        } else if (c instanceof AbstractButton) {
            AbstractButton button = (AbstractButton) c;
            if (button instanceof JMenu) visit(((JMenu) button).getPopupMenu());
            if (button.getRolloverIcon() instanceof ThemeIcon)
                button.setRolloverIcon(((ThemeIcon) button.getRolloverIcon()).tint(colors.hoverAccent));
            if (button.getPressedIcon() instanceof ThemeIcon)
                button.setPressedIcon(((ThemeIcon) button.getPressedIcon()).tint(colors.pressedAccent));
            if (button.getSelectedIcon() instanceof ThemeIcon)
                button.setSelectedIcon(((ThemeIcon) button.getSelectedIcon()).tint(colors.accent));
            if (button instanceof CustomCheckBox) ((CustomCheckBox) button).updateIconTheme();
            if (button instanceof CustomMenuItem && button.getUI() instanceof CustomMenuItemUI)
                ((CustomMenuItemUI) button.getUI()).refreshColors(colors);
            if (button instanceof CustomRadioButtonMenuItem) ((CustomRadioButtonMenuItem) button).updateIconTheme();
            else if (button instanceof CustomCheckBoxMenuItem) ((CustomCheckBoxMenuItem) button).updateIconTheme();
            else if (button instanceof NavigationButton)
                ((NavigationButton) button).updateTheme(ThemeManager.displayed());
            else if (button.getIcon() instanceof ThemeIcon) {
                ThemeIcon source = (ThemeIcon) button.getIcon();
                button.setIcon(source.tint(button instanceof DialogButton ? ((DialogButton) button).iconColor(colors) : colors.icon));
                button.setDisabledIcon(source.tint(colors.disabled));
            }
        } else if (c instanceof javax.swing.text.JTextComponent) {
            javax.swing.text.JTextComponent field = (javax.swing.text.JTextComponent) c;
            if (field instanceof CustomTextField) ((CustomTextField) field).updateTheme(colors);
            else field.setForeground(colors.text);
            field.setCaretColor(colors.text);
            field.setDisabledTextColor(colors.disabled);
            TextSelectionTheme.apply(field, colors);
        } else if (c instanceof JList) {
            JList<?> list = (JList<?>) c;
            applyListTheme(list, colors);
        } else if (c instanceof JTabbedPane) {
            JTabbedPane tabs = (JTabbedPane) c;
            for (int i = 0; i < tabs.getTabCount(); i++) visit(tabs.getTabComponentAt(i));
        }
    }

    // 新建、替换渲染器和切换主题时使用同一套列表色与图标缓存刷新逻辑。
    public static void applyListTheme(JList<?> list, ThemeColors colors) {
        list.setForeground(colors.text);
        list.setSelectionForeground(colors.selectionText);
        list.setSelectionBackground(colors.selection);
        if (list.getCellRenderer() instanceof ListCellView) {
            ListCellView view = (ListCellView) list.getCellRenderer();
            view.setForeColor(colors.text);
            view.setSelectedColor(colors.accent);
            view.setIconColor(colors.icon);
            view.setTextColor(colors.text);
        }
    }

    private String text(String value) {
        String localized = I18n.localize(value);
        return previous == null ? localized : SwingText.refreshFontFallback(localized);
    }

    private void visit(Component c) {
        if (c == null || !visited.add(c)) return;
        if (c instanceof FoliaLyricPanel) {
            ((FoliaLyricPanel) c).refreshStatus();
            return;
        }
        if (c instanceof JComponent) visit(((JComponent) c).getComponentPopupMenu());
        if (colors != null) {
            recolor(c);
            if (c instanceof Container)
                for (Component child : ((Container) c).getComponents()) visit(child);
            if (c instanceof ThemeAware) ((ThemeAware) c).applyTheme(colors);
            return;
        }
        if (previous != null && c.isFontSet()) {
            Font font = c.getFont();
            if (font != null && previous.getFamily().equals(font.getFamily()))
                c.setFont(Fonts.NORMAL.deriveFont(font.getStyle(), font.getSize2D()));
        }
        if (c instanceof Dialog) {
            Dialog dialog = (Dialog) c;
            dialog.setTitle(I18n.localize(dialog.getTitle()));
        }
        if (c instanceof JComponent) {
            JComponent component = (JComponent) c;
            String tip = component.getToolTipText();
            String updated = text(tip);
            if (tip != updated) component.setToolTipText(updated);
        }
        if (c instanceof JLabel) {
            JLabel label = (JLabel) c;
            if (!(label instanceof CustomLabel && ((CustomLabel) label).refreshLocalizedText())) {
                String value = text(label.getText());
                if (value != label.getText()) label.setText(value);
            }
        } else if (c instanceof AbstractButton) {
            AbstractButton button = (AbstractButton) c;
            String value = text(button.getText());
            if (value != button.getText()) button.setText(value);
            if (button instanceof JMenu) visit(((JMenu) button).getPopupMenu());
        } else if (c instanceof JTabbedPane) {
            JTabbedPane tabs = (JTabbedPane) c;
            for (int i = 0; i < tabs.getTabCount(); i++) {
                String title = tabs.getTitleAt(i);
                String updated = I18n.localize(title);
                if (title != updated) tabs.setTitleAt(i, updated);
                visit(tabs.getTabComponentAt(i));
            }
        } else if (c instanceof CustomTextField) ((CustomTextField) c).refreshHint();
        else if (c instanceof CustomComboBox) ((CustomComboBox<?>) c).refreshAppearance();

        if (c instanceof Container)
            for (Component child : ((Container) c).getComponents()) visit(child);
        if (c instanceof SegmentedControl) ((SegmentedControl) c).refreshOptions();
        if (c instanceof SettingHeading) ((SettingHeading) c).refreshTitleWidth();
        if (c instanceof SettingExplanation) ((SettingExplanation) c).refreshAccessibility();
        c.invalidate();
    }
}
