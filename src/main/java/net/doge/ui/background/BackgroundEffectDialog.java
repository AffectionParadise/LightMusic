package net.doge.ui.background;

import net.doge.infra.image.GraphicsUtil;
import net.doge.platform.Format;
import net.doge.platform.chooser.PathChooser;
import net.doge.ui.background.BackgroundSettings.Motion;
import net.doge.ui.background.BackgroundSettings.Param;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.settings.SettingExplanation;
import net.doge.ui.settings.SettingHeading;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.ui.theme.editor.ColorChooserDialog;
import net.doge.ui.theme.resource.ThemeRepository;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.CustomToggleButton;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.combobox.ComboPopupTrigger;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.ui.StringComboBoxUI;
import net.doge.ui.widget.dialog.PresetDialog;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.ui.widget.slider.ui.TrackSliderUI;
import net.doge.ui.widget.toolbar.WrappingToolBar;
import net.doge.util.core.text.StringUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.EnumMap;

import static net.doge.i18n.I18n.getText;
import static net.doge.infra.image.ScaleUtil.scale;
import static net.doge.ui.background.BackgroundSettings.Param.*;

// 场景与预设共用一个编辑草稿，关闭或取消时恢复进入前的背景。
public class BackgroundEffectDialog extends AbstractTitledDialog<MainFrame> {
    private final BackgroundManager manager;
    private final BackgroundProfiles draft;
    private final Color text = ThemeManager.target().text;
    private final CustomComboBox<String> scenes = combo(), presets = combo(), motion = combo();
    private final CustomCheckBox inherit = toggle(), adaptive = toggle();
    private final SegmentedControl source = new SegmentedControl(options("background.source", BackgroundSource.values()));
    private final EnumMap<Param, CustomSlider> sliders = new EnumMap<>(Param.class);
    private final EnumMap<Param, CustomPanel> sliderRows = new EnumMap<>(Param.class);
    private final EnumMap<BackgroundStyle, StyleTile> tiles = new EnumMap<>(BackgroundStyle.class);
    private final DialogButton browse = button("theme.chooseImage", this::browse);
    private final DialogButton color = button("background.pick", this::pickColor);
    private final DialogButton update = button("background.update", this::updatePreset);
    private final DialogButton delete = button("background.delete", this::deletePreset);
    private final CustomPanel pages = new CustomPanel(new CardLayout());
    private final CustomPanel preview = new CustomPanel() {
        @Override
        public void paintComponent(Graphics g) {
            Graphics2D canvas = (Graphics2D) g.create();
            canvas.clip(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), scale(16), scale(16)));
            manager.paintPreview(canvas, getWidth(), getHeight());
            canvas.dispose();
        }
    };
    private final Timer drag = new Timer(55, e -> render(true));
    private final CustomLabel imageStatus = new CustomLabel();
    private final SourceOption imageOption = new SourceOption(imageStatus, browse);
    private final SourceOption colorOption = new SourceOption(color, null);
    private final CustomLabel motionStatus = new CustomLabel();
    private CustomPanel inheritRow, transitionCard;
    private BackgroundScene scene = BackgroundScene.GLOBAL;
    private boolean refreshing, finished;
    private volatile int generation;

    public BackgroundEffectDialog(MainFrame frame) {
        super(frame, getText("settings.background"));
        manager = frame.backgrounds;
        draft = manager.edit();
        if (!draft.inherits(manager.scene())) scene = manager.scene();
        drag.setRepeats(false);
    }

    public void showDialog() {
        refreshing = true;
        initTitleBar();
        Container closeSlot = closeButton.getParent();
        topPanel.removeAll();
        topPanel.setLayout(new BorderLayout());
        topPanel.setBorder(new HDEmptyBorder(12, 20, 6, 18));
        titleLabel.setFont(Fonts.NORMAL_TITLE);
        titleLabel.setPreferredSize(null);
        topPanel.add(titleLabel, BorderLayout.CENTER);
        topPanel.add(closeSlot, BorderLayout.LINE_END);
        CustomPanel body = new CustomPanel(new BorderLayout(scale(14), 0));
        body.setBorder(new HDEmptyBorder(6, 18, 0, 10));
        Rectangle screen = f.getGraphicsConfiguration().getBounds();
        body.setPreferredSize(new Dimension(Math.min(scale(890), screen.width - scale(54)),
                Math.min(scale(514), screen.height - scale(186))));
        body.add(sidebar(), BorderLayout.LINE_START);
        body.add(editor(), BorderLayout.CENTER);
        globalPanel.add(body, BorderLayout.CENTER);
        CustomPanel footer = new CustomPanel(new FlowLayout(FlowLayout.TRAILING, scale(8), scale(8)));
        footer.setBorder(new HDEmptyBorder(0, 0, 4, 12));
        footer.add(button("background.reset", () -> {
            presets.setSelectedIndex(0);
            replace(new BackgroundSettings());
        }));
        footer.add(button("action.cancel", this::close));
        footer.add(button("action.save", () -> {
            finished = true;
            manager.finish(draft);
            close();
        }));
        globalPanel.add(footer, BorderLayout.SOUTH);
        getRootPane().registerKeyboardAction(e -> close(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setLocationRelativeTo(f);
        updateBgImg();
        trackVisibility(true);
        reloadPresets(null);
        refresh();
        setVisible(true);
    }

    @Override
    public void dispose() {
        generation++;
        drag.stop();
        trackVisibility(false);
        if (!finished) manager.finish(null);
        finished = true;
        super.dispose();
    }

    private CustomPanel sidebar() {
        CustomBox left = CustomBox.createVerticalBox();
        preview.setPreferredSize(new HDDimension(210, 130));
        left.add(card("background.preview", preview));
        for (String name : options("background.scene", BackgroundScene.values())) scenes.addItem(name);
        scenes.setSelectedIndex(scene.ordinal());
        scenes.addActionListener(e -> {
            if (refreshing || scenes.getSelectedIndex() < 0) return;
            scene = BackgroundScene.values()[scenes.getSelectedIndex()];
            presets.setSelectedIndex(0);
            refresh();
        });
        inheritRow = row("background.inherit", inherit, false);
        inherit.addActionListener(e -> {
            draft.set(scene, inherit.isSelected() ? null : settings().copy());
            presets.setSelectedIndex(0);
            refresh();
        });
        left.add(card("background.scene", scenes, inheritRow));
        presets.addActionListener(e -> {
            if (refreshing) return;
            int i = presets.getSelectedIndex();
            if (i > 0 && i <= BackgroundPreset.values().length)
                replace(BackgroundPreset.values()[i - 1].apply(settings()));
            else if (customName() != null) replace(draft.presets.get(customName()).copy());
            updateActions();
        });
        CustomPanel actions = new CustomPanel(new GridLayout(1, 3, scale(4), 0));
        actions.add(button("background.new", this::savePreset));
        actions.add(update);
        actions.add(delete);
        for (Component action : actions.getComponents())
            ((JComponent) action).setBorder(new HDEmptyBorder(5, 3, 5, 3));
        left.add(card("background.preset", presets, actions));
        CustomPanel side = new CustomPanel(new BorderLayout());
        side.setPreferredSize(new HDDimension(244, 460));
        side.add(scroll(left), BorderLayout.CENTER);
        return side;
    }

    private CustomPanel editor() {
        WrappingToolBar tabs = new WrappingToolBar();
        for (String name : options("background.motion", Motion.values())) motion.addItem(name);
        motion.addActionListener(e -> {
            if (refreshing || motion.getSelectedIndex() < 0) return;
            writable().motion = Motion.values()[motion.getSelectedIndex()];
            render(false);
        });
        source.addChangeListener(e -> {
            if (refreshing) return;
            writable().source = BackgroundSource.values()[source.getSelectedIndex()];
            refresh();
        });
        adaptive.addActionListener(e -> {
            writable().adaptive = adaptive.isSelected();
            render(false);
        });
        CustomPanel grid = new CustomPanel(new GridLayout(0, 4, scale(8), scale(8)));
        ButtonGroup styles = new ButtonGroup();
        for (BackgroundStyle style : BackgroundStyle.values()) {
            StyleTile tile = new StyleTile(style);
            grid.add(tile);
            styles.add(tile);
            tiles.put(style, tile);
        }
        CustomBox choices = CustomBox.createVerticalBox();
        imageStatus.setForeground(ThemeManager.target().secondary);
        imageStatus.setHorizontalAlignment(SwingConstants.LEADING);
        preview.addPropertyChangeListener("backgroundFallback", e -> imageStatus());
        preview.addPropertyChangeListener("backgroundArtwork", e -> thumbnails());
        choices.add(source);
        choices.add(imageOption);
        choices.add(colorOption);
        tab(tabs, "background.styles", card("background.source", choices), card("background.texture", grid));
        tab(tabs, "background.picture", card("background.composition", slider(ZOOM), slider(BLUR), slider(VIGNETTE), slider(GRAIN)),
                card("background.tone", slider(BRIGHTNESS), slider(CONTRAST), slider(SATURATION), slider(TEMPERATURE)));
        motionStatus.setForeground(ThemeManager.target().secondary);
        motionStatus.setHorizontalAlignment(SwingConstants.LEADING);
        transitionCard = card("background.switch", slider(FADE));
        tab(tabs, "background.movement", card("background.movement", row("background.motion", motion, true), slider(SPEED), slider(STRENGTH), motionStatus),
                transitionCard);
        tab(tabs, "background.advanced", card("background.legibility", row("background.adaptive", adaptive, true), slider(OVERLAY)),
                card("background.performance", slider(FPS), explanation("background.resources", pages)));
        CustomPanel editor = new CustomPanel(new BorderLayout());
        editor.add(tabs, BorderLayout.NORTH);
        editor.add(pages, BorderLayout.CENTER);
        return editor;
    }

    private void tab(WrappingToolBar tabs, String key, JComponent... content) {
        CustomBox body = CustomBox.createVerticalBox();
        for (JComponent card : content) body.add(card);
        tabs.addPage(pages, key, getText(key), scroll(body));
    }

    private CustomScrollPane scroll(CustomBox body) {
        CustomPanel content = new CustomPanel(new BorderLayout()) {
            @Override
            public Dimension getPreferredSize() {
                Dimension size = super.getPreferredSize();
                if (getParent() instanceof JViewport && getParent().getWidth() > 0) size.width = getParent().getWidth();
                return size;
            }
        };
        content.add(body, BorderLayout.NORTH);
        CustomScrollPane scroll = new CustomScrollPane(content);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    private CustomPanel card(String key, JComponent... items) {
        RoundedCard card = new RoundedCard(.08f, true, new BorderLayout());
        card.setBorder(new HDEmptyBorder(10, 14, 12, 14));
        CustomLabel title = new CustomLabel(getText(key));
        title.setForeground(text);
        title.setHorizontalAlignment(SwingConstants.LEADING);
        title.setFont(Fonts.NORMAL_TITLE2);
        title.setBorder(new HDEmptyBorder(0, 0, 6, 0));
        card.add(title, BorderLayout.NORTH);
        CustomBox rows = CustomBox.createVerticalBox();
        for (JComponent item : items) {
            CustomPanel line = new CustomPanel(new BorderLayout());
            if (rows.getComponentCount() > 0) line.setBorder(new HDEmptyBorder(5, 0, 0, 0));
            line.add(item, BorderLayout.CENTER);
            rows.add(line);
        }
        card.add(rows, BorderLayout.CENTER);
        CustomPanel slot = new CustomPanel(new BorderLayout());
        slot.setBorder(new HDEmptyBorder(4, 0, 6, 6));
        slot.add(card, BorderLayout.CENTER);
        return slot;
    }

    private CustomPanel row(String key, JComponent control, boolean help) {
        CustomPanel line = new CustomPanel(new BorderLayout(scale(6), 0));
        SettingHeading heading = new SettingHeading(getText(key), control, text);
        line.add(heading, BorderLayout.LINE_START);
        line.add(control, BorderLayout.LINE_END);
        if (help) {
            SettingExplanation info = new SettingExplanation(getText(key), getText(key + ".help"), text, line::getWidth);
            heading.add(info.getButton(), BorderLayout.LINE_END);
            line.add(info, BorderLayout.SOUTH);
        }
        return line;
    }

    private CustomPanel explanation(String key, JComponent control) {
        CustomPanel row = new CustomPanel(new BorderLayout());
        SettingHeading heading = new SettingHeading(getText(key), control, text);
        SettingExplanation info = new SettingExplanation(getText(key), getText(key + ".help"), text, row::getWidth);
        heading.add(info.getButton(), BorderLayout.LINE_END);
        row.add(heading, BorderLayout.LINE_START);
        row.add(info, BorderLayout.SOUTH);
        return row;
    }

    // 统一滑块列宽，每项可独立复位，连续拖动只提交最近的预览。
    private CustomPanel slider(Param key) {
        CustomSlider slider = new CustomSlider();
        slider.setMinimum(key.min);
        slider.setMaximum(key.max);
        slider.setForeground(text);
        slider.setUI(new TrackSliderUI(slider));
        slider.setFocusable(true);
        sliders.put(key, slider);
        CustomLabel title = new CustomLabel(getText("background.param." + key.name()));
        title.setForeground(text);
        title.setLabelFor(slider);
        title.setHorizontalAlignment(SwingConstants.LEADING);
        title.setPreferredSize(new HDDimension(114, 32));
        CustomLabel value = new CustomLabel();
        value.setForeground(ThemeManager.target().secondary);
        value.setHorizontalAlignment(SwingConstants.RIGHT);
        value.setPreferredSize(new HDDimension(76, 32));
        DialogButton reset = button("action.reset", () -> slider.setValue(key.initial));
        CustomPanel right = new CustomPanel(new BorderLayout(scale(8), 0));
        right.add(value, BorderLayout.CENTER);
        right.add(reset, BorderLayout.LINE_END);
        CustomPanel row = new CustomPanel(new BorderLayout(scale(10), 0));
        sliderRows.put(key, row);
        row.add(title, BorderLayout.LINE_START);
        row.add(slider, BorderLayout.CENTER);
        row.add(right, BorderLayout.LINE_END);
        Runnable display = () -> {
            int v = slider.getValue();
            value.setText(v + (key == FADE ? " ms" : key == FPS ? " fps" : key == GRAIN ? "" : "%"));
            reset.setEnabled(v != key.initial);
        };
        display.run();
        slider.addChangeListener(e -> {
            display.run();
            if (refreshing) return;
            writable().set(key, slider.getValue());
            if (!slider.getValueIsAdjusting()) render(false);
            else if (!drag.isRunning()) drag.start();
        });
        return row;
    }

    private BackgroundSettings settings() {
        return draft.get(scene);
    }

    // 第一次修改继承项时建立场景副本，避免意外改动全局配置。
    private BackgroundSettings writable() {
        if (draft.inherits(scene)) {
            draft.set(scene, settings().copy());
            inherit.setSelected(false);
        }
        return settings();
    }

    private void replace(BackgroundSettings settings) {
        draft.set(scene, settings);
        refresh();
    }

    private void refresh() {
        refreshing = true;
        BackgroundSettings s = settings();
        inheritRow.setVisible(scene != BackgroundScene.GLOBAL);
        inherit.setSelected(draft.inherits(scene));
        source.setSelectedIndex(s.source.ordinal());
        imageOption.reveal(s.source == BackgroundSource.IMAGE);
        imageStatus();
        motionStatus.setVisible(ThemeManager.reduceMotion || scene.motion == 0);
        motionStatus.setText(getText(ThemeManager.reduceMotion ? "background.reduced" : "background.staticScene"));
        motion.setEnabled(scene.motion > 0);
        for (Param param : new Param[]{SPEED, STRENGTH, FPS})
            sliderRows.get(param).setVisible(scene.motion > 0);
        transitionCard.setVisible(scene != BackgroundScene.DIALOG);
        colorOption.reveal(s.source == BackgroundSource.COLOR);
        color.setText(getText("background.pick") + "   " + ColorContrast.hex(new Color(s.color)));
        tiles.get(s.style).setSelected(true);
        motion.setSelectedIndex(s.motion.ordinal());
        adaptive.setSelected(s.adaptive);
        sliders.forEach((key, slider) -> slider.setValue(s.get(key)));
        refreshing = false;
        updateActions();
        render(false);
        thumbnails();
        revalidate();
        repaint();
    }

    private void render(boolean adjusting) {
        if (!adjusting) drag.stop();
        manager.preview(scene, settings(), preview, adjusting);
    }

    private void thumbnails() {
        int ticket = ++generation;
        BackgroundSettings s = settings().copy();
        ThemeRepository.WORKER.execute(() -> {
            for (BackgroundStyle style : BackgroundStyle.values()) {
                if (generation != ticket) return;
                s.style = style;
                s.set(BLUR, style == BackgroundStyle.SOFT_LIGHT ? 50 : 0);
                BufferedImage image = manager.thumbnail(s, 176, 94);
                SwingUtilities.invokeLater(() -> {
                    if (ticket != generation) return;
                    StyleTile tile = tiles.get(style);
                    tile.image = image;
                    tile.repaint();
                });
            }
        });
    }

    // 文件读取失败时说明回退原因，保留原路径供恢复。
    private void imageStatus() {
        BackgroundSettings s = settings();
        if (s.source != BackgroundSource.IMAGE) return;
        boolean missing = s.image.isEmpty() || Boolean.TRUE.equals(preview.getClientProperty("backgroundFallback"));
        imageStatus.setText(missing ? getText("background.fallback") : StringUtil.shorten(new File(s.image).getName(), 34));
    }

    // 来源选项保持自然行高，外层裁切高度与文字、按钮透明度同步过渡。
    private static final class SourceOption extends CustomPanel {
        private final CustomPanel row = new CustomPanel(new BorderLayout(scale(8), 0));
        private final OpacityTransition transition = new OpacityTransition(this, this::updateRow);

        SourceOption(JComponent content, DialogButton action) {
            super(null);
            row.setBorder(new HDEmptyBorder(6, 0, 0, 0));
            row.add(content, BorderLayout.CENTER);
            if (action != null) row.add(action, BorderLayout.LINE_END);
            row.setVisible(false);
            add(row);
        }

        // 快速切换时从当前展开程度反向播放。
        void reveal(boolean visible) {
            if (ThemeManager.reduceMotion) transition.jumpTo(visible);
            else transition.transitionTo(visible);
        }

        // 完全收起后让子控件退出焦点遍历。
        private void updateRow() {
            float progress = transition.getProgress();
            row.setVisible(progress > 0);
            row.setTreeExtendedOpacity(progress);
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension size = row.getPreferredSize();
            return new Dimension(size.width, Math.round(size.height * transition.getProgress()));
        }

        @Override
        public Dimension getMinimumSize() {
            return new Dimension(0, getPreferredSize().height);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        public void doLayout() {
            int height = row.getPreferredSize().height;
            row.setBounds(0, getHeight() - height, getWidth(), height);
        }
    }

    private void browse() {
        File file = PathChooser.openFile(this, getText("theme.chooseImage"), getText("theme.imageFiles"), Format.READ_IMAGE_TYPE_SUPPORTED);
        if (file == null) return;
        writable().image = file.getAbsolutePath();
        refresh();
    }

    private void pickColor() {
        ColorChooserDialog dialog = new ColorChooserDialog(f, new Color(settings().color));
        dialog.showDialog();
        if (!dialog.isConfirmed()) return;
        writable().color = dialog.getResult().getRGB() & 0xFFFFFF;
        refresh();
    }

    private void reloadPresets(String name) {
        refreshing = true;
        presets.removeAllItems();
        presets.addItem(getText("background.current"));
        for (String item : options("background.preset", BackgroundPreset.values())) presets.addItem(item);
        draft.presets.keySet().forEach(presets::addItem);
        if (name != null) presets.setSelectedItem(name);
        else presets.setSelectedIndex(0);
        refreshing = false;
        updateActions();
    }

    private String customName() {
        return presets.getSelectedIndex() > BackgroundPreset.values().length ? (String) presets.getSelectedItem() : null;
    }

    private void updateActions() {
        update.setEnabled(customName() != null);
        delete.setEnabled(customName() != null);
    }

    private void savePreset() {
        String name = PresetDialog.create(this, f, getText("background.preset.create"), candidate -> {
            for (int i = 0; i < presets.getItemCount(); i++)
                if (candidate.equalsIgnoreCase(presets.getItemAt(i))) return true;
            return false;
        });
        if (name == null) return;
        draft.presets.put(name, settings().copy());
        reloadPresets(name);
    }

    private void updatePreset() {
        if (customName() != null) draft.presets.put(customName(), settings().copy());
    }

    private void deletePreset() {
        String name = customName();
        if (!PresetDialog.confirmDelete(this, f, getText("background.preset.delete"), name)) return;
        draft.presets.remove(name);
        reloadPresets(null);
    }

    private String[] options(String key, Enum<?>[] values) {
        String[] names = new String[values.length];
        for (int i = 0; i < names.length; i++) names[i] = getText(key + "." + values[i].name());
        return names;
    }

    private CustomComboBox<String> combo() {
        CustomComboBox<String> combo = new CustomComboBox<>();
        combo.setPopupTrigger(ComboPopupTrigger.CLICK_ONLY);
        combo.setUI(new StringComboBoxUI(combo, f, 164));
        combo.setForeground(ThemeManager.target().text);
        return combo;
    }

    private CustomCheckBox toggle() {
        CustomCheckBox box = new CustomCheckBox("");
        box.setForeground(text);
        box.updateIconTheme();
        return box;
    }

    private DialogButton button(String key, Runnable action) {
        DialogButton button = new DialogButton(getText(key), text);
        if ("action.save".equals(key)) button.role(DialogButton.Role.PRIMARY);
        if ("action.reset".equals(key) || "background.reset".equals(key)) button.role(DialogButton.Role.LIGHT);
        button.addActionListener(e -> action.run());
        return button;
    }

    // 样式卡片共享主题强调色，保留键盘焦点及悬停过渡。
    private final class StyleTile extends CustomToggleButton {
        private BufferedImage image;
        private final OpacityTransition selected = new OpacityTransition(this);
        private final OpacityTransition hover = new OpacityTransition(this);

        StyleTile(BackgroundStyle style) {
            super(net.doge.i18n.I18n.getText("background.style." + style.name()));
            setPreferredSize(new HDDimension(112, 87));
            getModel().addChangeListener(e -> animate());
            addActionListener(e -> {
                writable().style = style;
                render(false);
            });
        }

        private void animate() {
            if (ThemeManager.reduceMotion) {
                selected.jumpTo(isSelected());
                hover.jumpTo(getModel().isRollover());
            } else {
                selected.transitionTo(isSelected());
                hover.transitionTo(getModel().isRollover());
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D canvas = GraphicsUtil.text(g.create());
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int w = getWidth(), h = getHeight(), arc = scale(13), pad = scale(4);
            int top = h - scale(27);
            float emphasis = Math.max(selected.getProgress(), hover.getProgress() * .55f);
            canvas.setColor(ColorContrast.alpha(ThemeManager.target().accent, .06 + .17 * emphasis));
            canvas.fillRoundRect(0, 0, w, h, arc, arc);
            if (image != null) {
                Shape clip = canvas.getClip();
                canvas.clip(new RoundRectangle2D.Double(pad, pad, w - 2 * pad, top - pad, arc, arc));
                canvas.drawImage(image, pad, pad, w - 2 * pad, top - pad, null);
                canvas.setClip(clip);
            }
            if (emphasis > 0 || hasFocus()) {
                canvas.setColor(ColorContrast.alpha(ThemeManager.target().accent, hasFocus() ? 1 : emphasis));
                canvas.setStroke(new BasicStroke(scale(2)));
                canvas.drawRoundRect(scale(1), scale(1), w - scale(2), h - scale(2), arc, arc);
            }
            canvas.setColor(isSelected() ? ThemeManager.target().active : text);
            FontMetrics fm = canvas.getFontMetrics();
            canvas.drawString(getText(), (w - fm.stringWidth(getText())) / 2, top + (h - top - fm.getHeight()) / 2 + fm.getAscent());
            canvas.dispose();
        }
    }
}
