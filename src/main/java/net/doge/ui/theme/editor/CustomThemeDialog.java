package net.doge.ui.theme.editor;

import net.doge.infra.image.ImageUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.infra.log.LogUtil;
import net.doge.platform.Format;
import net.doge.platform.chooser.PathChooser;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.*;
import net.doge.ui.theme.color.AlbumColorExtractor;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.ui.theme.resource.ThemeRepository;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.combobox.ComboPopupTrigger;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.ui.StringComboBoxUI;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.ui.widget.slider.ui.TrackSliderUI;
import net.doge.ui.widget.textfield.CustomTextField;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.function.Consumer;

import static net.doge.i18n.I18n.getText;

// 在草稿中修改主题，保存成功前不会覆盖当前主题或修改原图
public class CustomThemeDialog extends AbstractTitledDialog<MainFrame> implements ThemeAware {
    private static final Deque<Color> recent = new ArrayDeque<>();
    private final String id;
    private final Consumer<Theme> onSave;
    private final Map<String, Color> overrides = new LinkedHashMap<>();
    private final CustomTextField name = new CustomTextField(16);
    private final SegmentedControl mode = new SegmentedControl(getText("theme.auto"), getText("theme.light"),
            getText("theme.dark"), getText("theme.system"));
    private final CustomComboBox<String> role = new CustomComboBox<>();
    private final CustomSlider opacity = slider(10, 90);
    private final CustomSlider alpha = slider(0, 100);
    private final CustomLabel opacityValue = new CustomLabel();
    private final CustomLabel alphaValue = new CustomLabel();
    private final CustomLabel message = new CustomLabel();
    private final DialogButton pick = button("theme.color", this::pick);
    private final DialogButton save = button("action.save", this::save).role(DialogButton.Role.PRIMARY);
    private final DialogButton extract = button("theme.extract", this::extract);
    private final CustomPanel swatches = new CustomPanel(new HDFlowLayout(FlowLayout.RIGHT, 4, 0));
    private final ThemePreviewPanel preview = new ThemePreviewPanel();
    private Color background;
    private BufferedImage image;
    private int generation;
    private boolean adjusting, saving, loading, missingImage;

    public CustomThemeDialog(MainFrame owner, Theme source, boolean editing, Consumer<Theme> onSave) {
        super(owner, getText("theme.editorTitle"));
        this.onSave = onSave;
        id = editing && source.isCustom() ? source.id : ThemeRepository.newId();
        name.updateTheme();
        name.setCaretColor(ThemeManager.target().text);
        name.setText(editing ? source.getName() : source.getName() + " " + getText("theme.copyName"));
        background = source.background;
        overrides.putAll(source.colors);
        mode.setSelectedIndex(Math.max(0, source.mode.ordinal() - 1));
        opacity.setValue((int) Math.round(source.opacity * 100));
        if (!source.image.isEmpty()) loadImage(source);
    }

    private CustomSlider slider(int min, int max) {
        CustomSlider slider = new CustomSlider();
        slider.setMinimum(min);
        slider.setMaximum(max);
        slider.setUI(new TrackSliderUI(slider));
        slider.setPreferredSize(new HDDimension(152, 32));
        return slider;
    }

    private DialogButton button(String key, Runnable action) {
        DialogButton result = new DialogButton(getText(key), ThemeManager.target().text);
        result.addActionListener(e -> action.run());
        return result;
    }

    // 卡片内部使用统一的行高和右侧对齐线，较矮的屏幕仅滚动设置区。
    private CustomPanel row(String key, JComponent... controls) {
        CustomPanel row = new CustomPanel(new BorderLayout(ScaleUtil.scale(8), 0));
        CustomLabel label = new CustomLabel(getText(key));
        label.setForeground(ThemeManager.target().text);
        row.add(label, BorderLayout.WEST);
        CustomPanel right = new CustomPanel(new HDFlowLayout(FlowLayout.RIGHT, 4, 2));
        for (JComponent control : controls) right.add(control);
        row.add(right, BorderLayout.EAST);
        return row;
    }

    private void group(CustomBox column, String key, CustomPanel... rows) {
        RoundedCard card = new RoundedCard(.075f, true, new BorderLayout(0, ScaleUtil.scale(6)), 22);
        card.setBorder(new HDEmptyBorder(12, 16, 12, 12));
        CustomLabel heading = new CustomLabel(getText(key));
        heading.setFont(Fonts.NORMAL_MEDIUM.deriveFont(Font.BOLD));
        heading.setHorizontalAlignment(SwingConstants.LEADING);
        heading.setForeground(ThemeManager.target().text);
        card.add(heading, BorderLayout.NORTH);
        CustomPanel group = new CustomPanel(new GridLayout(0, 1, 0, ScaleUtil.scale(4)));
        for (CustomPanel row : rows) group.add(row);
        card.add(group, BorderLayout.CENTER);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
        if (column.getComponentCount() > 0) column.add(Box.createVerticalStrut(ScaleUtil.scale(12)));
        column.add(card);
    }

    public void showDialog() {
        initTitleBar();
        role.setPopupTrigger(ComboPopupTrigger.CLICK_ONLY);
        role.setUI(new StringComboBoxUI(role, f));
        for (String key : ThemeColors.ROLES) role.addItem(getText("theme.role." + key));
        CustomBox rows = CustomBox.createVerticalBox();
        rows.setBorder(new HDEmptyBorder(0, 0, 0, 8));
        opacityValue.setPreferredSize(new HDDimension(51, 32));
        alphaValue.setPreferredSize(new HDDimension(51, 32));
        swatches.setPreferredSize(new HDDimension(312, 34));
        group(rows, "theme.identity", row("theme.name", name), row("theme.mode", mode));
        group(rows, "theme.editorSurface", row("theme.background", button("theme.solid", this::solid),
                button("theme.browseImage", this::browse), extract), row("theme.opacity", opacity, opacityValue));
        group(rows, "theme.palette", row("theme.role", role, pick),
                row("theme.alpha", alpha, alphaValue, button("action.reset", () -> {
                    overrides.remove(key());
                    refresh();
                })), row("theme.recentColors", swatches));
        CustomScrollPane scroll = new CustomScrollPane(rows);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        CustomPanel body = new CustomPanel(new BorderLayout(ScaleUtil.scale(10), ScaleUtil.scale(14)));
        body.setBorder(new HDEmptyBorder(8, 18, 16, 18));
        body.add(scroll, BorderLayout.CENTER);
        preview.setPreferredSize(new HDDimension(296, 340));
        body.add(preview, BorderLayout.EAST);
        CustomPanel footer = new CustomPanel(new BorderLayout());
        message.setHorizontalAlignment(SwingConstants.LEADING);
        footer.add(message, BorderLayout.CENTER);
        footer.add(save, BorderLayout.EAST);
        body.add(footer, BorderLayout.SOUTH);
        globalPanel.add(body, BorderLayout.CENTER);
        applyTheme(ThemeManager.target());
        refreshSwatches();
        role.addActionListener(e -> refresh());
        mode.addChangeListener(e -> refresh());
        opacity.addChangeListener(e -> refresh());
        alpha.addChangeListener(e -> {
            if (adjusting || !alpha.isEnabled()) return;
            overrides.put(key(), ColorContrast.alpha(color(), alpha.getValue() / 100d));
            refresh();
        });
        getRootPane().registerKeyboardAction(e -> close(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        refresh();
        Rectangle work = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int width = Math.max(ScaleUtil.scale(914), rows.getPreferredSize().width + ScaleUtil.scale(396));
        setSize(Math.min(work.width, width), Math.min(work.height, rows.getPreferredSize().height + ScaleUtil.scale(154)));
        setLocationRelativeTo(f);
        updateBgImg();
        trackVisibility(true);
        setVisible(true);
    }

    private String key() {
        return ThemeColors.ROLES[Math.max(0, role.getSelectedIndex())];
    }

    private Theme draft() {
        return new Theme(id, name.getText().trim(), "", ThemeMode.values()[mode.getSelectedIndex() + 1],
                background, overrides, opacity.getValue() / 100d);
    }

    private Color color() {
        return overrides.getOrDefault(key(), preview.colors.get(key()));
    }

    // 使用本地预览，播放中的动态取色不会被写入草稿
    private void refresh() {
        Theme draft = draft();
        boolean light = draft.mode == ThemeMode.LIGHT || draft.mode == ThemeMode.SYSTEM && ThemeManager.systemIsLight()
                || draft.mode == ThemeMode.AUTO && (image == null ? ColorContrast.luminance(background) : AlbumColorExtractor.brightness(image)) > .35;
        ThemeColors colors = draft.resolve(light, null, 0);
        preview.update(colors, draft.opacity);
        Color selected = color();
        pick.setText(ColorContrast.hex(selected));
        pick.setForeground(ColorContrast.ensure(selected, ThemeManager.colors().background, 4.5));
        adjusting = true;
        alpha.setEnabled(Arrays.asList("hover", "pressed", "selection", "track", "buffered", "glow", "overlay", "border", "divider").contains(key()));
        alpha.setValue((int) Math.round(selected.getAlpha() * 100 / 255d));
        adjusting = false;
        extract.setEnabled(!loading && image != null);
        save.setEnabled(!loading && !saving && !missingImage);
        opacityValue.setText(opacity.getValue() + "%");
        alphaValue.setText(alpha.getValue() + "%");
        message.setText(missingImage && !loading ? getText("theme.fileError") : loading ? getText("theme.loading") : getText("theme.contrast") + " " +
                String.format(Locale.ROOT, "%.2f : 1", ColorContrast.ratio(colors.text, colors.background)));
    }

    @Override
    public void applyTheme(ThemeColors colors) {
        message.setForeground(colors.secondary);
        opacityValue.setForeground(colors.secondary);
        alphaValue.setForeground(colors.secondary);
        if (preview.colors != null) pick.setForeground(ColorContrast.ensure(color(), colors.background, 4.5));
    }

    // 仅在最近颜色变化时重建，拖动透明度滑块无需反复创建按钮。
    private void refreshSwatches() {
        swatches.removeAll();
        for (Color value : recent) {
            DialogButton chip = new DialogButton(ColorContrast.hex(value), ColorContrast.ensure(value, ThemeManager.target().background, 4.5));
            chip.setFont(Fonts.NORMAL_TINY);
            chip.setBorder(new HDEmptyBorder(5, 8, 5, 8));
            chip.addActionListener(e -> {
                overrides.put(key(), ColorContrast.alpha(value, color().getAlpha() / 255d));
                refresh();
            });
            swatches.add(chip);
        }
        if (recent.isEmpty()) {
            CustomLabel hint = new CustomLabel(getText("theme.noColors"));
            hint.setForeground(ThemeManager.target().tertiary);
            swatches.add(hint);
        }
        swatches.revalidate();
        swatches.repaint();
    }

    private void pick() {
        ColorChooserDialog dialog = new ColorChooserDialog(f, color());
        dialog.showDialog();
        if (!dialog.isConfirmed()) return;
        Color chosen = dialog.getResult();
        overrides.put(key(), ColorContrast.alpha(chosen, color().getAlpha() / 255d));
        recent.remove(chosen);
        recent.addFirst(chosen);
        while (recent.size() > 3) recent.removeLast();
        refreshSwatches();
        refresh();
    }

    private void solid() {
        ColorChooserDialog dialog = new ColorChooserDialog(f, background);
        dialog.showDialog();
        if (!dialog.isConfirmed()) return;
        generation++;
        background = dialog.getResult();
        missingImage = false;
        image = null;
        preview.cover = null;
        loading = false;
        refresh();
    }

    private void browse() {
        File file = PathChooser.openFile(this, getText("theme.chooseImage"), getText("theme.imageFiles"), Format.READ_IMAGE_TYPE_SUPPORTED);
        if (file == null) return;
        loadImage(new Theme(id, "", file.getAbsolutePath(), ThemeMode.AUTO, background, overrides, .42));
        refresh();
    }

    private void loadImage(Theme source) {
        loading = true;
        int ticket = ++generation;
        ThemeRepository.loadImage(source, false).thenAcceptAsync(result -> {
            BufferedImage thumb = ImageUtil.coverCenter(result, 440, 580);
            SwingUtilities.invokeLater(() -> {
                if (generation != ticket) return;
                missingImage = false;
                image = result;
                preview.cover = thumb;
                loading = false;
                refresh();
            });
        }, ThemeRepository.WORKER).exceptionally(error -> {
            SwingUtilities.invokeLater(() -> {
                if (generation != ticket) return;
                loading = false;
                refresh();
                missingImage = image == null;
                if (missingImage) save.setEnabled(false);
                message.setText(getText("theme.fileError"));
            });
            return null;
        });
    }

    private void extract() {
        Color color = AlbumColorExtractor.extract(image);
        if (color == null) color = ImageUtil.getDominantColor(image);
        overrides.put("accent", color);
        for (String key : Arrays.asList("lyricHighlight", "played", "spectrum")) overrides.remove(key);
        role.setSelectedIndex(0);
        refresh();
    }

    private void save() {
        if (saving || loading || missingImage) return;
        Theme draft = draft();
        if (draft.nameKey.isEmpty() || draft.nameKey.length() > 100) {
            message.setText(getText("theme.nameError"));
            return;
        }
        for (Theme existing : ThemeManager.themes())
            if (!existing.id.equals(id) && existing.getName().equalsIgnoreCase(draft.nameKey)) {
                message.setText(getText("theme.duplicateName"));
                return;
            }
        saving = true;
        save.setEnabled(false);
        closeButton.setEnabled(false);
        BufferedImage source = image;
        ThemeRepository.WORKER.execute(() -> {
            try {
                Theme saved = ThemeRepository.save(draft, source);
                SwingUtilities.invokeLater(() -> {
                    saving = false;
                    close();
                    onSave.accept(saved);
                });
            } catch (Exception error) {
                LogUtil.error("主题保存失败", error);
                SwingUtilities.invokeLater(() -> {
                    saving = false;
                    closeButton.setEnabled(true);
                    save.setEnabled(true);
                    message.setText(getText("theme.fileError"));
                });
            }
        });
    }

    @Override
    protected void close() {
        if (saving) return;
        generation++;
        super.close();
    }
}
