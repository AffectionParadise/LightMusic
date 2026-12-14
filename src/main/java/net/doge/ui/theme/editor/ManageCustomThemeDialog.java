package net.doge.ui.theme.editor;

import net.doge.infra.image.ScaleUtil;
import net.doge.infra.log.LogUtil;
import net.doge.platform.chooser.PathChooser;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.*;
import net.doge.ui.theme.resource.ThemeRepository;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.dialog.ConfirmDialog;
import net.doge.ui.widget.dialog.ConfirmDialogOptions;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.menu.CustomMenuItem;
import net.doge.ui.widget.menu.CustomPopupMenu;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.scrollpane.CustomScrollPane;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

import static net.doge.i18n.I18n.getText;

// 主题库使用独立的选中项，预览和提交分开处理
public class ManageCustomThemeDialog extends AbstractTitledDialog<MainFrame> implements ThemeAware {
    private final CustomList<Theme> list = new CustomList<>();
    private final DefaultListModel<Theme> model = new DefaultListModel<>();
    private final SegmentedControl filter = new SegmentedControl(getText("source.all"), getText("theme.preset"),
            getText("theme.custom"), getText("theme.favorites"), getText("theme.recent"));
    private final CustomLabel note = new CustomLabel(getText("theme.preview.help"));
    private final DialogButton edit = button("theme.edit", "action.edit", () -> edit(true));
    private final DialogButton duplicate = button("theme.copy", "action.copy", () -> edit(false));
    private final DialogButton archive = button("theme.archive", "action.archive", this::archive);
    private final DialogButton favorite = button("theme.star", "action.favorite", this::toggleFavorite);
    private final DialogButton export = button("theme.export", "action.export", this::exportTheme);
    private final DialogButton apply = button("theme.apply", "action.apply", this::apply).role(DialogButton.Role.PRIMARY);
    private final DialogButton load = button("theme.import", "action.import", this::importTheme);
    private boolean busy;
    private boolean rebuilding;

    public ManageCustomThemeDialog(MainFrame owner) {
        super(owner, getText("theme.managerTitle"));
    }

    private DialogButton button(String key, String icon, Runnable action) {
        DialogButton result = new DialogButton(getText(key), ThemeManager.colors().text);
        result.setThemedIcon(ThemeIcon.load(icon, 16));
        result.addActionListener(e -> action.run());
        return result;
    }

    @Override
    public void applyTheme(ThemeColors colors) {
        note.setForeground(colors.secondary);
    }

    public void showDialog() {
        setSize(new HDDimension(922, 664));
        initTitleBar();
        CustomPanel body = new CustomPanel(new BorderLayout(0, ScaleUtil.scale(10)));
        body.setBorder(new HDEmptyBorder(6, 20, 14, 20));
        CustomPanel top = new CustomPanel(new BorderLayout());
        top.add(filter, BorderLayout.WEST);
        top.add(load, BorderLayout.EAST);
        body.add(top, BorderLayout.NORTH);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "applyTheme");
        list.getActionMap().put("applyTheme", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                apply();
            }
        });
        list.setModel(model);
        ThemeListRenderer renderer = new ThemeListRenderer();
        renderer.setTextColor(ThemeManager.colors().text);
        renderer.setIconColor(ThemeManager.colors().icon);
        list.setCellRenderer(renderer);
        list.setHorizontalCardLayout();
        body.add(new CustomScrollPane(list), BorderLayout.CENTER);
        CustomPanel footer = new CustomPanel(new BorderLayout());
        CustomPanel actions = new CustomPanel(new HDFlowLayout(FlowLayout.LEFT, 4, 2));
        for (DialogButton action : new DialogButton[]{favorite, duplicate, edit, archive, export}) actions.add(action);
        footer.add(actions, BorderLayout.WEST);
        footer.add(apply, BorderLayout.EAST);
        footer.add(note, BorderLayout.NORTH);
        applyTheme(ThemeManager.target());
        body.add(footer, BorderLayout.SOUTH);
        globalPanel.add(body, BorderLayout.CENTER);
        filter.addChangeListener(e -> reload(ThemeManager.current()));
        list.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || rebuilding) return;
            updateButtons();
            Theme value = list.getSelectedValue();
            if (value != null) ThemeManager.preview(value);
            else ThemeManager.cancelPreview();
        });
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int index = list.locationToIndex(e.getPoint());
                if (index < 0 || !list.getCellBounds(index, index).contains(e.getPoint())) return;
                if (SwingUtilities.isRightMouseButton(e)) {
                    list.setSelectedIndex(index);
                    CustomPopupMenu popup = new CustomPopupMenu(f);
                    for (DialogButton button : new DialogButton[]{apply, favorite, duplicate, edit, export, archive}) {
                        CustomMenuItem item = new CustomMenuItem(button.getText());
                        item.setForeground(ThemeManager.target().text);
                        item.setIcon(button.getIcon());
                        item.setEnabled(button.isEnabled());
                        item.addActionListener(event -> button.doClick(0));
                        popup.add(item);
                    }
                    popup.show(list, e.getX(), e.getY());
                } else if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2) apply();
            }
        });
        getRootPane().setDefaultButton(apply);
        getRootPane().registerKeyboardAction(e -> close(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        reload(ThemeManager.current());
        setLocationRelativeTo(f);
        updateBgImg();
        trackVisibility(true);
        setVisible(true);
    }

    private void reload(Theme target) {
        rebuilding = true;
        ThemeManager.cancelPreview();
        model.clear();
        int group = filter.getSelectedIndex();
        List<Theme> items = new ArrayList<>();
        if (group == 4) {
            for (String id : ThemeManager.recent()) {
                Theme theme = ThemeManager.byId(id);
                if (theme != null) items.add(theme);
            }
        } else for (Theme theme : ThemeManager.themes()) {
            if (group == 0 || group == 1 && theme.isPreDefined() || group == 2 && theme.isCustom()
                    || group == 3 && ThemeManager.favorites().contains(theme.id)) items.add(theme);
        }
        items.forEach(model::addElement);
        if (model.contains(target)) list.setSelectedValue(target, true);
        note.setText(getText(model.isEmpty() ? "theme.noResults" : "theme.preview.help"));
        rebuilding = false;
        updateButtons();
    }

    private void updateButtons() {
        Theme selected = list.getSelectedValue();
        boolean enabled = selected != null && !busy;
        boolean custom = enabled && selected.isCustom();
        edit.setEnabled(custom);
        archive.setEnabled(custom);
        favorite.setEnabled(enabled);
        boolean saved = enabled && ThemeManager.favorites().contains(selected.id);
        favorite.setText(getText(saved ? "theme.unstar" : "theme.star"));
        favorite.setThemedIcon(ThemeIcon.load(saved ? "action.favorited" : "action.favorite", 15));
        duplicate.setEnabled(enabled);
        export.setEnabled(enabled);
        apply.setEnabled(enabled);
        load.setEnabled(!busy);
        closeButton.setEnabled(!busy);
    }

    private void apply() {
        if (!apply.isEnabled()) return;
        ThemeManager.apply(list.getSelectedValue());
        close();
    }

    private void toggleFavorite() {
        Theme theme = list.getSelectedValue();
        ThemeManager.toggleFavorite(theme.id);
        if (filter.getSelectedIndex() == 3) reload(theme);
        updateButtons();
        list.repaint();
    }

    private void edit(boolean existing) {
        Theme theme = list.getSelectedValue();
        if (theme == null || existing && !theme.isCustom()) return;
        new CustomThemeDialog(f, theme, existing, this::saved).showDialog();
    }

    private void saved(Theme value) {
        boolean current = ThemeManager.current().id.equals(value.id);
        ThemeManager.replace(value);
        filter.setSelectedIndex(0);
        reload(value);
        if (current) ThemeManager.apply(value);
        else ThemeManager.preview(value);
    }

    private void archive() {
        Theme theme = list.getSelectedValue();
        if (theme == null || !theme.isCustom()) return;
        ConfirmDialog confirm = new ConfirmDialog(this, new ConfirmDialog.Options(getText("theme.archiveAsk"), getText("theme.archive")).preferCancel());
        confirm.showDialog();
        if (confirm.getResponse() != ConfirmDialogOptions.YES) return;
        execute(() -> {
            ThemeRepository.archive(theme);
            return () -> {
                ThemeManager.remove(theme);
                reload(ThemeManager.current());
            };
        });
    }

    private void importTheme() {
        File file = PathChooser.openFile(this, getText("theme.import"), "LightMusic", "lmt");
        if (file != null) execute(() -> {
            Theme value = ThemeRepository.importTheme(file.toPath());
            return () -> saved(value);
        });
    }

    private void exportTheme() {
        Theme value = list.getSelectedValue();
        File file = PathChooser.saveFile(this, getText("theme.export"), "LightMusic", "lmt");
        if (file != null) execute(() -> {
            ThemeRepository.exportTheme(value, file.toPath());
            return () -> note.setText(getText("theme.exported"));
        });
    }

    // 文件操作串行完成后再更新列表
    private void execute(Callable<Runnable> work) {
        busy = true;
        updateButtons();
        ThemeRepository.WORKER.execute(() -> {
            try {
                Runnable success = work.call();
                SwingUtilities.invokeLater(success);
            } catch (Exception ex) {
                LogUtil.error("主题文件操作失败", ex);
                SwingUtilities.invokeLater(() -> note.setText(getText("theme.fileError")));
            } finally {
                SwingUtilities.invokeLater(() -> {
                    busy = false;
                    updateButtons();
                });
            }
        });
    }

    @Override
    protected void close() {
        if (!busy) super.close();
    }

    @Override
    public void dispose() {
        ThemeManager.cancelPreview();
        trackVisibility(false);
        super.dispose();
    }
}
