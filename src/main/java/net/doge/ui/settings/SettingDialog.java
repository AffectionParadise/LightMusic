package net.doge.ui.settings;

import net.doge.config.BehaviorConfig;
import net.doge.config.ConfigValues;
import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.platform.DesktopUtil;
import net.doge.platform.chooser.PathChooser;
import net.doge.platform.window.WindowEffects;
import net.doge.playback.AudioQuality;
import net.doge.playback.PlaybackPreferences;
import net.doge.playback.engine.AudioOutputSettings;
import net.doge.playback.engine.MediaNetworkSettings;
import net.doge.playback.engine.gstreamer.AudioDevices;
import net.doge.ui.background.BackgroundEffectDialog;
import net.doge.ui.core.IconSizes;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.lyrics.DesktopLyricOptions;
import net.doge.ui.lyrics.DesktopLyricPreview;
import net.doge.ui.lyrics.LyricAlignment;
import net.doge.ui.lyrics.LyricListStyle;
import net.doge.ui.playback.AudioEffectsDialog;
import net.doge.ui.playback.SpectrumPopup;
import net.doge.ui.shell.CloseWindowOptions;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.shell.WindowSize;
import net.doge.ui.theme.*;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.ui.theme.editor.ColorChooserDialog;
import net.doge.ui.theme.editor.ManageCustomThemeDialog;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.base.TextSelectionTheme;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.combobox.ComboPopupTrigger;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.ui.StringComboBoxUI;
import net.doge.ui.widget.dialog.TipDialog;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.spinner.CustomSpinner;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.textfield.filter.LimitedDocumentFilter;
import net.doge.ui.widget.toolbar.WrappingToolBar;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @author Doge
 * @description 设置对话框
 * @date 2020/12/15
 */
public class SettingDialog extends AbstractTitledDialog<MainFrame> implements ThemeAware {
    private final SettingControlColumn comboColumn = new SettingControlColumn();
    private final SettingControlColumn fieldColumn = new SettingControlColumn();
    private final SettingControlColumn spinnerColumn = new SettingControlColumn();
    final PreferenceSettings preferences = new PreferenceSettings();
    private final PlaybackSettingsPage playbackPage = new PlaybackSettingsPage();
    private final SegmentedControl startup = choices("settings.startMain", "settings.startMini", "settings.startTray");
    private final CustomCheckBox rememberWindow = new CustomCheckBox(I18n.getText("settings.rememberWindow"));
    private final CustomCheckBox compactLists = new CustomCheckBox(I18n.getText("settings.compactLists"));
    private final CustomCheckBox recursive = new CustomCheckBox(I18n.getText("settings.recursive"));
    private final CustomCheckBox suggestions = new CustomCheckBox(I18n.getText("settings.suggestions"));
    private final CustomCheckBox miniPin = new CustomCheckBox(I18n.getText("mini.pin"));
    private final CustomCheckBox miniHide = new CustomCheckBox(I18n.getText("mini.autoHide"));
    private final CustomCheckBox miniLyric = new CustomCheckBox(I18n.getText("mini.lyric"));
    private final CustomCheckBox desktopTop = new CustomCheckBox(I18n.getText("lyrics.desktop.onTop"));
    private final CustomSpinner lyricOpacity = new CustomSpinner(100, 20, 100, 1);
    private final CustomSpinner backingOpacity = new CustomSpinner(65, 10, 100, 1);
    private final CustomSpinner lyricOffset = new CustomSpinner(0, -5000, 5000, 100);
    private final DownloadSettingsPage downloads = new DownloadSettingsPage();
    private final EngineSettingsPage engine = new EngineSettingsPage();
    private final StorageSettingsPage storage = new StorageSettingsPage();
    private Color textColor = ThemeManager.target().text;
    private Color iconColor = ThemeManager.target().icon;
    private Color secondaryTextColor = ThemeManager.target().secondary;
    private final int WIDTH = ScaleUtil.scale(920);
    private final int HEIGHT = ScaleUtil.scale(670);
    private final int SIDEBAR_WIDTH = ScaleUtil.scale(208);
    // 目录不存在提示

    private final HDEmptyBorder contentPadding = new HDEmptyBorder(12, 20, 0, 18);
    private final HDEmptyBorder cardPadding = new HDEmptyBorder(13, 15, 12, 15);
    private final CustomPanel buttonPanel = new CustomPanel(new HDFlowLayout(FlowLayout.TRAILING, 10, 0));
    private final CustomBox navigation = CustomBox.createVerticalBox();
    private final WrappingToolBar anchorBar = new WrappingToolBar(this::getMainColumnWidth);
    private final CustomScrollPane settingsScrollPane = new CustomScrollPane();
    private final CustomTextField settingsSearchField = new CustomTextField(10, false, false) {
        @Override
        public void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getDocument().getLength() != 0) return;
            Graphics2D copy = GraphicsUtil.text(g.create());
            copy.setColor(secondaryTextColor);
            FontMetrics metrics = copy.getFontMetrics();
            copy.drawString(I18n.getText("settings.search"), getInsets().left,
                    (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            copy.dispose();
        }
    };
    private final List<SettingsPage> pages = new ArrayList<>();
    private final List<CustomBox> navigationGroups = new ArrayList<>();
    private final CustomLabel noResultsLabel = new CustomLabel(I18n.getText("settings.noResults"));
    private SettingsPage currentPage, lyricSettingsPage;
    private SettingsCard desktopCard;
    private DesktopLyricPreview desktopPreview;
    private boolean openDesktop;
    private final SegmentedControl desktopLayout = choices("lyrics.desktop.single", "lyrics.desktop.bilingual", "lyrics.desktop.singAlong");
    private final SegmentedControl desktopBackground = choices("lyrics.desktop.clear", "lyrics.desktop.soft", "lyrics.desktop.contrast");
    private final SegmentedControl desktopAlign = new SegmentedControl(LyricAlignment.NAMES);
    private final SegmentedControl desktopSample = choices("theme.light", "theme.dark", "lyrics.desktop.picture");
    private final CustomCheckBox hideInVideo = new CustomCheckBox(I18n.getText("lyrics.desktop.video"));
    private final CustomCheckBox simulateLyrics = new CustomCheckBox(I18n.getText("lyrics.desktop.simulate"));
    private final CustomCheckBox keepTitle = new CustomCheckBox(I18n.getText("lyrics.desktop.keepTitle"));
    private final CustomCheckBox countdown = new CustomCheckBox(I18n.getText("lyrics.desktop.countdown"));
    private final SettingsAnchors anchors = new SettingsAnchors(settingsScrollPane, anchorBar, this::validate,
            (page, visible) -> {
                storage.visible(page, visible);
            });

    // 常规
    private final CustomPanel autoUpdatePanel = new CustomPanel();
    private final CustomCheckBox autoUpdateCheckBox = new CustomCheckBox(I18n.getText("settings.autoUpdate"));
    private final CustomPanel langPanel = new CustomPanel();
    private final CustomLabel langLabel = new CustomLabel(I18n.getText("settings.language"));
    private final SegmentedControl langOptions = new SegmentedControl(I18n.getLanguageNames());
    private final CustomPanel closeOptionPanel = new CustomPanel();
    private final CustomLabel closeOptionLabel = new CustomLabel(I18n.getText("settings.closeAction"));
    private final SegmentedControl closeOptions = new SegmentedControl(CloseWindowOptions.NAMES);

    // 外观
    private final CustomPanel fontPanel = new CustomPanel();
    private final CustomLabel fontLabel = new CustomLabel(I18n.getText("settings.font"));
    private final SegmentedControl fontOptions = new SegmentedControl(Fonts.NAMES);
    private final CustomPanel windowSizePanel = new CustomPanel();
    private final CustomLabel windowSizeLabel = new CustomLabel(I18n.getText("settings.windowSize"));
    private final CustomComboBox<String> windowSizeComboBox = new CustomComboBox<>();
    private final CustomCheckBox reduceListMotion = new CustomCheckBox(I18n.getText("list.reduceMotion"));
    private final CustomCheckBox systemGlass = new CustomCheckBox(I18n.getText("background.systemGlass"));
    private final DialogButton editBackground = new DialogButton(I18n.getText("background.edit"), textColor);
    private final CustomPanel showTabTextPanel = new CustomPanel();
    private final CustomCheckBox showTabTextCheckBox = new CustomCheckBox(I18n.getText("settings.showTabText"));
    private final CustomCheckBox recommendTabEnabledCheckBox = new CustomCheckBox(I18n.getText("navigation.discover"));
    private final CustomCheckBox rankTabEnabledCheckBox = new CustomCheckBox(I18n.getText("navigation.charts"));
    private final CustomCheckBox playlistTabEnabledCheckBox = new CustomCheckBox(I18n.getText("navigation.playlist"));
    private final CustomCheckBox albumTabEnabledCheckBox = new CustomCheckBox(I18n.getText("navigation.album"));
    private final CustomCheckBox artistTabEnabledCheckBox = new CustomCheckBox(I18n.getText("navigation.artist"));
    private final CustomCheckBox radioTabEnabledCheckBox = new CustomCheckBox(I18n.getText("navigation.radio"));
    private final CustomCheckBox mvTabEnabledCheckBox = new CustomCheckBox(I18n.getText("navigation.mv"));
    private final CustomCheckBox userTabEnabledCheckBox = new CustomCheckBox(I18n.getText("navigation.user"));
    private final CustomPanel showSheetButtonPanel = new CustomPanel();
    private final CustomCheckBox showSheetButtonCheckBox = new CustomCheckBox(I18n.getText("settings.showSheetMusicButton"));
    private final CustomPanel showFobButtonPanel = new CustomPanel();
    private final CustomCheckBox showFobButtonCheckBox = new CustomCheckBox(I18n.getText("settings.showSeekButtons"));
    private final CustomPanel albumCoverJellyPanel = new CustomPanel();
    private final CustomCheckBox albumCoverJellyCheckBox = new CustomCheckBox(I18n.getText("settings.albumCoverJellyEnabled"));
    private final CustomPanel albumCoverTiltPanel = new CustomPanel();
    private final CustomCheckBox albumCoverTiltCheckBox = new CustomCheckBox(I18n.getText("settings.albumCoverTiltEnabled"));
    private final CustomPanel lockDesktopLyricPanel = new CustomPanel();
    private final CustomCheckBox lockDesktopLyricCheckBox = new CustomCheckBox(I18n.getText("settings.lockDesktopLyric"));
    private final CustomPanel lyricListStylePanel = new CustomPanel();
    private final CustomLabel lyricListStyleLabel = new CustomLabel(I18n.getText("settings.lyricListStyle"));
    private final CustomComboBox<String> lyricListStyleComboBox = new CustomComboBox<>();
    private final CustomPanel lyricAlignmentPanel = new CustomPanel();
    private final CustomLabel lyricAlignmentLabel = new CustomLabel(I18n.getText("settings.lyricAlignment"));
    private final SegmentedControl lyricAlignmentOptions = new SegmentedControl(LyricAlignment.NAMES);

    // 历史记录
    private final int maxHistoryCountLimit = ConfigValues.MAX_HISTORY;
    private final CustomPanel maxHistoryCountPanel = new CustomPanel();
    private final CustomLabel maxHistoryCountLabel = CustomLabel.formatted("settings.maxHistoryCount", maxHistoryCountLimit);
    private final CustomTextField maxHistoryCountTextField = new CustomTextField(10);
    private final int maxSearchHistoryLimit = ConfigValues.MAX_SEARCH_HISTORY;
    private final CustomPanel maxSearchHistoryCountPanel = new CustomPanel();
    private final CustomLabel maxSearchHistoryCountLabel = CustomLabel.formatted("settings.maxSearchHistoryCount", maxSearchHistoryLimit);
    private final CustomTextField maxSearchHistoryCountTextField = new CustomTextField(10);

    private final ShortcutSettings shortcuts = new ShortcutSettings();
    private final OutputSettingsPage audioOutput = new OutputSettingsPage();

    private final DialogButton okButton;
    private final DialogButton applyButton;
    private final DialogButton cancelButton;

    // 从桌面浮动工具条直接打开对应的设置卡片。
    public void showDesktopLyrics() {
        openDesktop = true;
        showDialog();
    }

    public SettingDialog(MainFrame f) {
        super(f, I18n.getText("settings.title"));

        okButton = new DialogButton(I18n.getText("action.save"), textColor);
        applyButton = new DialogButton(I18n.getText("action.apply"), textColor);
        cancelButton = new DialogButton(I18n.getText("action.cancel"), textColor);
    }

    public void showDialog() {
        Rectangle bounds = SwingUtil.usableBounds(f.getGraphicsConfiguration());
        setSize(Math.min(WIDTH, bounds.width), Math.min(HEIGHT, bounds.height));

        initTitleBar();
        initView();
        initSettings();
        showPage(openDesktop ? lyricSettingsPage : pages.get(0));
        if (openDesktop)
            SwingUtilities.invokeLater(() -> settingsScrollPane.setVBarValue(anchors.getAnchorPosition(desktopCard)));

        setLocationRelativeTo(f);
        updateBgImg();

        trackVisibility(true);
        audioOutput.watch(true);
        try {
            setVisible(true);
        } finally {
            audioOutput.watch(false);
            engine.activate(null);
        }
    }

    private void initView() {
        CustomBox interfaceGroup = addNavigationGroup("settings.groupInterface");
        initAppearanceView(addPage(interfaceGroup, "settings.appearance", "app.appearance"),
                addPage(interfaceGroup, "settings.lyrics", "lyrics.style"));
        initThemeView(addPage(interfaceGroup, "theme.settings", "theme.palette"));
        SettingsPage mini = addPage(interfaceGroup, "settings.mini", "window.mini");
        CustomBox miniRows = addCard(mini, "settings.miniWindow").rows;
        addSettingRow(miniRows, new CustomPanel(), miniPin);
        addSettingRow(miniRows, new CustomPanel(), miniHide);
        addSettingRow(miniRows, new CustomPanel(), miniLyric);
        CustomBox musicGroup = addNavigationGroup("settings.groupMusic");
        SettingsPage playback = addPage(musicGroup, "settings.playback", "player.play");
        playbackPage.build(this, playback, textColor, f.getAudioEffects(), () -> new AudioEffectsDialog(f).showDialog());
        preferences.playback(this, playback);
        audioOutput.build(this, addPage(musicGroup, "settings.audioOutput", "player.output"), f.getAudioOutputSettings(), textColor);
        SettingsPage local = addPage(musicGroup, "settings.localMusic", "action.folder");
        CustomBox folders = addCard(local, "settings.scanFolders").rows;
        addDescribedSettingRow(folders, new CustomPanel(), "settings.recursive.help", recursive);
        preferences.library(this, folders);
        downloads.build(this, addPage(musicGroup, "settings.downloads", "action.download"));
        CustomBox applicationGroup = addNavigationGroup("settings.groupApplication");
        initGeneralView(addPage(applicationGroup, "settings.general", "app.settings"));
        SettingsPage search = addPage(applicationGroup, "settings.searchPage", "action.search");
        CustomBox keywords = addCard(search, "settings.keywordSearch").rows;
        addDescribedSettingRow(keywords, new CustomPanel(), "settings.suggestions.help", suggestions);
        preferences.search(this, search, keywords);
        storage.build(this, addPage(applicationGroup, "settings.networkCache", "app.networkCache"), textColor, secondaryTextColor, f::requestCacheClear);
        CustomBox advancedGroup = addNavigationGroup("settings.groupAdvanced");
        engine.build(this, addPage(advancedGroup, "settings.playbackEngine", "app.engine"), textColor, f::getSessionForDiagnostics);
        shortcuts.build(this, addPage(advancedGroup, "settings.shortcuts", "app.hotkeys"), f.shortcuts);

        configureScrollPane(settingsScrollPane);
        settingsScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        noResultsLabel.setForeground(secondaryTextColor);
        Container closeSlot = closeButton.getParent();
        topPanel.removeAll();
        topPanel.setLayout(new BorderLayout(ScaleUtil.scale(12), 0));
        topPanel.setBorder(new HDEmptyBorder(12, 20, 8, 18));
        titleLabel.setFont(Fonts.NORMAL_TITLE);
        titleLabel.setPreferredSize(null);
        closeButton.setToolTipText(I18n.getText("settings.close"));
        closeButton.getAccessibleContext().setAccessibleName(closeButton.getToolTipText());
        topPanel.add(titleLabel, BorderLayout.CENTER);
        topPanel.add(closeSlot, BorderLayout.LINE_END);
        anchorBar.setBorder(new HDEmptyBorder(0, 12, 0, 16));
        CustomPanel header = new CustomPanel(new BorderLayout());
        header.add(topPanel, BorderLayout.NORTH);
        header.add(anchorBar, BorderLayout.CENTER);

        okButton.addActionListener(e -> {
            if (!applySettings()) return;
            close();
        });
        applyButton.addActionListener(e -> {
            if (!applySettings()) return;
            new TipDialog(f, I18n.getText("settings.applySuccess"), true).showDialog();
        });
        cancelButton.addActionListener(e -> close());
        buttonPanel.add(okButton);
        buttonPanel.add(applyButton);
        buttonPanel.add(cancelButton);
        buttonPanel.setBorder(new HDEmptyBorder(8, 18, 12, 18));
        CustomPanel main = new CustomPanel(new BorderLayout());
        main.add(header, BorderLayout.NORTH);
        main.add(settingsScrollPane, BorderLayout.CENTER);
        main.add(buttonPanel, BorderLayout.SOUTH);
        CustomPanel layout = new CustomPanel(new BorderLayout());
        layout.add(createSidebar(), BorderLayout.LINE_START);
        layout.add(main, BorderLayout.CENTER);
        globalPanel.add(layout, BorderLayout.CENTER);
    }

    // 应用语言、关闭行为、更新和历史
    private void initGeneralView(SettingsPage page) {
        CustomBox application = addCard(page, "settings.applicationBehavior").rows;
        addSettingRow(application, langPanel, langLabel, langOptions);
        startup.setOptionEnabled(BehaviorConfig.Startup.TRAY.ordinal(), f.hasTray(), I18n.getText("settings.trayUnavailable"));
        addDescribedSettingRow(application, new CustomPanel(), "settings.startup.help", label("settings.startup", textColor), startup);
        addSettingRow(application, new CustomPanel(), rememberWindow);
        addSettingRow(application, closeOptionPanel, closeOptionLabel, closeOptions);
        addSettingRow(application, autoUpdatePanel, autoUpdateCheckBox);

        CustomBox history = addCard(page, "settings.history").rows;
        maxHistoryCountTextField.setDocumentFilter(new LimitedDocumentFilter(0, maxHistoryCountLimit));
        addSettingRow(history, maxHistoryCountPanel, maxHistoryCountLabel, maxHistoryCountTextField);
        maxSearchHistoryCountTextField.setDocumentFilter(new LimitedDocumentFilter(0, maxSearchHistoryLimit));
        addSettingRow(history, maxSearchHistoryCountPanel, maxSearchHistoryCountLabel, maxSearchHistoryCountTextField);
    }

    // 将界面、动态效果和歌词设置拆分成可独立浏览的分组
    private final SegmentedControl themeMode = choices("theme.default", "theme.auto", "theme.light", "theme.dark", "theme.system");
    private final SegmentedControl themeSource = choices("theme.static", "theme.album", "theme.smart");
    private final SegmentedControl themeGlass = choices("theme.clear", "theme.balanced", "theme.dense");
    private final SegmentedControl themeFolia = choices("theme.original", "theme.static", "theme.album");
    private final SegmentedControl themeSpectrum = choices("theme.static", "theme.album", "theme.gradient", "theme.mono");
    private final CustomCheckBox themeReadable = new CustomCheckBox(I18n.getText("theme.readable"));
    private final CustomCheckBox themeMotion = new CustomCheckBox(I18n.getText("theme.motion"));
    private final CustomCheckBox desktopIndependent = new CustomCheckBox(I18n.getText("theme.desktop"));
    private Color desktopText = ThemeManager.desktopText, desktopAccent = ThemeManager.desktopAccent;
    private final DialogButton desktopTextButton = new DialogButton(ColorContrast.hex(desktopText), textColor);
    private final DialogButton desktopAccentButton = new DialogButton(ColorContrast.hex(desktopAccent), textColor);

    static SegmentedControl choices(String... keys) {
        String[] labels = new String[keys.length];
        for (int i = 0; i < keys.length; i++) labels[i] = I18n.getText(keys[i]);
        return new SegmentedControl(labels);
    }

    @Override
    public void applyTheme(ThemeColors colors) {
        textColor = colors.text;
        iconColor = colors.icon;
        secondaryTextColor = colors.secondary;
    }

    // 主题库立即应用，其他偏好随设置页一起确认
    private void initThemeView(SettingsPage page) {
        CustomBox main = addCard(page, "theme.palette").rows;
        DialogButton open = new DialogButton(I18n.getText("theme.managerTitle"), textColor);
        open.setThemedIcon(ThemeIcon.load("theme.palette", 15));
        open.addActionListener(e -> new ManageCustomThemeDialog(f).showDialog());
        addSettingRow(main, new CustomPanel(), label("theme.library", textColor), open);
        addDescribedSettingRow(main, new CustomPanel(), "theme.mode.help", label("theme.mode", textColor), themeMode);
        addDescribedSettingRow(main, new CustomPanel(), "theme.source.help", label("theme.source", textColor), themeSource);
        CustomBox backdrop = addCard(page, "theme.surface").rows;
        addSettingRow(backdrop, new CustomPanel(), label("theme.glass", textColor), themeGlass);
        addDescribedSettingRow(backdrop, new CustomPanel(), "theme.readable.help", themeReadable);
        addSettingRow(backdrop, new CustomPanel(), themeMotion);
        CustomBox playback = addCard(page, "theme.playback").rows;
        addSettingRow(playback, new CustomPanel(), label("theme.folia", textColor), themeFolia);
        addSettingRow(playback, new CustomPanel(), label("theme.spectrum", textColor), themeSpectrum);
        DialogButton spectrum = new DialogButton(I18n.getText("action.open"), textColor);
        spectrum.addActionListener(e -> {
            int before = ThemeManager.spectrum;
            SpectrumPopup popup = new SpectrumPopup(f, f.spectrumPanel);
            popup.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
                public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent event) {
                }

                public void popupMenuCanceled(javax.swing.event.PopupMenuEvent event) {
                }

                public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent event) {
                    if (before != ThemeManager.spectrum) themeSpectrum.setSelectedIndex(ThemeManager.spectrum);
                }
            });
            popup.show(spectrum, 0, spectrum.getHeight());
        });
        addDescribedSettingRow(playback, new CustomPanel(), "settings.livePanel.help",
                label("settings.spectrumStyle", textColor), spectrum);
        addSettingRow(playback, new CustomPanel(), desktopIndependent);
        addSettingRow(playback, new CustomPanel(), label("theme.desktopText", textColor), desktopTextButton);
        addSettingRow(playback, new CustomPanel(), label("theme.desktopAccent", textColor), desktopAccentButton);
        desktopIndependent.addItemListener(e -> updateDesktopColors());
        desktopTextButton.addActionListener(e -> pickDesktopColor(false));
        desktopAccentButton.addActionListener(e -> pickDesktopColor(true));
    }

    private void pickDesktopColor(boolean accent) {
        ColorChooserDialog chooser = new ColorChooserDialog(f, accent ? desktopAccent : desktopText);
        chooser.showDialog();
        if (!chooser.isConfirmed()) return;
        if (accent) desktopAccent = chooser.getResult();
        else desktopText = chooser.getResult();
        updateDesktopColors();
    }

    private void updateDesktopColors() {
        desktopTextButton.setEnabled(desktopIndependent.isSelected());
        desktopAccentButton.setEnabled(desktopIndependent.isSelected());
        desktopTextButton.setText(ColorContrast.hex(desktopText));
        desktopAccentButton.setText(ColorContrast.hex(desktopAccent));
    }

    private void applyThemeSettings() {
        ThemeMode mode = ThemeMode.values()[themeMode.getSelectedIndex()];
        boolean changed = ThemeManager.mode != mode || ThemeManager.source != themeSource.getSelectedIndex()
                || ThemeManager.glass != themeGlass.getSelectedIndex() || ThemeManager.folia != themeFolia.getSelectedIndex()
                || ThemeManager.spectrum != themeSpectrum.getSelectedIndex() || ThemeManager.readable != themeReadable.isSelected()
                || ThemeManager.reduceMotion != themeMotion.isSelected() || ThemeManager.desktopIndependent != desktopIndependent.isSelected()
                || !desktopText.equals(ThemeManager.desktopText) || !desktopAccent.equals(ThemeManager.desktopAccent);
        if (!changed) return;
        ThemeManager.mode = mode;
        ThemeManager.source = themeSource.getSelectedIndex();
        ThemeManager.glass = themeGlass.getSelectedIndex();
        ThemeManager.folia = themeFolia.getSelectedIndex();
        ThemeManager.spectrum = themeSpectrum.getSelectedIndex();
        ThemeManager.readable = themeReadable.isSelected();
        ThemeManager.reduceMotion = themeMotion.isSelected();
        ThemeManager.desktopIndependent = desktopIndependent.isSelected();
        ThemeManager.desktopText = desktopText;
        ThemeManager.desktopAccent = desktopAccent;
        ThemeManager.refresh();
    }

    private void initAppearanceView(SettingsPage page, SettingsPage lyricsPage) {
        CustomBox window = addCard(page, "settings.windowAndText").rows;
        addSettingRow(window, fontPanel, fontLabel, fontOptions);
        addComboRow(window, windowSizePanel, windowSizeLabel, windowSizeComboBox, WindowSize.NAMES);

        CustomBox sidebar = addCard(page, "settings.navigation").rows;
        addSettingRow(sidebar, showTabTextPanel, showTabTextCheckBox);
        addSettingRow(sidebar, new CustomPanel(), reduceListMotion);
        addSettingRow(sidebar, new CustomPanel(), compactLists);
        addSettingRow(sidebar, new CustomPanel(), recommendTabEnabledCheckBox);
        addSettingRow(sidebar, new CustomPanel(), rankTabEnabledCheckBox);

        CustomBox musicHall = addCard(page, "settings.musicHallSearch").rows;
        for (CustomCheckBox checkBox : new CustomCheckBox[]{playlistTabEnabledCheckBox, albumTabEnabledCheckBox,
                artistTabEnabledCheckBox, radioTabEnabledCheckBox, mvTabEnabledCheckBox, userTabEnabledCheckBox})
            addSettingRow(musicHall, new CustomPanel(), checkBox);

        CustomBox player = addCard(page, "settings.playerButtons").rows;
        addSettingRow(player, showSheetButtonPanel, showSheetButtonCheckBox);
        addSettingRow(player, showFobButtonPanel, showFobButtonCheckBox);

        CustomBox cover = addCard(page, "settings.coverEffects").rows;
        addSettingRow(cover, albumCoverJellyPanel, albumCoverJellyCheckBox);
        addSettingRow(cover, albumCoverTiltPanel, albumCoverTiltCheckBox);
        initBackgroundSettings(addCard(page, "settings.background").rows);

        CustomBox lyricList = addCard(lyricsPage, "settings.lyricList").rows;
        addDescribedComboRow(lyricList, lyricListStylePanel, "settings.lyricListStyle.help",
                lyricListStyleLabel, lyricListStyleComboBox, LyricListStyle.getNames());
        addSettingRow(lyricList, lyricAlignmentPanel, lyricAlignmentLabel, lyricAlignmentOptions);
        lyricSettingsPage = lyricsPage;
        desktopCard = addCard(lyricsPage, "settings.desktopLyrics");
        CustomBox desktop = desktopCard.rows;
        desktopPreview = new DesktopLyricPreview(f::dialogBackground);
        Runnable refresh = () -> desktopPreview.sample(desktopLayout.getSelectedIndex(), desktopBackground.getSelectedIndex(),
                desktopAlign.getSelectedIndex(), desktopSample.getSelectedIndex(), simulateLyrics.isSelected(),
                backingOpacity.intValue(), lyricOpacity.intValue() / 100f);
        lyricOpacity.addChangeListener(e -> refresh.run());
        backingOpacity.addChangeListener(e -> refresh.run());
        desktopBackground.addChangeListener(e ->
                backingOpacity.setEnabled(desktopBackground.getSelectedIndex() != DesktopLyricOptions.CLEAR));
        for (SegmentedControl choice : new SegmentedControl[]{desktopLayout, desktopBackground, desktopAlign, desktopSample})
            choice.addChangeListener(e -> refresh.run());
        simulateLyrics.addItemListener(e -> refresh.run());
        addSettingRow(desktop, new CustomPanel(), label("lyrics.desktop.layout", textColor), desktopLayout);
        addSettingRow(desktop, new CustomPanel(), label("settings.lyricAlignment", textColor), desktopAlign);
        addSettingRow(desktop, new CustomPanel(), label("theme.background", textColor), desktopBackground);
        addSettingRow(desktop, new CustomPanel(), label("lyrics.desktop.preview", textColor), desktopSample);
        desktop.add(desktopPreview);
        addSettingRow(desktop, new CustomPanel(), label("settings.lyricOpacity", textColor), lyricOpacity);
        addSettingRow(desktop, new CustomPanel(), label("settings.backingOpacity", textColor), backingOpacity);
        addSettingRow(desktop, new CustomPanel(), desktopTop);
        addSettingRow(lyricList, new CustomPanel(), label("settings.lyricOffset", textColor), lyricOffset);
        preferences.appearance(this, window, lyricList);
        refresh.run();
        addSettingRow(desktop, new CustomPanel(), simulateLyrics);
        addSettingRow(desktop, new CustomPanel(), keepTitle);
        addSettingRow(desktop, new CustomPanel(), countdown);
        addSettingRow(desktop, new CustomPanel(), hideInVideo);
        addDescribedSettingRow(desktop, lockDesktopLyricPanel,
                "settings.lockDesktopLyric.help", lockDesktopLyricCheckBox);
    }

    // 备份只访问明确授权的曲库和收藏数据。
    void addBackupCard(SettingsPage page) {
        new LibraryBackupCard(this, page, textColor, data -> {
            f.putLocalMusicList(data);
            f.putCollectedItemList(data);
        }, data -> {
            f.loadLocalMusicList(data);
            f.loadCollectedMusicList(data);
        });
    }

    // 固定左栏宽度，导航列表可独立滚动
    private CustomPanel createSidebar() {
        RoundedCard sidebar = new RoundedCard(0.06f, false,
                new BorderLayout(0, ScaleUtil.scale(16)));
        sidebar.setPreferredSize(new Dimension(SIDEBAR_WIDTH, 0));
        sidebar.setBorder(new HDEmptyBorder(16, 14, 14, 14));
        CustomBox header = CustomBox.createVerticalBox();
        CustomLabel heading = label("settings.title", textColor);
        heading.setFont(Fonts.NORMAL_TITLE2);
        heading.setBorder(new HDEmptyBorder(0, 6, 0, 0));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(heading);
        header.add(Box.createVerticalStrut(ScaleUtil.scale(16)));

        RoundedCard search = new RoundedCard(0.1f, false, new BorderLayout(ScaleUtil.scale(6), 0));
        search.setBorder(new HDEmptyBorder(5, 8, 5, 8));
        search.setMaximumSize(new HDDimension(Integer.MAX_VALUE, 35));
        search.setAlignmentX(Component.LEFT_ALIGNMENT);
        search.add(new CustomLabel(ThemeIcon.dye(ThemeIcon.load("action.search"), iconColor)), BorderLayout.LINE_START);
        search.add(settingsSearchField, BorderLayout.CENTER);
        search.highlightOnFocus(settingsSearchField);
        settingsSearchField.setBorder(new HDEmptyBorder(2, 0, 2, 0));
        settingsSearchField.setHorizontalAlignment(SwingConstants.LEADING);
        settingsSearchField.setFont(Fonts.NORMAL_TINY);
        applyTextFieldTheme(settingsSearchField);
        settingsSearchField.getAccessibleContext().setAccessibleName(I18n.getText("settings.search"));
        settingsSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filterSettings();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filterSettings();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filterSettings();
            }
        });
        header.add(search);
        sidebar.add(header, BorderLayout.NORTH);
        CustomScrollPane sidebarScrollPane = new CustomScrollPane(navigation);
        configureScrollPane(sidebarScrollPane);
        sidebar.add(sidebarScrollPane, BorderLayout.CENTER);
        return sidebar;
    }

    // 导航按功能分组，搜索时可以整组隐藏无关页面
    private CustomBox addNavigationGroup(String titleKey) {
        CustomBox group = CustomBox.createVerticalBox();
        group.setAlignmentX(Component.LEFT_ALIGNMENT);
        group.setBorder(new HDEmptyBorder(0, 0, 16, 0));
        CustomLabel heading = label(titleKey, secondaryTextColor);
        heading.setFont(Fonts.NORMAL_TINY);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.setBorder(new HDEmptyBorder(0, 8, 8, 0));
        group.add(heading);
        navigation.add(group);
        navigationGroups.add(group);
        return group;
    }

    // 创建左侧导航入口及其主内容页
    private SettingsPage addPage(CustomBox group, String titleKey, String iconKey) {
        ImageIcon icon = ThemeIcon.load(iconKey, IconSizes.PRIMARY_NAVIGATION);
        SettingsPage page = new SettingsPage(I18n.getText(titleKey), icon, contentPadding, laidOut -> {
            if (settingsScrollPane.getViewportView() == laidOut.content) anchors.updateActiveAnchor();
        });
        page.button.addActionListener(e -> showPage(page));
        group.add(page.button);
        pages.add(page);
        return page;
    }

    // 使用同一个标题创建圆角卡片和顶部锚点
    SettingsCard addCard(SettingsPage page, String titleKey) {
        SettingsCard card = new SettingsCard(I18n.getText(titleKey), cardPadding, textColor);
        card.anchor.addActionListener(e -> anchors.jumpToCard(card));
        page.cards.add(card);
        page.content.add(card);
        return card;
    }

    // 左侧分类切换整页卡片，右侧导航显示当前可见的锚点
    private void showPage(SettingsPage page) {
        anchors.activate(page);
        currentPage = page;
        engine.activate(page);
        for (SettingsPage item : pages) item.button.setSelected(item == page);
        titleLabel.setText(page.button.getText());
        setTitle(I18n.getText("settings.title") + " · " + titleLabel.getText());
        anchorBar.select(null);
        anchorBar.removeAll();
        for (SettingsCard card : page.cards) {
            if (card.isVisible()) anchorBar.add(card.anchor);
        }
        anchorBar.setVisible(true);
        anchorBar.revalidate();
        anchorBar.repaint();
        if (settingsScrollPane.getViewportView() != page.content) settingsScrollPane.setViewportView(page.content);
        settingsScrollPane.scrollToTop();
        anchors.updateActiveAnchor();
    }

    // 搜索设置名称，保留原有控件和正在编辑的值
    private void filterSettings() {
        anchors.stop();
        SettingsPage firstMatch = SettingsSearch.filter(settingsSearchField.getText(), pages, navigationGroups);
        if (firstMatch == null) {
            titleLabel.setText(I18n.getText("settings.search"));
            anchorBar.select(null);
            anchorBar.setVisible(false);
            settingsScrollPane.setViewportView(noResultsLabel);
        } else {
            showPage(currentPage != null && currentPage.button.isVisible() ? currentPage : firstMatch);
        }
    }

    private static void configureScrollPane(CustomScrollPane pane) {
        pane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        pane.getViewport().setOpaque(false);
    }

    // 计算右侧栏和卡片内的可用宽度，预留滚动条的位置
    private int getMainColumnWidth() {
        return getWidth() - 2 * pixels - SIDEBAR_WIDTH;
    }

    // 搜索命中开关或编辑按钮时也始终显示独占背景的提示。
    private void initBackgroundSettings(CustomBox rows) {
        CustomBox group = CustomBox.createVerticalBox();
        addDescribedSettingRow(group, new CustomPanel(), "background.systemGlass.help", systemGlass);
        String text = I18n.getText("background.systemGlass.notice");
        systemGlass.getAccessibleContext().setAccessibleDescription(text);
        SettingHeading message = new SettingHeading(text, null, textColor);
        CustomPanel notice = new CustomPanel(new BorderLayout()) {
            @Override
            public Dimension getPreferredSize() {
                Insets padding = getInsets();
                int width = Math.max(1, getSettingRowWidth());
                int height = message.sizeWithin(width - padding.left - padding.right).height;
                return new Dimension(width, height + padding.top + padding.bottom);
            }

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }

            @Override
            public void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(ThemeManager.colors().accent);
                int bar = ScaleUtil.scale(3);
                g.fillRoundRect(0, bar, bar, getHeight() - 2 * bar, bar, bar);
            }
        };
        notice.setBorder(new HDEmptyBorder(5, 11, 5, 0));
        notice.add(message);
        group.add(notice);
        preferences.glass(this, group, systemGlass);
        systemGlass.addItemListener(e -> updateBackgroundEditor());
        editBackground.setThemedIcon(ThemeIcon.load("theme.artwork", 15));
        editBackground.addActionListener(e -> new BackgroundEffectDialog(f).showDialog());
        addSettingRow(group, new CustomPanel(), label("background.sceneStyle", textColor), editBackground);
        rows.add(group);
    }

    private void updateBackgroundEditor() {
        // 关闭后需应用才恢复编辑。系统暂时不支持毛玻璃时，保留普通背景的编辑入口。
        boolean pending = systemGlass.isSelected() && !f.backgrounds.isSystemGlassEnabled();
        editBackground.setEnabled(!pending && !f.globalPanel.isSystemGlass());
    }

    private int getSettingRowWidth() {
        Insets content = contentPadding.getBorderInsets();
        Insets card = cardPadding.getBorderInsets();
        return getMainColumnWidth() - settingsScrollPane.getThickness() - content.left - content.right - card.left - card.right;
    }

    static CustomLabel label(String key, Color color) {
        CustomLabel result = new CustomLabel(I18n.getText(key));
        result.setForeground(color);
        result.setHorizontalAlignment(SwingConstants.LEADING);
        return result;
    }

    // 添加一行设置项
    void addSettingRow(CustomBox contentBox, CustomPanel panel, JComponent... components) {
        panel.setBorder(new HDEmptyBorder(5, 0, 5, 0));
        if (components.length > 1 && components[0] instanceof JLabel) {
            JLabel title = (JLabel) components[0];
            title.setForeground(textColor);
            title.setHorizontalAlignment(SwingConstants.LEADING);
            layoutLabeledSettingRow(panel, title, Arrays.copyOfRange(components, 1, components.length));
        } else if (components.length == 1 && components[0] instanceof JLabel) {
            panel.setLayout(new BorderLayout());
            addSettingComponents(panel, components);
        } else {
            panel.setLayout(new HDFlowLayout(FlowLayout.LEADING, components.length > 1 ? 8 : 0, 0));
            addSettingComponents(panel, components);
        }
        if (!(panel.getLayout() instanceof SettingRowLayout))
            panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height));
        contentBox.add(panel);
    }

    // 胶囊开关使用同一条右边线，标题保留在左侧并可点击
    void addSettingRow(CustomBox content, CustomPanel row, CustomCheckBox checkBox) {
        row.setBorder(new HDEmptyBorder(5, 0, 5, 0));
        layoutLabeledSettingRow(row, new SettingHeading(checkBox.getText(), checkBox, textColor), checkBox);
        content.add(row);
    }

    // 设置标题和右侧控件沿用同一套行布局
    private void layoutLabeledSettingRow(CustomPanel panel, JComponent heading, JComponent... components) {
        panel.setLayout(new SettingRowLayout(this::getSettingRowWidth, heading instanceof SettingHeading));
        panel.add(heading, BorderLayout.LINE_START);
        SettingControlColumn column = null;
        if (components.length == 1) {
            JComponent input = components[0];
            if (input instanceof CustomComboBox) column = comboColumn;
            else if (input instanceof CustomTextField) column = fieldColumn;
            else if (input instanceof CustomSpinner) column = spinnerColumn;
        }
        CustomPanel controls;
        if (components.length == 1 && components[0] instanceof SegmentedControl) {
            controls = SettingControlColumn.fitSegmented((SegmentedControl) components[0], this::getSettingRowWidth);
        } else if (column == null) {
            controls = new CustomPanel(new HDFlowLayout(FlowLayout.TRAILING, 8, 0));
            addSettingComponents(controls, components);
        } else {
            applySettingComponentTheme(components[0]);
            controls = column.add(components[0], this::getSettingRowWidth);
        }
        panel.add(controls, BorderLayout.CENTER);
    }

    // 在标题旁放置说明入口，说明内容在当前设置项下方展开
    void addDescribedSettingRow(CustomBox content, CustomPanel row, String descriptionKey,
                                        JLabel title, JComponent control) {
        SettingExplanation explanation = new SettingExplanation(title.getText(), I18n.getText(descriptionKey), textColor, this::getSettingRowWidth);
        title.setForeground(textColor);
        title.setHorizontalAlignment(SwingConstants.LEADING);
        title.setLabelFor(control);
        CustomPanel heading = new CustomPanel(new BorderLayout(ScaleUtil.scale(4), 0));
        heading.add(title, BorderLayout.CENTER);
        heading.add(explanation.getButton(), BorderLayout.LINE_END);
        addExplainedSettingRow(content, row, heading, control, explanation);
    }

    // 说明内容独立于控件行，占用当前卡片的整行宽度
    private void addExplainedSettingRow(CustomBox content, CustomPanel row, JComponent heading,
                                        JComponent control, SettingExplanation explanation) {
        row.setBorder(new HDEmptyBorder(5, 0, 5, 0));
        layoutLabeledSettingRow(row, heading, control);

        CustomPanel setting = new CustomPanel(new BorderLayout()) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        setting.add(row, BorderLayout.NORTH);
        setting.add(explanation, BorderLayout.CENTER);
        content.add(setting);
    }

    // 说明按钮紧贴开关名称，点击名称仍可切换原来的复选框
    void addDescribedSettingRow(CustomBox content, CustomPanel row, String descriptionKey, CustomCheckBox checkBox) {
        SettingHeading heading = new SettingHeading(checkBox.getText(), checkBox, textColor);
        SettingExplanation explanation = new SettingExplanation(heading.getTitle(), I18n.getText(descriptionKey), textColor, this::getSettingRowWidth);
        heading.add(explanation.getButton(), BorderLayout.LINE_END);
        addExplainedSettingRow(content, row, heading, checkBox, explanation);
    }

    // 在设置项 Panel 中添加组件
    private void addSettingComponents(CustomPanel panel, JComponent... components) {
        for (JComponent component : components) {
            applySettingComponentTheme(component);
            panel.add(component);
        }
    }

    // 列式输入框和其他设置控件共用主题样式
    private void applySettingComponentTheme(JComponent component) {
        component.setForeground(textColor);
        if (component instanceof CustomCheckBox) ((CustomCheckBox) component).updateIconTheme();
        else if (component instanceof CustomTextField) applyTextFieldTheme((CustomTextField) component);
    }

    // 搜索和输入框共用主题文字、光标和选区颜色
    private void applyTextFieldTheme(JTextField field) {
        field.setForeground(textColor);
        field.setCaretColor(textColor);
        TextSelectionTheme.apply(field);
    }

    // 添加一行下拉框设置项
    void addComboRow(CustomBox contentBox, CustomPanel panel, CustomLabel label,
                             CustomComboBox<String> comboBox, String... choices) {
        prepareComboBox(comboBox, choices);
        addSettingRow(contentBox, panel, label, comboBox);
    }

    // 为带说明的下拉设置沿用通用下拉框样式和候选项
    void addDescribedComboRow(CustomBox content, CustomPanel panel, String descriptionKey, CustomLabel label,
                                      CustomComboBox<String> comboBox, String... choices) {
        prepareComboBox(comboBox, choices);
        addDescribedSettingRow(content, panel, descriptionKey, label, comboBox);
    }

    // 应用设置页使用的下拉框样式并填充选项
    private void prepareComboBox(CustomComboBox<String> comboBox, String... choices) {
        comboBox.setPopupTrigger(ComboPopupTrigger.CLICK_ONLY);
        comboBox.setUI(new StringComboBoxUI(comboBox, f));
        for (String choice : choices) comboBox.addItem(choice);
    }

    // 添加一行文件夹设置项
    void addDirectoryRow(CustomBox contentBox, CustomPanel panel, CustomLabel label, CustomTextField field) {
        DialogButton changeButton = new DialogButton(I18n.getText("settings.change"), textColor);
        changeButton.setThemedIcon(ThemeIcon.load("action.folder", 15));
        changeButton.addActionListener(e -> {
            File dir = PathChooser.openDirectory(this, I18n.getText("settings.chooseFolder"), new File(field.getText()));
            if (dir != null) field.setText(dir.getAbsolutePath());
        });

        DialogButton openButton = new DialogButton(I18n.getText("action.open"), textColor);
        openButton.setThemedIcon(ThemeIcon.load("action.open", 15));
        openButton.addActionListener(e -> {
            File dir = new File(field.getText());
            if (dir.exists()) DesktopUtil.open(dir);
            else new TipDialog(f, I18n.getText("library.folder.notFound"), true).showDialog();
        });

        panel.setLayout(new BorderLayout(0, ScaleUtil.scale(5)));
        panel.setBorder(new HDEmptyBorder(5, 0, 5, 0));
        label.setForeground(textColor);
        label.setHorizontalAlignment(SwingConstants.LEADING);
        panel.add(label, BorderLayout.NORTH);
        CustomPanel path = new CustomPanel(new BorderLayout(ScaleUtil.scale(8), 0));
        addSettingComponents(path, field);
        field.setHorizontalAlignment(SwingConstants.LEADING);
        CustomPanel actions = new CustomPanel(new HDFlowLayout(FlowLayout.TRAILING, 8, 0));
        addSettingComponents(actions, changeButton, openButton);
        path.add(actions, BorderLayout.LINE_END);
        panel.add(path, BorderLayout.CENTER);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height));
        contentBox.add(panel);
    }

    @Override
    public void dispose() {
        anchors.stop();
        storage.cancel();
        super.dispose();
    }

    // 按标签页的显示顺序加载设置
    private void initSettings() {
        // 常规
        autoUpdateCheckBox.setSelected(f.autoUpdate);
        langOptions.setSelectedIndex(I18n.getConfiguredLanguageIndex());
        closeOptions.setSelectedIndex(f.currCloseWindowOption);
        startup.setSelectedIndex(f.behavior().startup.ordinal());
        rememberWindow.setSelected(f.behavior().rememberWindow);
        suggestions.setSelected(f.behavior().suggestions);
        recursive.setSelected(f.behavior().recursive);
        compactLists.setSelected(f.isCompactLists());
        miniPin.setSelected(f.miniPin);
        miniHide.setSelected(f.miniHide);
        miniLyric.setSelected(f.miniLyric);

        // 外观
        fontOptions.setSelectedIndex(Fonts.currFont);
        windowSizeComboBox.setSelectedIndex(f.windowSize);
        showTabTextCheckBox.setSelected(f.showTabText);
        themeMode.setSelectedIndex(ThemeManager.mode.ordinal());
        themeSource.setSelectedIndex(ThemeManager.source);
        themeGlass.setSelectedIndex(ThemeManager.glass);
        themeFolia.setSelectedIndex(ThemeManager.folia);
        themeSpectrum.setSelectedIndex(ThemeManager.spectrum);
        themeReadable.setSelected(ThemeManager.readable);
        themeMotion.setSelected(ThemeManager.reduceMotion);
        desktopIndependent.setSelected(ThemeManager.desktopIndependent);
        updateDesktopColors();
        reduceListMotion.setSelected(CustomList.isReduceMotion());
        systemGlass.setSelected(f.backgrounds.isSystemGlassEnabled());
        systemGlass.setEnabled(systemGlass.isSelected() || WindowEffects.glassAvailable(f));
        updateBackgroundEditor();
        recommendTabEnabledCheckBox.setSelected(f.recommendTabEnabled);
        rankTabEnabledCheckBox.setSelected(f.rankTabEnabled);
        playlistTabEnabledCheckBox.setSelected(f.playlistTabEnabled);
        albumTabEnabledCheckBox.setSelected(f.albumTabEnabled);
        artistTabEnabledCheckBox.setSelected(f.artistTabEnabled);
        radioTabEnabledCheckBox.setSelected(f.radioTabEnabled);
        mvTabEnabledCheckBox.setSelected(f.mvTabEnabled);
        userTabEnabledCheckBox.setSelected(f.userTabEnabled);
        showSheetButtonCheckBox.setSelected(f.showSheetButton);
        showFobButtonCheckBox.setSelected(f.showFobButton);
        albumCoverJellyCheckBox.setSelected(f.albumCoverJellyEnabled);
        albumCoverTiltCheckBox.setSelected(f.albumCoverTiltEnabled);
        DesktopLyricOptions options = f.desktopLyricDialog.options;
        desktopTop.setSelected(f.desktopLyricOnTop);
        backingOpacity.setValue(options.backingOpacity);
        lyricOpacity.setValue(Math.round(f.desktopLyricOpacity * 100));
        lyricOffset.setValue((int) Math.round(f.getLyricOffset() * 1000));
        desktopLayout.setSelectedIndex(options.layout);
        desktopBackground.setSelectedIndex(options.background);
        backingOpacity.setEnabled(options.background != DesktopLyricOptions.CLEAR);
        desktopAlign.setSelectedIndex(options.alignment);
        hideInVideo.setSelected(options.hideForVideo);
        simulateLyrics.setSelected(options.simulate);
        keepTitle.setSelected(options.keepTitle);
        countdown.setSelected(options.countdown);
        lockDesktopLyricCheckBox.setSelected(f.desktopLyricLocked);
        lyricListStyleComboBox.setSelectedIndex(f.getLyricListStyle().ordinal());
        lyricAlignmentOptions.setSelectedIndex(LyricAlignment.lyricAlignmentIndex);

        MediaNetworkSettings network = f.getMediaNetworkSettings();
        downloads.load(f.autoDownloadLyric, f.verbatimTimeline, f.behavior());
        storage.load(network, f.maxCacheSize);
        engine.load(network);
        playbackPage.load(f.getPlaybackPreferences(), network.preferLossless, f.getAudioEffects());
        playbackPage.loadControls(f.behavior(), f.videoOnly, f.resumeAfterVideo, f.forwardOrBackwardTime,
                f.videoForwardOrBackwardTime, f.showTotalTime(), f.videoTimeElapsedMode);
        preferences.load(f);
        maxHistoryCountTextField.setText(String.valueOf(f.maxHistoryCount));
        maxSearchHistoryCountTextField.setText(String.valueOf(f.maxSearchHistoryCount));

    }

    private boolean applySettings() {
        AudioOutputSettings output;
        PlaybackPreferences playback;
        MediaNetworkSettings network;
        try {
            preferences.commit();
            lyricOpacity.commitEdit();
            if (backingOpacity.isEnabled()) backingOpacity.commitEdit();
            lyricOffset.commitEdit();
            playback = playbackPage.snapshot();
            output = audioOutput.snapshot();
            engine.commit();
            network = storage.snapshot(engine, playbackPage.preferLossless());
        } catch (java.text.ParseException failure) {
            new TipDialog(f, I18n.getText("settings.audioInvalidValue")).showDialog();
            return false;
        }
        if (!downloads.validNaming()) return showInvalidSetting("settings.invalidTemplate", downloads.templateField());
        if (!storage.validProxy(this)) return false;
        if (output.mode != AudioOutputSettings.Mode.EXCLUSIVE && !AudioDevices.supportsFormat(output)) {
            new TipDialog(f, I18n.getText("settings.audioFormatUnsupported")).showDialog();
            return false;
        }
        SettingsDraft draft = storage.draft(downloads.concurrencyField().getText(),
                maxHistoryCountTextField.getText(), maxSearchHistoryCountTextField.getText(), network, playback, output);
        if (!storage.validDirectories(this, draft)) return false;
        if (draft.downloads < 0)
            return showInvalidSetting("settings.invalid.concurrentTaskCount", downloads.concurrencyField());
        if (draft.history < 0) return showInvalidSetting("settings.invalid.historyCount", maxHistoryCountTextField);
        if (draft.searches < 0)
            return showInvalidSetting("settings.invalid.searchHistoryCount", maxSearchHistoryCountTextField);
        if (!f.backgrounds.setSystemGlass(systemGlass.isSelected())) {
            systemGlass.setSelected(false);
            new TipDialog(f, I18n.getText("background.systemGlass.failed")).showDialog();
            return false;
        }
        updateBackgroundEditor();
        applyValidatedSettings(draft);
        return true;
    }

    private void applyValidatedSettings(SettingsDraft draft) {
        // 常规
        f.autoUpdate = autoUpdateCheckBox.isSelected();
        f.currCloseWindowOption = closeOptions.getSelectedIndex();
        f.behavior().startup = BehaviorConfig.Startup.values()[startup.getSelectedIndex()];
        f.behavior().rememberWindow = rememberWindow.isSelected();
        f.behavior().recursive = recursive.isSelected();
        f.setSearchSuggestions(suggestions.isSelected());
        preferences.apply(f);
        f.applyMiniOptions(miniPin.isSelected(), miniHide.isSelected(), miniLyric.isSelected());
        f.setCompactLists(compactLists.isSelected());

        // 外观
        int size = windowSizeComboBox.getSelectedIndex();
        if (size >= 0 && size != f.windowSize) f.applyWindowSize(size);

        f.showTabText = showTabTextCheckBox.isSelected();
        CustomList.setReduceMotion(reduceListMotion.isSelected());
        f.updateTabSize();
        f.recommendTabEnabled = recommendTabEnabledCheckBox.isSelected();
        f.rankTabEnabled = rankTabEnabledCheckBox.isSelected();
        f.playlistTabEnabled = playlistTabEnabledCheckBox.isSelected();
        f.albumTabEnabled = albumTabEnabledCheckBox.isSelected();
        f.artistTabEnabled = artistTabEnabledCheckBox.isSelected();
        f.radioTabEnabled = radioTabEnabledCheckBox.isSelected();
        f.mvTabEnabled = mvTabEnabledCheckBox.isSelected();
        f.userTabEnabled = userTabEnabledCheckBox.isSelected();
        f.updateTabVisibility();

        f.showSheetButton = showSheetButtonCheckBox.isSelected();
        f.updateSheetButtonShowing();
        f.showFobButton = showFobButtonCheckBox.isSelected();
        f.updateFobButtonShowing();
        f.albumCoverJellyEnabled = albumCoverJellyCheckBox.isSelected();
        f.albumCoverTiltEnabled = albumCoverTiltCheckBox.isSelected();
        f.updateAlbumCoverEffects();
        DesktopLyricOptions options = f.desktopLyricDialog.options;
        f.desktopLyricOnTop = desktopTop.isSelected();
        f.desktopLyricDialog.updateOnTop();
        f.desktopLyricOpacity = lyricOpacity.intValue() / 100f;
        options.backingOpacity = backingOpacity.intValue();
        f.setLyricOffset(lyricOffset.intValue() / 1000d);
        options.layout = desktopLayout.getSelectedIndex();
        options.background = desktopBackground.getSelectedIndex();
        options.alignment = desktopAlign.getSelectedIndex();
        options.hideForVideo = hideInVideo.isSelected();
        options.keepTitle = keepTitle.isSelected();
        options.simulate = simulateLyrics.isSelected();
        options.countdown = countdown.isSelected();
        f.setDesktopLocked(lockDesktopLyricCheckBox.isSelected());
        f.desktopLyricDialog.applyOptions();
        LyricAlignment.lyricAlignmentIndex = lyricAlignmentOptions.getSelectedIndex();
        f.setLyricListStyle(LyricListStyle.values()[lyricListStyleComboBox.getSelectedIndex()]);

        // 下载与缓存
        downloads.apply(draft.downloads);
        downloads.applyNaming(f.behavior());
        f.autoDownloadLyric = downloads.autoDownloadLyric();
        f.verbatimTimeline = downloads.verbatimTimeline();
        boolean changed = storage.applyDirectories(f.maxCacheSize, draft);
        f.maxCacheSize = draft.cacheMiB;
        if (changed) f.applyMediaCacheLimit();
        f.videoOnly = playbackPage.videoOnly();
        f.resumeAfterVideo = playbackPage.resumeAfterVideo();
        f.forwardOrBackwardTime = playbackPage.musicSeekSeconds();
        f.applyTimeDisplay(playbackPage.musicTotal(), playbackPage.videoTotal(), playbackPage.videoSeekSeconds());
        playbackPage.applyControls(f.behavior());
        f.setPlaybackPreferences(draft.playback);
        int quality = AudioQuality.playQuality;
        if (playbackPage.apply(f.getAudioEffects())) f.applyAudioEffects();
        f.setMediaNetworkSettings(draft.network, changed || quality != AudioQuality.playQuality);
        f.setAudioOutputSettings(draft.output);

        f.maxHistoryCount = draft.history;
        for (int i = f.maxHistoryCount, s = f.historyModel.size(); i < s; i++)
            f.historyModel.remove(f.maxHistoryCount);

        f.maxSearchHistoryCount = draft.searches;
        CustomPanel[] searchHistoryPanels = {f.netMusicHistorySearchInnerPanel2, f.netPlaylistHistorySearchInnerPanel2,
                f.netAlbumHistorySearchInnerPanel2, f.netArtistHistorySearchInnerPanel2, f.netRadioHistorySearchInnerPanel2,
                f.netMvHistorySearchInnerPanel2, f.netUserHistorySearchInnerPanel2};
        for (CustomPanel panel : searchHistoryPanels) {
            for (int i = f.maxSearchHistoryCount, count = panel.getComponentCount(); i < count; i++)
                panel.remove(f.maxSearchHistoryCount);
        }

        // 快捷键
        shortcuts.apply(f.shortcuts);
        applyThemeSettings();
        desktopPreview.refresh();
        f.applyAppearance(langOptions.getSelectedIndex(), fontOptions.getSelectedIndex(), this);
    }

    // 带百分比或单位的组合文案需要重新生成，索引保持不变
    void refreshChoices(CustomComboBox<String> box, String[] values) {
        int selected = box.getSelectedIndex();
        box.setModel(new DefaultComboBoxModel<>(values));
        box.setSelectedIndex(selected);
    }

    public void refreshAppearance(boolean languageChanged) {
        desktopPreview.refresh();
        if (languageChanged) {
            refreshChoices(windowSizeComboBox, WindowSize.NAMES);
            playbackPage.refresh(this);
            preferences.refresh(this);
            audioOutput.refresh();
            noResultsLabel.setText(I18n.getText("settings.noResults"));
            settingsSearchField.getAccessibleContext().setAccessibleName(I18n.getText("settings.search"));
            closeButton.getAccessibleContext().setAccessibleName(I18n.getText("settings.close"));
        }
        for (SettingsPage page : pages) {
            for (SettingsCard card : page.cards) {
                card.anchor.setFont(Fonts.NAVIGATION);
                card.anchor.setText(I18n.localize(card.title));
            }
        }
        if (languageChanged && !settingsSearchField.getText().trim().isEmpty()) filterSettings();
        setTitle(I18n.getText("settings.title") + " · " + titleLabel.getText());
        revalidate();
        repaint();
        SwingUtilities.invokeLater(anchors::updateActiveAnchor);
    }

    // 提示不合法的值，并滚动到对应的设置卡片
    boolean showInvalidSetting(String textKey, CustomTextField field) {
        settingsSearchField.setText("");
        for (SettingsPage page : pages) {
            for (SettingsCard card : page.cards) {
                if (!SwingUtilities.isDescendingFrom(field, card)) continue;
                showPage(page);
                SwingUtilities.invokeLater(() -> {
                    validate();
                    settingsScrollPane.setVBarValue(anchors.getAnchorPosition(card));
                    field.scrollRectToVisible(new Rectangle(0, 0, field.getWidth(), field.getHeight()));
                    field.requestFocus();
                });
            }
        }
        new TipDialog(f, I18n.getText(textKey), true).showDialog();
        return false;
    }

}
