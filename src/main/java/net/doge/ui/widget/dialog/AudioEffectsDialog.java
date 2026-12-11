package net.doge.ui.widget.dialog;

import net.doge.constant.core.player.EqualizerData;
import net.doge.constant.core.player.PlaybackSpeed;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.entity.core.player.gstreamer.AudioEffectSettings;
import net.doge.entity.core.player.gstreamer.AudioEffectSettings.Equalizer;
import net.doge.entity.core.player.gstreamer.AudioEffectSettings.Parameter;
import net.doge.entity.core.player.gstreamer.EqualizerResponse;
import net.doge.entity.core.player.gstreamer.GstMediaSession;
import net.doge.entity.core.ui.UIStyle;
import net.doge.ui.MainFrame;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.core.layout.KeywordFlowLayout;
import net.doge.ui.core.layout.SettingControlColumn;
import net.doge.ui.core.layout.SettingRowLayout;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.button.NavigationButton;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.renderer.base.CustomComboBoxRenderer;
import net.doge.ui.widget.combobox.ui.base.CustomComboBoxUI;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.*;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.ui.widget.slider.ui.TrackSliderUI;
import net.doge.ui.widget.slider.ui.VerticalSliderUI;
import net.doge.ui.widget.spinner.CustomSpinner;
import net.doge.ui.widget.textarea.CustomTextArea;
import net.doge.ui.widget.toolbar.WrappingToolBar;
import net.doge.util.core.text.HtmlUtil;
import net.doge.util.ui.ColorUtil;
import net.doge.util.ui.GraphicsUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.Path2D;
import java.util.*;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.stream.Collectors;

import static net.doge.constant.core.lang.I18n.getText;
import static net.doge.entity.core.player.gstreamer.AudioEffectSettings.Parameter.*;
import static net.doge.entity.core.player.gstreamer.AudioEffectSettings.USER_PRESET;

/**
 * 管理播放器共享音效配置的横向标签页。
 */
public final class AudioEffectsDialog extends AbstractTitledDialog {
    private static final int CONTROL_GAP = ScaleUtil.scale(8);
    private final AudioEffectSettings settings;
    private final UIStyle style = UIStyleStorage.currUIStyle;
    private final SettingControlColumn comboColumn = new SettingControlColumn();
    private final SettingControlColumn sliderValueColumn = new SettingControlColumn(0);
    private final Map<Parameter, CustomCheckBox> toggles = new EnumMap<>(Parameter.class);
    private final Map<Parameter, CustomSlider> sliders = new EnumMap<>(Parameter.class);
    private final Map<String, List<JComponent>> optional = new LinkedHashMap<>();
    private final CustomComboBox<PresetOption> presets = new CustomComboBox<>();
    private final SegmentedControl eqMode = new SegmentedControl(getText("effectsEqGraphic"), getText("effectsEqParametric"));
    private final CustomPanel eqControls = new CustomPanel(new CardLayout()) {
        @Override
        public Dimension getPreferredSize() {
            for (Component panel : getComponents()) if (panel.isVisible()) return panel.getPreferredSize();
            return super.getPreferredSize();
        }
    };
    private final EqualizerGraph graph = new EqualizerGraph();
    private final CustomSlider[] gain = new CustomSlider[EqualizerData.BAND_NUM];
    private final CustomSpinner[][] bands = new CustomSpinner[AudioEffectSettings.PARAMETRIC_BANDS][3];
    private final CustomTextArea fir = new CustomTextArea(2, 24);
    private final CustomSpinner latency = new CustomSpinner(0, 0, AudioEffectSettings.MAX_TAPS - 1, 1);
    private final WrappedLabel firStatus = new WrappedLabel("");
    private final WrappedLabel pitchAvailability = new WrappedLabel("");
    private final DialogButton updatePreset = button("effectsEqUpdate", this::updatePreset);
    private final DialogButton deletePreset = button("effectsEqDelete", this::deletePreset);
    private CustomSlider speed;
    private boolean refreshing;
    private boolean pitchAvailable;

    public AudioEffectsDialog(MainFrame frame) {
        super(frame, getText("audioEffects"));
        settings = frame.getAudioEffects();
    }

    // 初始化面板后异步检查可选插件，避免首次打开时阻塞 Swing
    public void showDialog() {
        initTitleBar();
        build();
        pack();
        setLocationRelativeTo(f);
        updateBgImg();
        getRootPane().registerKeyboardAction(e -> close(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        f.currDialogs.add(this);
        checkPlugins();
        setVisible(true);
    }

    private void build() {
        // 沿用设置页的标题栏与下划线导航
        Container closeSlot = closeButton.getParent();
        topPanel.removeAll();
        topPanel.setLayout(new BorderLayout(ScaleUtil.scale(12), 0));
        topPanel.setBorder(new HDEmptyBorder(12, 20, 6, 18));
        titleLabel.setFont(Fonts.NORMAL_TITLE);
        titleLabel.setPreferredSize(null);
        topPanel.add(titleLabel, BorderLayout.CENTER);
        topPanel.add(closeSlot, BorderLayout.LINE_END);

        CustomPanel actions = new CustomPanel(new BorderLayout());
        actions.setBorder(new HDEmptyBorder(0, 14, 1, 14));
        CustomCheckBox enabled = toggle("effectsEnabled", ENABLED, null);
        actions.add(describedSetting("effectsEnabled", enabled, enabled, () -> {
            Insets insets = actions.getInsets();
            return actions.getWidth() > 0 ? actions.getWidth() - insets.left - insets.right : ScaleUtil.scale(650);
        }), BorderLayout.CENTER);

        WrappingToolBar tabs = new WrappingToolBar();
        tabs.setBorder(new HDEmptyBorder(0, 12, 0, 16));
        ButtonGroup group = new ButtonGroup();
        CardLayout layout = new CardLayout();
        CustomPanel pages = new CustomPanel(layout);
        addTab(tabs, group, pages, "effectsSpeedPitch", speedPage());
        addTab(tabs, group, pages, "equalizerTitle", equalizerPage());
        addTab(tabs, group, pages, "effectsSoundstage", soundstagePage());
        addTab(tabs, group, pages, "effectsSpecial", specialPage());
        addTab(tabs, group, pages, "effectsAdvanced", advancedPage());
        CustomPanel header = new CustomPanel(new BorderLayout());
        header.add(topPanel, BorderLayout.NORTH);
        header.add(actions, BorderLayout.CENTER);
        header.add(tabs, BorderLayout.SOUTH);
        Rectangle screen = f.getGraphicsConfiguration().getBounds();
        CustomPanel surface = new CustomPanel(new BorderLayout());
        surface.setPreferredSize(new Dimension(Math.min(ScaleUtil.scale(700), screen.width - ScaleUtil.scale(42)),
                Math.min(ScaleUtil.scale(590), screen.height - ScaleUtil.scale(70))));
        surface.add(header, BorderLayout.NORTH);
        surface.add(pages, BorderLayout.CENTER);
        CustomPanel footer = new CustomPanel(new BorderLayout());
        footer.setBorder(new HDEmptyBorder(8, 18, 12, 18));
        footer.add(button("effectsResetAll", () -> {
            settings.reset();
            f.resetPlaybackSpeed();
            refresh();
            f.applyAudioEffects();
        }), BorderLayout.LINE_END);
        surface.add(footer, BorderLayout.SOUTH);
        globalPanel.add(surface, BorderLayout.CENTER);
        refresh();
    }

    private void addTab(WrappingToolBar toolbar, ButtonGroup group, CustomPanel pages, String key, EffectsPage content) {
        NavigationButton tab = new NavigationButton(getText(key), null, true);
        CustomScrollPane scroll = new CustomScrollPane(content);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        // 各标签页预留相同的滚动条位置，切换时控件列不横移
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        scroll.getViewport().addChangeListener(e -> content.fitWidth(scroll.getViewport().getExtentSize().width));
        tab.addActionListener(e -> {
            tab.setSelected(true);
            toolbar.setUnderlineTarget(tab);
            ((CardLayout) pages.getLayout()).show(pages, key);
        });
        pages.add(scroll, key);
        toolbar.add(tab);
        group.add(tab);
        if (group.getButtonCount() == 1) {
            tab.setSelected(true);
            toolbar.setUnderlineTarget(tab);
        }
    }

    private EffectsPage speedPage() {
        EffectsPage page = new EffectsPage();
        EffectCard tempo = page.addCard("playbackSpeed");
        speed = slider(PlaybackSpeed.MIN, PlaybackSpeed.MAX);
        speed.setMinorTickSpacing(PlaybackSpeed.STEP);
        speed.setSnapToTicks(true);
        addSliderRow(tempo, "effectsSpeedMultiplier", speed, PlaybackSpeed::format, value -> {
            if (!speed.getValueIsAdjusting()) f.setPlaybackSpeed(PlaybackSpeed.toMultiplier(value));
        });
        int[] rates = {50, 75, 100, 125, 150, 200};
        JComponent[] shortcuts = new JComponent[rates.length];
        for (int i = 0; i < rates.length; i++) {
            int percent = rates[i];
            DialogButton preset = new DialogButton(PlaybackSpeed.format(percent), style.getTextColor());
            preset.addActionListener(e -> speed.setValue(percent));
            shortcuts[i] = preset;
        }
        tempo.addFlow(shortcuts);

        EffectCard tone = page.addCard("effectsPitchMode");
        addSlider(tone, "effectsPitch", PITCH, "pitch", value -> signed(value) + " " + getText("effectsSemitones"));
        pitchAvailability.setMessage(getText("effectsPluginChecking"));
        tone.addNote(pitchAvailability);
        addToggle(tone, "effectsTape", TAPE, null);
        tone.addFlow(button("effectsOriginal", () -> {
            settings.set(PITCH, 0);
            settings.set(TAPE, 0);
            f.setPlaybackSpeed(1);
            refresh();
            f.applyAudioEffects();
        }));
        return page;
    }

    private EffectsPage equalizerPage() {
        EffectsPage page = new EffectsPage();
        EffectCard eq = page.addCard("effectsEqPresetGroup");
        presets.setUI(new CustomComboBoxUI(presets, f, 204));
        presets.setRenderer(new CustomComboBoxRenderer(presets) {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focused) {
                CustomLabel label = getLabel(index);
                label.setDrawBg(selected);
                // 下拉框按单行绘制预设名，完整名称可在提示中查看
                label.putClientProperty("html.disable", true);
                label.setText(value == null ? "" : value.toString());
                return label;
            }
        });
        presets.getAccessibleContext().setAccessibleName(getText("effectsEqPreset"));
        presets.addActionListener(e -> selectPreset());
        eqMode.getAccessibleContext().setAccessibleName(getText("effectsEqMode"));
        String checking = getText("effectsPluginChecking") + " (equalizer-nbands)";
        eqMode.setOptionEnabled(1, false, checking);
        eqMode.addChangeListener(e -> {
            if (refreshing) return;
            settings.getEqualizer().parametric = eqMode.getSelectedIndex() == 1;
            showEqualizer();
            editEqualizer();
        });
        addToggle(eq, "effectsEqSwitch", EQUALIZER, null);
        eq.addSetting("effectsEqPreset", presets);
        eq.addSetting("effectsEqMode", eqMode);
        eq.addFlow(button("effectsEqSave", this::savePreset), updatePreset, deletePreset);

        EffectCard response = page.addCard("effectsEqResponse");
        graph.setPreferredSize(new HDDimension(500, 110));
        response.addContent(graph);
        eqControls.add(graphicControls(response), "graphic");
        eqControls.add(parametricControls(response), "parametric");
        response.addContent(eqControls);
        response.addTrailingAction(button("reset", () -> {
            settings.resetEqualizer();
            refresh();
            f.applyAudioEffects();
        }));
        return page;
    }

    private CustomPanel graphicControls(EffectCard card) {
        GridLayout grid = new GridLayout(0, gain.length, ScaleUtil.scale(5), ScaleUtil.scale(6));
        CustomPanel row = new CustomPanel(grid);
        card.onWidth(width -> {
            grid.setColumns(width >= ScaleUtil.scale(470) ? gain.length : 5);
            row.revalidate();
        });
        for (int i = 0; i < gain.length; i++) {
            final int band = i;
            int freq = AudioEffectSettings.GRAPHIC_FREQUENCIES[i];
            CustomSlider slider = gain[i] = slider(-12, 12);
            slider.setOrientation(SwingConstants.VERTICAL);
            slider.setUI(new VerticalSliderUI(slider, style.getSliderColor(), style.getSliderColor()));
            slider.setPreferredSize(new HDDimension(26, 83));
            slider.getAccessibleContext().setAccessibleName(freq + " Hz");
            CustomLabel value = label("0");
            slider.addChangeListener(e -> {
                int adjusted = slider.getValue();
                value.setText(signed(adjusted));
                if (refreshing) return;
                settings.getEqualizer().gains[band] = adjusted;
                editEqualizer();
            });
            CustomPanel column = new CustomPanel(new BorderLayout(0, ScaleUtil.scale(2)));
            column.add(value, BorderLayout.NORTH);
            column.add(slider, BorderLayout.CENTER);
            column.add(label(frequency(freq)), BorderLayout.SOUTH);
            row.add(column);
        }
        return row;
    }

    private CustomPanel parametricControls(EffectCard card) {
        int gap = ScaleUtil.scale(5);
        CustomPanel table = new CustomPanel(new BorderLayout());
        CustomBox rows = CustomBox.createVerticalBox();
        table.add(rows, BorderLayout.LINE_START);
        String[] names = {"effectsEqBand", "effectsEqFrequency", "effectsEqBandwidth", "effectsEqGain"};
        WrappedLabel[] headings = new WrappedLabel[4];
        for (int i = 0; i < headings.length; i++) {
            headings[i] = new WrappedLabel(getText(names[i]));
            headings[i].setHorizontalAlignment(SwingConstants.CENTER);
        }
        rows.add(parametricRow(headings, gap));
        int[] widths = {headings[0].getPreferredSize().width + ScaleUtil.scale(8), 0, 0, 0};
        for (int i = 0; i < bands.length; i++) {
            final int band = i;
            bands[i][0] = new CustomSpinner(1000, 20, 20000, 10);
            bands[i][1] = new CustomSpinner(100, 10, 20000, 10);
            bands[i][2] = new CustomSpinner(0, -12, 12, 1);
            for (int j = 0; j < bands[i].length; j++) {
                CustomSpinner input = bands[i][j];
                widths[j + 1] = Math.max(widths[j + 1], input.getPreferredSize().width);
                input.getAccessibleContext().setAccessibleName(getText(names[j + 1]) + " " + (i + 1));
                input.addChangeListener(e -> {
                    if (refreshing) return;
                    Equalizer eq = settings.getEqualizer();
                    eq.frequencies[band] = bands[band][0].intValue();
                    eq.bandwidths[band] = bands[band][1].intValue();
                    eq.parametricGains[band] = bands[band][2].intValue();
                    editEqualizer();
                });
                needs("equalizer-nbands", input);
            }
            rows.add(Box.createVerticalStrut(ScaleUtil.scale(3)));
            CustomLabel bandLabel = label(String.valueOf(i + 1));
            bandLabel.setPreferredSize(new Dimension(widths[0], bandLabel.getPreferredSize().height));
            rows.add(parametricRow(new JComponent[]{bandLabel, bands[i][0], bands[i][1], bands[i][2]}, gap));
        }
        int minimum = Arrays.stream(widths).sum() + 3 * gap;
        CustomScrollPane scroll = new CustomScrollPane();
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        card.onWidth(width -> {
            // 数值列优先保证完整显示，窄到放不下整张表时只滚动表格
            int spare = Math.max(0, Math.min(width - minimum, ScaleUtil.scale(108)));
            for (int i = 0; i < headings.length; i++) {
                WrappedLabel heading = headings[i];
                int cellWidth = widths[i] + (i == 0 ? 0 : spare / 3);
                heading.fitWidth(cellWidth);
                heading.setPreferredSize(null);
                heading.setPreferredSize(new Dimension(cellWidth, heading.getPreferredSize().height));
                if (i == 0) continue;
                for (CustomSpinner[] band : bands) {
                    CustomSpinner input = band[i - 1];
                    input.setPreferredSize(new Dimension(cellWidth, input.getPreferredSize().height));
                }
            }
            if (width < minimum && scroll.getParent() != table) {
                table.remove(rows);
                scroll.setViewportView(rows);
                table.add(scroll, BorderLayout.CENTER);
            } else if (width >= minimum && rows.getParent() != table) {
                table.remove(scroll);
                scroll.setViewportView(null);
                table.add(rows, BorderLayout.LINE_START);
            }
            if (width < minimum)
                scroll.setPreferredSize(new Dimension(width, rows.getPreferredSize().height + scroll.getThickness()));
        });
        return table;
    }

    // 各行使用相同的列宽，保留数值输入的边距与步进按钮
    private CustomPanel parametricRow(JComponent[] cells, int gap) {
        CustomPanel row = new CustomPanel(new GridBagLayout());
        GridBagConstraints column = new GridBagConstraints();
        column.fill = GridBagConstraints.VERTICAL;
        for (int i = 0; i < cells.length; i++) {
            column.gridx = i;
            column.insets.right = i == cells.length - 1 ? 0 : gap;
            row.add(cells[i], column);
        }
        return row;
    }

    private EffectsPage soundstagePage() {
        EffectsPage page = new EffectsPage();
        EffectCard channels = page.addCard("effectsChannels");
        addSlider(channels, "effectsBalance", BALANCE, null, value -> value == 0 ? "0" :
                (value < 0 ? "L " : "R ") + Math.abs(value) + "%");
        addToggle(channels, "effectsMono", MONO, null);
        addSlider(page.addCard("effectsStereo"), "effectsWidth", STEREO, "stereo", AudioEffectsDialog::percent);
        return page;
    }

    private EffectsPage specialPage() {
        EffectsPage page = new EffectsPage();
        EffectCard karaoke = page.addCard("effectsKaraoke");
        addSlider(karaoke, "effectsIntensity", KARAOKE, "audiokaraoke", AudioEffectsDialog::percent);
        EffectCard echo = page.addCard("effectsEchoGroup");
        addSlider(echo, "effectsEcho", ECHO, "audioecho", AudioEffectsDialog::percent);
        addSlider(echo, "effectsEchoDelay", ECHO_DELAY, "audioecho", value -> value + " ms");
        addSlider(echo, "effectsEchoFeedback", ECHO_FEEDBACK, "audioecho", AudioEffectsDialog::percent);
        EffectCard reverb = page.addCard("effectsReverbGroup");
        addSlider(reverb, "effectsReverb", REVERB, "audioecho", AudioEffectsDialog::percent);
        addSlider(reverb, "effectsRoom", REVERB_ROOM, "audioecho", value -> value + " ms");
        addSlider(reverb, "effectsReverbFeedback", REVERB_FEEDBACK, "audioecho", AudioEffectsDialog::percent);
        return page;
    }

    private EffectsPage advancedPage() {
        EffectsPage page = new EffectsPage();
        EffectCard loudness = page.addCard("effectsLoudness");
        addToggle(loudness, "effectsReplayGain", REPLAY_GAIN, "rgvolume");
        addToggle(loudness, "effectsAlbumGain", ALBUM_GAIN, "rgvolume");

        EffectCard dynamics = page.addCard("effectsDynamics");
        addToggle(dynamics, "effectsCompressor", COMPRESSOR, "audiodynamic");
        addSlider(dynamics, "effectsThreshold", THRESHOLD, "audiodynamic", value -> value + " dB");
        addSlider(dynamics, "effectsRatio", RATIO, "audiodynamic", value -> String.format(Locale.ROOT, "%.2f:1", value / 100.0));
        addToggle(dynamics, "effectsLimiter", LIMITER, "rglimiter");

        EffectCard filters = page.addCard("effectsFilters");
        addToggle(filters, "effectsHighPass", HIGH_PASS, "audiocheblimit");
        addSlider(filters, "effectsHighCutoff", HIGH_PASS_HZ, "audiocheblimit", value -> value + " Hz");
        addToggle(filters, "effectsLowPass", LOW_PASS, "audiocheblimit");
        addSlider(filters, "effectsLowCutoff", LOW_PASS_HZ, "audiocheblimit", value -> value + " Hz");

        EffectCard firControls = page.addCard("effectsFir");
        addToggle(firControls, "effectsEnableFir", FIR, "audiofirfilter");
        fir.setForeground(style.getTextColor());
        fir.setCaretColor(style.getTextColor());
        fir.getAccessibleContext().setAccessibleName(getText("effectsFirCoefficients"));
        CustomScrollPane editor = new CustomScrollPane(fir);
        editor.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        firControls.onWidth(width -> editor.setPreferredSize(new Dimension(
                Math.min(ScaleUtil.scale(420), Math.max(1, width - ScaleUtil.scale(155))), ScaleUtil.scale(52))));
        firControls.addSetting("effectsFirCoefficients", fir, editor);
        latency.getAccessibleContext().setAccessibleName(getText("effectsFirLatency"));
        DialogButton apply = button("effectsApply", this::applyFir);
        firControls.addSetting("effectsFirLatency", latency);
        firControls.addFlow(apply);
        firControls.addNote(firStatus);
        needs("audiofirfilter", fir, latency, apply);
        return page;
    }

    private void applyFir() {
        try {
            latency.commitEdit();
            String[] tokens = fir.getText().trim().split("[,，\\s]+", AudioEffectSettings.MAX_TAPS + 1);
            double[] coefficients = Arrays.stream(tokens).mapToDouble(Double::parseDouble).toArray();
            settings.setFir(coefficients, latency.intValue());
            settings.set(FIR, 1);
            toggles.get(FIR).setSelected(true);
            firStatus.setMessage(getText("effectsFirApplied"));
            f.applyAudioEffects();
        } catch (IllegalArgumentException | java.text.ParseException failure) {
            firStatus.setMessage(getText("effectsFirInvalid"));
        }
    }

    // 同步所有控件，避免预设或重置时逐个提交中间值
    private void refresh() {
        refreshing = true;
        toggles.forEach((key, control) -> control.setSelected(settings.enabled(key)));
        sliders.forEach((key, control) -> control.setValue(settings.get(key)));
        speed.setValue(PlaybackSpeed.toPercent(f.currSpeed));
        Equalizer eq = settings.getEqualizer();
        eqMode.setSelectedIndex(eq.parametric ? 1 : 0);
        for (int i = 0; i < gain.length; i++) gain[i].setValue((int) Math.round(eq.gains[i]));
        for (int i = 0; i < bands.length; i++) {
            bands[i][0].setValue((int) Math.round(eq.frequencies[i]));
            bands[i][1].setValue((int) Math.round(eq.bandwidths[i]));
            bands[i][2].setValue((int) Math.round(eq.parametricGains[i]));
        }
        refreshPresets();
        showEqualizer();
        fir.setText(Arrays.stream(settings.getFir()).mapToObj(Double::toString).collect(Collectors.joining(", ")));
        latency.setValue(settings.getFirLatency());
        firStatus.setMessage("");
        refreshing = false;
        if (pitchAvailable) updatePitchControls();
        graph.repaint();
    }

    private void showEqualizer() {
        ((CardLayout) eqControls.getLayout()).show(eqControls, settings.getEqualizer().parametric ? "parametric" : "graphic");
        eqControls.revalidate();
    }

    private void editEqualizer() {
        if (!settings.getPreset().startsWith(USER_PRESET)) {
            settings.setPreset("");
            refreshing = true;
            presets.setSelectedIndex(0);
            refreshing = false;
        }
        graph.repaint();
        f.applyAudioEffects();
    }

    private void refreshPresets() {
        DefaultComboBoxModel<PresetOption> options = new DefaultComboBoxModel<>();
        options.addElement(new PresetOption("", getText("custom")));
        for (EqualizerData preset : EqualizerData.values())
            options.addElement(new PresetOption(preset.getId(), preset.getLabel()));
        settings.getPresets().keySet().forEach(name -> options.addElement(new PresetOption(USER_PRESET + name, name)));
        for (int i = 0; i < options.getSize(); i++)
            if (settings.getPreset().equals(options.getElementAt(i).id))
                options.setSelectedItem(options.getElementAt(i));
        presets.setModel(options);
        updatePresetTip();
        updatePresetActions();
    }

    private void selectPreset() {
        PresetOption selected = (PresetOption) presets.getSelectedItem();
        if (refreshing || selected == null) return;
        String id = selected.id;
        settings.setPreset(id);
        updatePresetTip();
        if (!id.isEmpty()) {
            Equalizer eq;
            if (id.startsWith(USER_PRESET)) eq = settings.getPresets().get(id.substring(USER_PRESET.length()));
            else {
                eq = new Equalizer();
                eq.setGraphic(EqualizerData.find(id).getGains());
            }
            settings.loadPreset(eq);
            settings.set(EQUALIZER, 1);
            refresh();
            f.applyAudioEffects();
        }
        updatePresetActions();
    }

    private void updatePresetTip() {
        PresetOption selected = (PresetOption) presets.getSelectedItem();
        presets.setToolTipText(selected == null ? null : selected.label);
    }

    /**
     * 用标识区分名称与内置项相同的用户预设。
     */
    private static final class PresetOption {
        private final String id;
        private final String label;

        private PresetOption(String id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private void updatePresetActions() {
        boolean saved = settings.getPreset().startsWith(USER_PRESET)
                && settings.getPresets().containsKey(settings.getPreset().substring(USER_PRESET.length()));
        updatePreset.setEnabled(saved);
        deletePreset.setEnabled(saved);
    }

    private void savePreset() {
        String name = JOptionPane.showInputDialog(this, getText("effectsEqName"));
        if (name == null || (name = name.trim()).isEmpty()) return;
        if (settings.getPresets().containsKey(name)) {
            JOptionPane.showMessageDialog(this, getText("effectsEqDuplicate"));
            return;
        }
        settings.getPresets().put(name, settings.getEqualizer().copy());
        settings.setPreset(USER_PRESET + name);
        refresh();
    }

    private void updatePreset() {
        String name = settings.getPreset().substring(USER_PRESET.length());
        settings.getPresets().put(name, settings.getEqualizer().copy());
    }

    private void deletePreset() {
        if (JOptionPane.showConfirmDialog(this, getText("effectsEqDeletePrompt"), getText("effectsEqDelete"),
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        settings.getPresets().remove(settings.getPreset().substring(USER_PRESET.length()));
        settings.setPreset("");
        refresh();
    }

    private void addSlider(EffectCard card, String title, Parameter parameter, String plugin, IntFunction<String> format) {
        CustomSlider slider = slider(parameter.min, parameter.max);
        sliders.put(parameter, slider);
        CustomLabel value = addSliderRow(card, title, slider, format, next -> {
            settings.set(parameter, next);
            f.applyAudioEffects();
        });
        needs(plugin, slider, value);
    }

    // 让滑块和数值始终成组，行宽不足时一起移到标签下方
    private CustomLabel addSliderRow(EffectCard card, String title, CustomSlider slider,
                                     IntFunction<String> format, IntConsumer changed) {
        CustomLabel value = label(format.apply(slider.getValue()));
        value.setHorizontalAlignment(SwingConstants.TRAILING);
        slider.setPreferredSize(new HDDimension(164, 24));
        int valueWidth = value.getPreferredSize().width;
        for (int sample : new int[]{slider.getMinimum(), slider.getMaximum(), (slider.getMinimum() + slider.getMaximum()) / 2})
            valueWidth = Math.max(valueWidth, value.getFontMetrics(value.getFont()).stringWidth(format.apply(sample)));
        value.setPreferredSize(new Dimension(valueWidth + ScaleUtil.scale(6), value.getPreferredSize().height));
        slider.getAccessibleContext().setAccessibleName(getText(title));
        slider.addChangeListener(e -> {
            value.setText(format.apply(slider.getValue()));
            if (!refreshing) changed.accept(slider.getValue());
        });
        CustomPanel adjustment = new CustomPanel(new BorderLayout(ScaleUtil.scale(4), 0));
        adjustment.add(slider, BorderLayout.CENTER);
        CustomPanel readout = sliderValueColumn.add(value, () -> Integer.MAX_VALUE);
        adjustment.add(readout, BorderLayout.LINE_END);
        card.addSliderLine(title, slider, adjustment, readout);
        return value;
    }

    // 标题和说明留在左侧，调节控件与同一卡片的其他设置共用右边线
    private CustomPanel describedSetting(String key, JComponent control, JComponent adjustment,
                                         IntSupplier width) {
        String title = getText(key);
        SettingHeading heading = new SettingHeading(title, control, style.getTextColor());
        SettingExplanation explanation = new SettingExplanation(title, getText(key + "Help"), style.getTextColor(), width);
        heading.add(explanation.getButton(), BorderLayout.LINE_END);
        CustomPanel line = new CustomPanel(new SettingRowLayout(width, control instanceof CustomCheckBox));
        line.setBorder(new HDEmptyBorder(3, 0, 3, 0));
        line.add(heading, BorderLayout.LINE_START);
        CustomPanel controls;
        if (control instanceof SegmentedControl) {
            controls = SettingControlColumn.fitSegmented((SegmentedControl) control, width);
        } else if (control instanceof CustomComboBox) {
            controls = comboColumn.add(control, width);
        } else {
            controls = new CustomPanel(new FlowLayout(FlowLayout.TRAILING, CONTROL_GAP, 0));
            controls.add(adjustment);
        }
        line.add(controls, BorderLayout.CENTER);
        CustomPanel row = new CustomPanel(new BorderLayout());
        row.add(line, BorderLayout.NORTH);
        row.add(explanation, BorderLayout.CENTER);
        return row;
    }

    // 开关和点击标题共用既有音效更新逻辑
    private void addToggle(EffectCard card, String title, Parameter parameter, String plugin) {
        card.addSetting(title, toggle(title, parameter, plugin));
    }

    private CustomCheckBox toggle(String title, Parameter parameter, String plugin) {
        CustomCheckBox box = new CustomCheckBox(getText(title));
        box.setForeground(style.getTextColor());
        box.updateIconStyle();
        box.addActionListener(e -> {
            settings.set(parameter, box.isSelected() ? 1 : 0);
            if (parameter == TAPE && pitchAvailable) updatePitchControls();
            f.applyAudioEffects();
        });
        toggles.put(parameter, box);
        needs(plugin, box);
        return box;
    }

    private DialogButton button(String title, Runnable clicked) {
        DialogButton button = new DialogButton(getText(title), style.getTextColor());
        button.addActionListener(e -> clicked.run());
        return button;
    }

    private CustomSlider slider(int min, int max) {
        CustomSlider slider = new CustomSlider();
        slider.setMinimum(min);
        slider.setMaximum(max);
        slider.setForeground(style.getTextColor());
        slider.setFocusable(true);
        slider.setUI(new TrackSliderUI(slider));
        return slider;
    }

    private CustomLabel label(String text) {
        CustomLabel label = new CustomLabel(text);
        label.setForeground(style.getTextColor());
        return label;
    }

    private void needs(String plugin, JComponent... controls) {
        if (plugin == null) return;
        optional.computeIfAbsent(plugin, key -> new ArrayList<>()).addAll(Arrays.asList(controls));
        for (JComponent control : controls) {
            control.setEnabled(false);
            control.setToolTipText(getText("effectsPluginChecking"));
        }
    }

    private void checkPlugins() {
        new SwingWorker<Map<String, Boolean>, Void>() {
            @Override
            protected Map<String, Boolean> doInBackground() {
                Map<String, Boolean> supported = new LinkedHashMap<>();
                for (String plugin : optional.keySet()) {
                    try {
                        supported.put(plugin, GstMediaSession.supportsAudioEffect(plugin));
                    } catch (RuntimeException | LinkageError unavailable) {
                        supported.put(plugin, false);
                    }
                }
                return supported;
            }

            @Override
            protected void done() {
                if (!isDisplayable()) return;
                try {
                    Map<String, Boolean> supported = get();
                    optional.forEach((plugin, controls) -> controls.forEach(control -> status(control, plugin, supported.get(plugin))));
                    eqMode.setOptionEnabled(1, supported.getOrDefault("equalizer-nbands", false),
                            getText("effectsPluginMissing") + " (equalizer-nbands)");
                    pitchAvailable = supported.getOrDefault("pitch", false);
                    updatePitchControls();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException failure) {
                    // 可选处理插件不可用时，仍可使用基础音效
                }
            }
        }.execute();
    }

    // 磁带模式由播放倍率决定音调，关闭后恢复独立变调控件
    private void updatePitchControls() {
        boolean active = pitchAvailable && !settings.enabled(TAPE);
        optional.get("pitch").forEach(control -> control.setEnabled(active));
        pitchAvailability.setMessage(pitchAvailable ? settings.enabled(TAPE) ? getText("effectsTapePitch") : ""
                : getText("effectsPluginMissing") + " (pitch)");
    }

    private static void status(JComponent control, String plugin, boolean supported) {
        control.setEnabled(supported);
        control.setToolTipText(supported ? null : getText("effectsPluginMissing") + " (" + plugin + ")");
    }

    private static String percent(int value) {
        return value + "%";
    }

    private static String signed(int value) {
        return value > 0 ? "+" + value : Integer.toString(value);
    }

    private static String frequency(int hz) {
        return hz >= 1000 ? String.format(Locale.ROOT, "%.1fk", hz / 1000.0) : Integer.toString(hz);
    }

    /**
     * 垂直滚动，卡片始终跟随视口宽度。
     */
    private final class EffectsPage extends CustomPanel implements Scrollable {
        private final HDEmptyBorder padding = new HDEmptyBorder(12, 20, 4, 18);
        private final HDEmptyBorder compactPadding = new HDEmptyBorder(9, 12, 4, 11);
        private int viewportWidth;

        private EffectsPage() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(padding);
        }

        private EffectCard addCard(String title) {
            EffectCard card = new EffectCard(title);
            add(card);
            return card;
        }

        private void fitWidth(int width) {
            if (width <= 0 || viewportWidth == width) return;
            viewportWidth = width;
            setBorder(width < ScaleUtil.scale(380) ? compactPadding : padding);
            Insets insets = getInsets();
            for (Component card : getComponents())
                ((EffectCard) card).fitWidth(width - insets.left - insets.right);
            revalidate();
        }

        @Override
        public void doLayout() {
            fitWidth(getWidth());
            super.doLayout();
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return ScaleUtil.scale(24);
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(ScaleUtil.scale(24), visibleRect.height - ScaleUtil.scale(24));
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

    /**
     * 沿用设置页卡片配色、标题和内边距，控件行按内容决定高度。
     */
    private final class EffectCard extends CustomPanel {
        private final RoundedCard surface = new RoundedCard(0.1f, true, new BorderLayout(0, ScaleUtil.scale(6)));
        private final CustomBox rows = CustomBox.createVerticalBox();
        private final List<IntConsumer> widthUpdates = new ArrayList<>();
        private final HDEmptyBorder padding = new HDEmptyBorder(13, 15, 12, 15);
        private final HDEmptyBorder compactPadding = new HDEmptyBorder(10, 11, 10, 11);
        private int rowWidth = ScaleUtil.scale(560);

        private EffectCard(String titleKey) {
            super(new BorderLayout());
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setBorder(new HDEmptyBorder(0, 0, 12, 0));
            surface.setBorder(padding);
            WrappedLabel heading = new WrappedLabel(getText(titleKey), Fonts.NORMAL_TITLE2);
            onWidth(heading::fitWidth);
            surface.add(heading, BorderLayout.NORTH);
            surface.add(rows, BorderLayout.CENTER);
            add(surface, BorderLayout.CENTER);
        }

        // 控件从左侧紧凑排列，整体放不下时换到下一行
        private void addFlow(JComponent... components) {
            KeywordFlowLayout layout = new KeywordFlowLayout();
            layout.setHgap(ScaleUtil.scale(7));
            layout.setVgap(ScaleUtil.scale(2));
            CustomPanel line = new CustomPanel(layout);
            for (JComponent component : components) line.add(component);
            addContent(line);
            onWidth(width -> {
                for (JComponent component : components)
                    if (component instanceof WrappedLabel)
                        ((WrappedLabel) component).fitWidth(width - 2 * layout.getHgap());
                line.setPreferredSize(layout.layoutRows(line, width, false));
            });
        }

        // 将卡片自己的恢复按钮放在其控件下方的右侧
        private void addTrailingAction(JComponent action) {
            CustomPanel line = new CustomPanel(new FlowLayout(FlowLayout.TRAILING, CONTROL_GAP, 0));
            line.add(action);
            addContent(line);
        }

        private void addSetting(String title, JComponent control) {
            addSetting(title, control, control);
        }

        private void addSetting(String title, JComponent control, JComponent adjustment) {
            addContent(describedSetting(title, control, adjustment, () -> rowWidth));
        }

        // 窄窗口中缩短滑块，保留数值的完整宽度和右侧对齐
        private void addSliderLine(String title, CustomSlider slider, CustomPanel adjustment, JComponent readout) {
            CustomPanel sized = new CustomPanel(new BorderLayout()) {
                @Override
                public Dimension getPreferredSize() {
                    Dimension track = slider.getPreferredSize();
                    Dimension value = readout.getPreferredSize();
                    int available = rowWidth - 2 * CONTROL_GAP;
                    int room = Math.min(available, Math.max(value.width + ScaleUtil.scale(76), rowWidth / 2));
                    return new Dimension(Math.max(1, Math.min(room, track.width + value.width + ScaleUtil.scale(4))),
                            Math.max(track.height, value.height));
                }
            };
            sized.add(adjustment, BorderLayout.CENTER);
            addSetting(title, slider, sized);
        }

        private void addNote(WrappedLabel note) {
            addContent(note);
            onWidth(note::fitWidth);
        }

        private void addContent(JComponent content) {
            // 让 BoxLayout 伸展行宽，同时保留内容换行后的自然高度
            CustomPanel row = new CustomPanel(new BorderLayout()) {
                @Override
                public Dimension getMaximumSize() {
                    return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
                }
            };
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.setBorder(new HDEmptyBorder(2, 0, 2, 0));
            row.add(content, BorderLayout.CENTER);
            rows.add(row);
        }

        private void onWidth(IntConsumer update) {
            widthUpdates.add(update);
            update.accept(rowWidth);
        }

        private void fitWidth(int width) {
            surface.setBorder(width < ScaleUtil.scale(360) ? compactPadding : padding);
            Insets insets = surface.getInsets();
            rowWidth = Math.max(1, width - insets.left - insets.right);
            widthUpdates.forEach(update -> update.accept(rowWidth));
            // 失效旧的 BoxLayout 高度缓存，确保同一帧容纳新增的换行
            for (Component row : rows.getComponents()) row.invalidate();
            rows.invalidate();
            surface.invalidate();
            invalidate();
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    /**
     * 长标签和状态文案按实际可用宽度及字体度量换行。
     */
    private final class WrappedLabel extends CustomLabel {
        private String message;
        private int availableWidth = ScaleUtil.scale(560);

        private WrappedLabel(String text) {
            this(text, Fonts.NORMAL_TINY);
        }

        private WrappedLabel(String text, Font font) {
            setFont(font);
            setForeground(style.getTextColor());
            setHorizontalAlignment(SwingConstants.LEADING);
            setMessage(text);
        }

        private void setMessage(String text) {
            message = text;
            setVisible(!text.isEmpty());
            updateText();
        }

        private void fitWidth(int width) {
            if (availableWidth == width) return;
            availableWidth = width;
            updateText();
        }

        private void updateText() {
            // 给 HTML 字体回退的测宽差异留少量余量
            int width = Math.max(1, availableWidth - ScaleUtil.scale(5));
            setText(HtmlUtil.renderFontFallback(HtmlUtil.wrapLineByWidth(message, width, getFont().getSize())));
        }
    }

    /**
     * 在对数频轴上绘制组合响应及各频段的调节位置。
     */
    private final class EqualizerGraph extends CustomPanel {
        @Override
        public void paintComponent(Graphics g) {
            Graphics2D canvas = GraphicsUtil.setup(g.create());
            canvas.setFont(Fonts.NORMAL_TINY);
            canvas.setColor(ColorUtil.deriveAlpha(style.getTextColor(), .07f));
            int arc = ScaleUtil.scale(9);
            canvas.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            int left = ScaleUtil.scale(42), right = getWidth() - ScaleUtil.scale(16);
            int top = ScaleUtil.scale(13), bottom = getHeight() - ScaleUtil.scale(23);
            Equalizer eq = settings.getEqualizer();
            EqualizerResponse response = new EqualizerResponse(eq, eq.parametric);
            double[] gains = new double[161];
            double range = 12;
            for (int i = 0; i < gains.length; i++) {
                gains[i] = response.gainAt(EqualizerResponse.frequencyAt(i / (gains.length - 1.0)));
                range = Math.max(range, Math.abs(gains[i]));
            }
            int limit = (int) Math.ceil(range / 6) * 6;
            for (int db : new int[]{limit, limit / 2, 0, -limit / 2, -limit}) {
                int y = gainY(db, top, bottom, limit);
                canvas.setColor(ColorUtil.deriveAlpha(style.getTextColor(), db == 0 ? .45f : .17f));
                canvas.drawLine(left, y, right, y);
                canvas.setColor(ColorUtil.deriveAlpha(style.getTextColor(), .75f));
                canvas.drawString(signed(db) + (db == 0 ? " dB" : ""), ScaleUtil.scale(7), y + ScaleUtil.scale(4));
            }
            for (int hz : new int[]{20, 100, 1000, 10000}) {
                int x = frequencyX(hz, left, right);
                canvas.setColor(ColorUtil.deriveAlpha(style.getTextColor(), .17f));
                canvas.drawLine(x, top, x, bottom);
                canvas.setColor(ColorUtil.deriveAlpha(style.getTextColor(), .75f));
                canvas.drawString(frequency(hz), x, getHeight() - ScaleUtil.scale(6));
            }
            canvas.setColor(ColorUtil.deriveAlpha(style.getSliderColor(), settings.enabled(ENABLED) && settings.enabled(EQUALIZER) ? 1 : .55f));
            canvas.setStroke(new BasicStroke(ScaleUtil.scale(2)));
            Path2D line = new Path2D.Double();
            line.moveTo(left, gainY(gains[0], top, bottom, limit));
            for (int i = 1; i < gains.length; i++)
                line.lineTo(left + (right - left) * i / (gains.length - 1.0), gainY(gains[i], top, bottom, limit));
            canvas.draw(line);
            canvas.setColor(ColorUtil.deriveAlpha(style.getSliderColor(), .57f));
            for (int i = 0; i < (eq.parametric ? eq.parametricGains.length : eq.gains.length); i++) {
                int x = frequencyX(eq.parametric ? eq.frequencies[i] : AudioEffectSettings.GRAPHIC_FREQUENCIES[i], left, right);
                int y = gainY(eq.parametric ? eq.parametricGains[i] : eq.gains[i], top, bottom, limit);
                int radius = ScaleUtil.scale(2);
                canvas.drawOval(x - radius, y - radius, 2 * radius, 2 * radius);
            }
            canvas.dispose();
        }

        private int gainY(double gain, int top, int bottom, int limit) {
            return top + (int) Math.round((limit - gain) * (bottom - top) / (2 * limit));
        }

        private int frequencyX(double hz, int left, int right) {
            return left + (int) Math.round(Math.log(hz / 20.0) / Math.log(1000) * (right - left));
        }
    }
}
