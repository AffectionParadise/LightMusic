package net.doge.ui.settings;

import net.doge.ui.background.BackgroundEffectDialog;
import net.doge.ui.playback.PlaybackDiagnosticsView;
import net.doge.ui.theme.editor.ColorChooserDialog;
import net.doge.ui.theme.editor.ManageCustomThemeDialog;
import net.doge.ui.widget.dialog.TipDialog;
import net.doge.config.ConfigValues;
import net.doge.ui.theme.*;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.app.GlobalExecutors;
import net.doge.i18n.I18n;
import net.doge.playback.AudioQuality;
import net.doge.playback.VideoQuality;
import net.doge.platform.SimplePath;
import net.doge.ui.typography.Fonts;
import net.doge.ui.core.IconSizes;
import net.doge.ui.lyrics.LyricAlignment;
import net.doge.ui.lyrics.LyricListStyle;
import net.doge.ui.shell.CloseWindowOptions;
import net.doge.ui.shell.WindowSize;
import net.doge.ui.shell.WindowState;
import net.doge.playback.PlaybackPreferences;
import net.doge.playback.engine.gstreamer.AudioDevices;
import net.doge.playback.audio.AudioEffectSettings;
import net.doge.playback.engine.AudioOutputSettings;
import net.doge.playback.engine.MediaNetworkSettings;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.core.layout.KeywordFlowLayout;
import net.doge.ui.widget.base.SlidingUnderline;
import net.doge.ui.widget.base.TextSelectionTheme;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.ui.StringComboBoxUI;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.*;
import net.doge.platform.chooser.PathChooser;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.spinner.CustomSpinner;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.textfield.filter.LimitedDocumentFilter;
import net.doge.infra.io.FileUtil;
import net.doge.platform.DesktopUtil;
import net.doge.infra.image.ScaleUtil;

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
    private final SegmentedControl transitionMode = new SegmentedControl(I18n.getText("settingsTransitionNormal"),
            I18n.getText("settingsTransitionGapless"), I18n.getText("settingsTransitionCrossfade"));
    private final CustomSpinner crossfadeSeconds = new CustomSpinner(5, 1, 12, 1);
    private final CustomCheckBox preloadTrack = new CustomCheckBox(I18n.getText("settingsPreloadTrack"));
    private final CustomCheckBox smoothPause = new CustomCheckBox(I18n.getText("settingsSmoothPause"));
    private final CustomCheckBox fadeStop = new CustomCheckBox(I18n.getText("settingsFadeStop"));
    private final CustomCheckBox replayGain = new CustomCheckBox(I18n.getText("settingsReplayGain"));
    private final CustomCheckBox rememberPosition = new CustomCheckBox(I18n.getText("settingsRememberPosition"));
    private final CustomCheckBox autoResume = new CustomCheckBox(I18n.getText("settingsAutoResume"));
    private final CustomCheckBox keepEffects = new CustomCheckBox(I18n.getText("settingsKeepEffects"));
    private final CustomSpinner networkRetries = new CustomSpinner(2, 0, 5, 1);
    private final CustomSpinner networkTimeout = new CustomSpinner(15, 3, 120, 1);
    private final CustomSpinner networkBuffer = new CustomSpinner(4, 1, 64, 1);
    private final CustomSpinner networkBufferSeconds = new CustomSpinner(0, 0, 30, 1);
    private final CustomTextField networkProxy = new CustomTextField(20);
    private final CustomCheckBox mediaDiskCache = new CustomCheckBox(I18n.getText("settingsMediaDiskCache"));
    private final CustomCheckBox preferLossless = new CustomCheckBox(I18n.getText("settingsPreferLossless"));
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
    private final CustomPanel anchorBar = new CustomPanel(new KeywordFlowLayout() {
        {
            setHgap(ScaleUtil.scale(8));
            setVgap(ScaleUtil.scale(6));
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            int width = getMainColumnWidth();
            return width > 0 ? layoutRows(parent, width, false) : super.preferredLayoutSize(parent);
        }
    }) {
        @Override
        protected void paintChildren(Graphics g) {
            super.paintChildren(g);
            anchorUnderline.paint(g);
        }
    };
    private final SlidingUnderline anchorUnderline = new SlidingUnderline(anchorBar);
    private final CustomScrollPane settingsScrollPane = new CustomScrollPane();
    private final CustomTextField settingsSearchField = new CustomTextField(10, false, false) {
        @Override
        public void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getDocument().getLength() != 0) return;
            Graphics copy = g.create();
            copy.setColor(secondaryTextColor);
            FontMetrics metrics = copy.getFontMetrics();
            copy.drawString(I18n.getText("settingsSearch"), getInsets().left,
                    (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            copy.dispose();
        }
    };
    private final List<SettingsPage> pages = new ArrayList<>();
    private final List<CustomBox> navigationGroups = new ArrayList<>();
    private final CustomLabel noResultsLabel = new CustomLabel(I18n.getText("settingsNoResults"));
    private CacheDetailsCard cacheDetails;
    private SettingsPage currentPage;
    private final SettingsAnchors anchors = new SettingsAnchors(settingsScrollPane, anchorUnderline, this::validate,
            (page, visible) -> {
                if (cacheDetails != null) cacheDetails.visible(page, visible);
            });

    // 常规
    private final CustomPanel autoUpdatePanel = new CustomPanel();
    private final CustomCheckBox autoUpdateCheckBox = new CustomCheckBox(I18n.getText("autoUpdate"));
    private final CustomPanel langPanel = new CustomPanel();
    private final CustomLabel langLabel = new CustomLabel(I18n.getText("lang"));
    private final SegmentedControl langOptions = new SegmentedControl(I18n.getLanguageNames());
    private final CustomPanel closeOptionPanel = new CustomPanel();
    private final CustomLabel closeOptionLabel = new CustomLabel(I18n.getText("closeOption"));
    private final SegmentedControl closeOptions = new SegmentedControl(CloseWindowOptions.NAMES);

    // 外观
    private final CustomPanel fontPanel = new CustomPanel();
    private final CustomLabel fontLabel = new CustomLabel(I18n.getText("font"));
    private final SegmentedControl fontOptions = new SegmentedControl(Fonts.NAMES);
    private final CustomPanel windowSizePanel = new CustomPanel();
    private final CustomLabel windowSizeLabel = new CustomLabel(I18n.getText("windowSize"));
    private final CustomComboBox<String> windowSizeComboBox = new CustomComboBox<>();
    private final CustomCheckBox reduceListMotion = new CustomCheckBox(I18n.getText("reduceListMotion"));
    private final CustomPanel showTabTextPanel = new CustomPanel();
    private final CustomCheckBox showTabTextCheckBox = new CustomCheckBox(I18n.getText("showTabText"));
    private final CustomCheckBox recommendTabEnabledCheckBox = new CustomCheckBox(I18n.getText("netRecommend"));
    private final CustomCheckBox rankTabEnabledCheckBox = new CustomCheckBox(I18n.getText("netRank"));
    private final CustomCheckBox playlistTabEnabledCheckBox = new CustomCheckBox(I18n.getText("netPlaylist"));
    private final CustomCheckBox albumTabEnabledCheckBox = new CustomCheckBox(I18n.getText("netAlbum"));
    private final CustomCheckBox artistTabEnabledCheckBox = new CustomCheckBox(I18n.getText("netArtist"));
    private final CustomCheckBox radioTabEnabledCheckBox = new CustomCheckBox(I18n.getText("netRadio"));
    private final CustomCheckBox mvTabEnabledCheckBox = new CustomCheckBox(I18n.getText("netMv"));
    private final CustomCheckBox userTabEnabledCheckBox = new CustomCheckBox(I18n.getText("netUser"));
    private final CustomPanel showSheetButtonPanel = new CustomPanel();
    private final CustomCheckBox showSheetButtonCheckBox = new CustomCheckBox(I18n.getText("showSheetButton"));
    private final CustomPanel showFobButtonPanel = new CustomPanel();
    private final CustomCheckBox showFobButtonCheckBox = new CustomCheckBox(I18n.getText("showFobButton"));
    private final CustomPanel albumCoverJellyPanel = new CustomPanel();
    private final CustomCheckBox albumCoverJellyCheckBox = new CustomCheckBox(I18n.getText("albumCoverJellyEnabled"));
    private final CustomPanel albumCoverTiltPanel = new CustomPanel();
    private final CustomCheckBox albumCoverTiltCheckBox = new CustomCheckBox(I18n.getText("albumCoverTiltEnabled"));
    private final CustomPanel lockDesktopLyricPanel = new CustomPanel();
    private final CustomCheckBox lockDesktopLyricCheckBox = new CustomCheckBox(I18n.getText("lockDesktopLyric"));
    private final CustomPanel lyricListStylePanel = new CustomPanel();
    private final CustomLabel lyricListStyleLabel = new CustomLabel(I18n.getText("lyricListStyle"));
    private final CustomComboBox<String> lyricListStyleComboBox = new CustomComboBox<>();
    private final CustomPanel lyricAlignmentPanel = new CustomPanel();
    private final CustomLabel lyricAlignmentLabel = new CustomLabel(I18n.getText("lyricAlignment"));
    private final SegmentedControl lyricAlignmentOptions = new SegmentedControl(LyricAlignment.NAMES);

    // 下载与缓存
    private final CustomPanel autoDownloadLyricPanel = new CustomPanel();
    private final CustomCheckBox autoDownloadLyricCheckBox = new CustomCheckBox(I18n.getText("autoDownloadLyric"));
    private final CustomPanel verbatimTimelinePanel = new CustomPanel();
    private final CustomCheckBox verbatimTimelineCheckBox = new CustomCheckBox(I18n.getText("verbatimTimeline"));
    private final CustomPanel audioDownQualityPanel = new CustomPanel();
    private final CustomLabel audioDownQualityLabel = new CustomLabel(I18n.getText("audioDownQuality"));
    private final CustomComboBox<String> audioDownQualityComboBox = new CustomComboBox<>();
    private final CustomPanel videoDownQualityPanel = new CustomPanel();
    private final CustomLabel videoDownQualityLabel = new CustomLabel(I18n.getText("videoDownQuality"));
    private final CustomComboBox<String> videoDownQualityComboBox = new CustomComboBox<>();
    private final CustomPanel musicDownPanel = new CustomPanel();
    private final CustomLabel musicDownLabel = new CustomLabel(I18n.getText("musicDown"));
    private final CustomTextField musicDownPathTextField = new CustomTextField(20);
    private final CustomPanel mvDownPanel = new CustomPanel();
    private final CustomLabel mvDownLabel = new CustomLabel(I18n.getText("mvDown"));
    private final CustomTextField mvDownPathTextField = new CustomTextField(20);
    private final CustomPanel cachePanel = new CustomPanel();
    private final CustomLabel cacheLabel = new CustomLabel(I18n.getText("cache"));
    private final CustomTextField cachePathTextField = new CustomTextField(20);
    private final int maxCacheSizeLimit = ConfigValues.MAX_CACHE_MB;
    private final CustomPanel maxCacheSizePanel = new CustomPanel();
    private final CustomLabel maxCacheSizeLabel = CustomLabel.formatted("maxCacheSize", maxCacheSizeLimit);
    private final CustomTextField maxCacheSizeTextField = new CustomTextField(10);
    private final int maxConcurrentTaskCountLimit = ConfigValues.MAX_TASKS;
    private final CustomPanel maxConcurrentTaskCountPanel = new CustomPanel();
    private final CustomLabel maxConcurrentTaskCountLabel = CustomLabel.formatted("maxConcurrentTaskCount", maxConcurrentTaskCountLimit);
    private final CustomTextField maxConcurrentTaskCountTextField = new CustomTextField(10);

    // 播放与历史
    private final CustomPanel audioPlayQualityPanel = new CustomPanel();
    private final CustomLabel audioPlayQualityLabel = new CustomLabel(I18n.getText("audioPlayQuality"));
    private final CustomComboBox<String> audioPlayQualityComboBox = new CustomComboBox<>();
    private final CustomPanel videoPlayQualityPanel = new CustomPanel();
    private final CustomLabel videoPlayQualityLabel = new CustomLabel(I18n.getText("videoPlayQuality"));
    private final CustomComboBox<String> videoPlayQualityComboBox = new CustomComboBox<>();
    private final CustomPanel videoOnlyPanel = new CustomPanel();
    private final CustomCheckBox videoOnlyCheckBox = new CustomCheckBox(I18n.getText("videoOnly"));
    private final CustomPanel fobPanel = new CustomPanel();
    private final CustomLabel fobLabel = new CustomLabel(I18n.getText("fob"));
    private final CustomComboBox<String> fobComboBox = new CustomComboBox<>();
    private final int maxHistoryCountLimit = ConfigValues.MAX_HISTORY;
    private final CustomPanel maxHistoryCountPanel = new CustomPanel();
    private final CustomLabel maxHistoryCountLabel = CustomLabel.formatted("maxHistoryCount", maxHistoryCountLimit);
    private final CustomTextField maxHistoryCountTextField = new CustomTextField(10);
    private final int maxSearchHistoryLimit = ConfigValues.MAX_SEARCH_HISTORY;
    private final CustomPanel maxSearchHistoryCountPanel = new CustomPanel();
    private final CustomLabel maxSearchHistoryCountLabel = CustomLabel.formatted("maxSearchHistoryCount", maxSearchHistoryLimit);
    private final CustomTextField maxSearchHistoryCountTextField = new CustomTextField(10);

    private final ShortcutSettings shortcuts = new ShortcutSettings();
    private final OutputSettingsPage audioOutput = new OutputSettingsPage();

    private final DialogButton okButton;
    private final DialogButton applyButton;
    private final DialogButton cancelButton;
    private SettingsPage enginePage;
    private PlaybackDiagnosticsView playbackDiagnostics;

    public SettingDialog(MainFrame f) {
        super(f, I18n.getText("settingTitle"));

        okButton = new DialogButton(I18n.getText("save"), textColor);
        applyButton = new DialogButton(I18n.getText("dialogApply"), textColor);
        cancelButton = new DialogButton(I18n.getText("cancel"), textColor);
    }

    public void showDialog() {
        GraphicsConfiguration screen = f.getGraphicsConfiguration();
        Rectangle bounds = screen.getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(screen);
        setSize(Math.min(WIDTH, bounds.width - insets.left - insets.right),
                Math.min(HEIGHT, bounds.height - insets.top - insets.bottom));

        initTitleBar();
        initView();
        initSettings();
        showPage(pages.get(0));

        setLocationRelativeTo(f);
        updateBgImg();

        trackVisibility(true);
        audioOutput.watch(true);
        try {
            setVisible(true);
        } finally {
            audioOutput.watch(false);
            playbackDiagnostics.setActive(false);
        }
    }

    private void initView() {
        CustomBox interfaceGroup = addNavigationGroup("settingsGroupInterface");
        initAppearanceView(addPage(interfaceGroup, "appearance", "theme.palette"),
                addPage(interfaceGroup, "settingsLyrics", "lyrics.style"));
        initThemeView(addPage(interfaceGroup, "themeSettings", "theme.palette"));
        CustomBox musicGroup = addNavigationGroup("settingsGroupMusic");
        initPlaybackView(addPage(musicGroup, "settingsPlayback", "player.play"));
        audioOutput.build(this, addPage(musicGroup, "settingsAudioOutput", "player.output"), f.getAudioOutputSettings(), textColor);
        initDownloadView(addPage(musicGroup, "settingsDownloads", "action.download"));
        CustomBox applicationGroup = addNavigationGroup("settingsGroupApplication");
        initGeneralView(addPage(applicationGroup, "generalTab", "app.settings"));
        initStorageView(addPage(applicationGroup, "settingsNetworkCache", "action.folder"));
        CustomBox advancedGroup = addNavigationGroup("settingsGroupAdvanced");
        enginePage = addPage(advancedGroup, "settingsPlaybackEngine", "app.engine");
        initEngineView(enginePage);
        shortcuts.build(this, addPage(advancedGroup, "hotkey", "app.hotkeys"), f.shortcuts);

        configureScrollPane(settingsScrollPane);
        settingsScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        noResultsLabel.setForeground(secondaryTextColor);
        Container closeSlot = closeButton.getParent();
        topPanel.removeAll();
        topPanel.setLayout(new BorderLayout(ScaleUtil.scale(12), 0));
        topPanel.setBorder(new HDEmptyBorder(12, 20, 8, 18));
        titleLabel.setFont(Fonts.NORMAL_TITLE);
        titleLabel.setPreferredSize(null);
        closeButton.setToolTipText(I18n.getText("settingsClose"));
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
            new TipDialog(f, I18n.getText("applySuccess"), true).showDialog();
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
        CustomBox application = addCard(page, "settingsApplicationBehavior").rows;
        addSettingRow(application, langPanel, langLabel, langOptions);
        addSettingRow(application, closeOptionPanel, closeOptionLabel, closeOptions);
        addSettingRow(application, autoUpdatePanel, autoUpdateCheckBox);

        CustomBox history = addCard(page, "settingsHistory").rows;
        maxHistoryCountTextField.setDocumentFilter(new LimitedDocumentFilter(0, maxHistoryCountLimit));
        addSettingRow(history, maxHistoryCountPanel, maxHistoryCountLabel, maxHistoryCountTextField);
        maxSearchHistoryCountTextField.setDocumentFilter(new LimitedDocumentFilter(0, maxSearchHistoryLimit));
        addSettingRow(history, maxSearchHistoryCountPanel, maxSearchHistoryCountLabel, maxSearchHistoryCountTextField);
    }

    // 将界面、动态效果和歌词设置拆分成可独立浏览的分组
    private final CustomComboBox<String> themeMode = new CustomComboBox<>();
    private final SegmentedControl themeSource = choices("themeStatic", "themeAlbum", "themeSmart");
    private final SegmentedControl themeGlass = choices("themeClear", "themeBalanced", "themeDense");
    private final SegmentedControl themeFolia = choices("themeOriginal", "themeStatic", "themeAlbum");
    private final SegmentedControl themeSpectrum = choices("themeStatic", "themeAlbum", "themeGradient", "themeMono");
    private final CustomCheckBox themeReadable = new CustomCheckBox(I18n.getText("themeReadable"));
    private final CustomCheckBox themeMotion = new CustomCheckBox(I18n.getText("themeMotion"));
    private final CustomCheckBox desktopIndependent = new CustomCheckBox(I18n.getText("themeDesktop"));
    private Color desktopText = ThemeManager.desktopText, desktopAccent = ThemeManager.desktopAccent;
    private final DialogButton desktopTextButton = new DialogButton(ColorContrast.hex(desktopText), textColor);
    private final DialogButton desktopAccentButton = new DialogButton(ColorContrast.hex(desktopAccent), textColor);

    private SegmentedControl choices(String... keys) {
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
        CustomBox main = addCard(page, "themePalette").rows;
        DialogButton open = new DialogButton(I18n.getText("manageThemeTitle"), textColor);
        open.addActionListener(e -> new ManageCustomThemeDialog(f).showDialog());
        addSettingRow(main, new CustomPanel(), label("themeLibrary", textColor), open);
        addDescribedComboRow(main, new CustomPanel(), "themeModeHelp", label("themeMode", textColor), themeMode,
                I18n.getText("themeDefault"), I18n.getText("themeAuto"), I18n.getText("themeLight"),
                I18n.getText("themeDark"), I18n.getText("themeSystem"));
        addDescribedSettingRow(main, new CustomPanel(), "themeSourceHelp", label("themeSource", textColor), themeSource);
        CustomBox backdrop = addCard(page, "themeSurface").rows;
        addSettingRow(backdrop, new CustomPanel(), label("themeGlass", textColor), themeGlass);
        addDescribedSettingRow(backdrop, new CustomPanel(), "themeReadableHelp", themeReadable);
        addSettingRow(backdrop, new CustomPanel(), themeMotion);
        CustomBox playback = addCard(page, "themePlayback").rows;
        addSettingRow(playback, new CustomPanel(), label("themeFolia", textColor), themeFolia);
        addSettingRow(playback, new CustomPanel(), label("themeSpectrum", textColor), themeSpectrum);
        addSettingRow(playback, new CustomPanel(), desktopIndependent);
        addSettingRow(playback, new CustomPanel(), label("themeDesktopText", textColor), desktopTextButton);
        addSettingRow(playback, new CustomPanel(), label("themeDesktopAccent", textColor), desktopAccentButton);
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
        CustomBox window = addCard(page, "settingsWindowAndText").rows;
        addSettingRow(window, fontPanel, fontLabel, fontOptions);
        addComboRow(window, windowSizePanel, windowSizeLabel, windowSizeComboBox, WindowSize.NAMES);

        CustomBox sidebar = addCard(page, "settingsNavigation").rows;
        addSettingRow(sidebar, showTabTextPanel, showTabTextCheckBox);
        addSettingRow(sidebar, new CustomPanel(), reduceListMotion);
        addSettingRow(sidebar, new CustomPanel(), recommendTabEnabledCheckBox);
        addSettingRow(sidebar, new CustomPanel(), rankTabEnabledCheckBox);

        CustomBox musicHall = addCard(page, "settingsMusicHallSearch").rows;
        for (CustomCheckBox checkBox : new CustomCheckBox[]{playlistTabEnabledCheckBox, albumTabEnabledCheckBox,
                artistTabEnabledCheckBox, radioTabEnabledCheckBox, mvTabEnabledCheckBox, userTabEnabledCheckBox})
            addSettingRow(musicHall, new CustomPanel(), checkBox);

        CustomBox player = addCard(page, "settingsPlayerButtons").rows;
        addSettingRow(player, showSheetButtonPanel, showSheetButtonCheckBox);
        addSettingRow(player, showFobButtonPanel, showFobButtonCheckBox);

        CustomBox cover = addCard(page, "settingsCoverEffects").rows;
        addSettingRow(cover, albumCoverJellyPanel, albumCoverJellyCheckBox);
        addSettingRow(cover, albumCoverTiltPanel, albumCoverTiltCheckBox);
        CustomBox background = addCard(page, "settingsBackground").rows;
        DialogButton editBackground = new DialogButton(I18n.getText("bgEdit"), textColor);
        editBackground.addActionListener(e -> new BackgroundEffectDialog(f).showDialog());
        addSettingRow(background, new CustomPanel(), label("bgSceneStyle", textColor), editBackground);

        CustomBox lyricList = addCard(lyricsPage, "settingsLyricList").rows;
        addDescribedComboRow(lyricList, lyricListStylePanel, "settingsLyricListStyleHelp",
                lyricListStyleLabel, lyricListStyleComboBox, LyricListStyle.getNames());
        addSettingRow(lyricList, lyricAlignmentPanel, lyricAlignmentLabel, lyricAlignmentOptions);
        addDescribedSettingRow(addCard(lyricsPage, "settingsDesktopLyrics").rows, lockDesktopLyricPanel,
                "settingsLockDesktopLyricHelp", lockDesktopLyricCheckBox);
    }

    // 下载音质、任务数量及歌词下载选项
    private void initDownloadView(SettingsPage page) {
        CustomBox quality = addCard(page, "settingsMediaQuality").rows;
        addComboRow(quality, audioDownQualityPanel, audioDownQualityLabel, audioDownQualityComboBox, AudioQuality.NAMES);
        addComboRow(quality, videoDownQualityPanel, videoDownQualityLabel, videoDownQualityComboBox, VideoQuality.NAMES);
        maxConcurrentTaskCountTextField.setDocumentFilter(new LimitedDocumentFilter(1, maxConcurrentTaskCountLimit));
        addSettingRow(addCard(page, "settingsDownloadTasks").rows, maxConcurrentTaskCountPanel,
                maxConcurrentTaskCountLabel, maxConcurrentTaskCountTextField);
        CustomBox lyrics = addCard(page, "settingsDownloadLyrics").rows;
        addSettingRow(lyrics, autoDownloadLyricPanel, autoDownloadLyricCheckBox);
        addDescribedSettingRow(lyrics, verbatimTimelinePanel, "settingsVerbatimTimelineHelp", verbatimTimelineCheckBox);
    }

    // 缓存配置、实际占用和播放列表备份依次排列
    private void initStorageView(SettingsPage page) {
        CustomBox network = addCard(page, "settingsMediaNetwork").rows;
        addDescribedSettingRow(network, new CustomPanel(), "settingsNetworkRetriesHelp",
                label("settingsNetworkRetries", textColor), networkRetries);
        addDescribedSettingRow(network, new CustomPanel(), "settingsNetworkTimeoutHelp",
                label("settingsNetworkTimeout", textColor), networkTimeout);
        addDescribedSettingRow(network, new CustomPanel(), "settingsNetworkProxyHelp",
                label("settingsNetworkProxy", textColor), networkProxy);
        CustomBox cache = addCard(page, "settingsMediaCache").rows;
        addDescribedSettingRow(cache, new CustomPanel(), "settingsMediaDiskCacheHelp", mediaDiskCache);
        addDirectoryRow(cache, cachePanel, cacheLabel, cachePathTextField);
        maxCacheSizeTextField.setDocumentFilter(new LimitedDocumentFilter(0, maxCacheSizeLimit));
        addDescribedSettingRow(cache, maxCacheSizePanel, "settingsMaxCacheSizeHelp", maxCacheSizeLabel, maxCacheSizeTextField);
        CustomBox downloads = addCard(page, "settingsDownloadDirectories").rows;
        addDirectoryRow(downloads, musicDownPanel, musicDownLabel, musicDownPathTextField);
        addDirectoryRow(downloads, mvDownPanel, mvDownLabel, mvDownPathTextField);

        cacheDetails = new CacheDetailsCard(this, addCard(page, "settingsCacheDetails"), cachePathTextField,
                textColor, secondaryTextColor, f::requestCacheClear);
        new LibraryBackupCard(this, page, textColor, data -> {
            f.putLocalMusicList(data);
            f.putCollectedItemList(data);
        }, data -> {
            f.loadLocalMusicList(data);
            f.loadCollectedMusicList(data);
        });
    }

    // 引擎信息、缓冲、音频路由和播放错误共用高级页的分组与锚点
    private void initEngineView(SettingsPage page) {
        playbackDiagnostics = new PlaybackDiagnosticsView(textColor, f::getSessionForDiagnostics);
        CustomBox engine = addCard(page, "diagnosticsEngine").rows;
        addSettingRow(engine, new CustomPanel(), label("audioDetailsEngineName", textColor), playbackDiagnostics.engineVersion);
        addSettingRow(engine, new CustomPanel(), label("diagnosticsPluginCheck", textColor), playbackDiagnostics.scanPlugins);
        addDiagnosticReport(engine, playbackDiagnostics.pluginsScroll);
        addSettingRow(engine, new CustomPanel(), label("diagnosticsCurrentPipeline", textColor), playbackDiagnostics.pipelineState);
        addDiagnosticReport(engine, playbackDiagnostics.pipelineScroll);

        CustomBox buffering = addCard(page, "diagnosticsBufferingSettings").rows;
        addDescribedSettingRow(buffering, new CustomPanel(), "settingsNetworkBufferHelp",
                label("settingsNetworkBuffer", textColor), networkBuffer);
        addDescribedSettingRow(buffering, new CustomPanel(), "settingsBufferSecondsHelp",
                label("settingsBufferSeconds", textColor), networkBufferSeconds);

        CustomBox pipeline = addCard(page, "diagnosticsAudioPipeline").rows;
        addSettingRow(pipeline, new CustomPanel(), label("diagnosticsEffectsState", textColor));
        addDiagnosticReport(pipeline, playbackDiagnostics.effectsScroll);

        CustomBox diagnostics = addCard(page, "diagnosticsTitle").rows;
        addSettingRow(diagnostics, new CustomPanel(), label("diagnosticsRecentLog", textColor), playbackDiagnostics.copyLog);
        addDiagnosticReport(diagnostics, playbackDiagnostics.logScroll);
    }

    private void addDiagnosticReport(CustomBox box, CustomScrollPane report) {
        report.setMaximumSize(new Dimension(Integer.MAX_VALUE, report.getPreferredSize().height));
        box.add(report);
    }

    // 播放音质与控制
    private void initPlaybackView(SettingsPage page) {
        CustomBox quality = addCard(page, "settingsPlaybackQuality").rows;
        addComboRow(quality, audioPlayQualityPanel, audioPlayQualityLabel, audioPlayQualityComboBox, AudioQuality.NAMES);
        addDescribedSettingRow(quality, new CustomPanel(), "settingsPreferLosslessHelp", preferLossless);
        addComboRow(quality, videoPlayQualityPanel, videoPlayQualityLabel, videoPlayQualityComboBox, VideoQuality.NAMES);
        CustomBox controls = addCard(page, "settingsPlaybackControls").rows;
        addSettingRow(controls, videoOnlyPanel, videoOnlyCheckBox);

        addComboRow(controls, fobPanel, fobLabel, fobComboBox, seekIntervals());

        CustomBox transition = addCard(page, "settingsTrackTransition").rows;
        addDescribedSettingRow(transition, new CustomPanel(), "settingsTransitionModeHelp", label("settingsTransitionMode", textColor), transitionMode);
        addSettingRow(transition, new CustomPanel(), label("settingsCrossfadeDuration", textColor), crossfadeSeconds);
        crossfadeSeconds.setEnabled(false);
        transitionMode.addChangeListener(e -> crossfadeSeconds.setEnabled(
                transitionMode.getSelectedIndex() == PlaybackPreferences.Transition.CROSSFADE.ordinal()));
        addDescribedSettingRow(transition, new CustomPanel(), "settingsPreloadTrackHelp", preloadTrack);
        addSettingRow(controls, new CustomPanel(), smoothPause);
        addSettingRow(controls, new CustomPanel(), fadeStop);
        addDescribedSettingRow(controls, new CustomPanel(), "settingsReplayGainHelp", replayGain);
        addSettingRow(controls, new CustomPanel(), keepEffects);
        CustomBox restore = addCard(page, "settingsPlaybackRestore").rows;
        addSettingRow(restore, new CustomPanel(), rememberPosition);
        addDescribedSettingRow(restore, new CustomPanel(), "settingsAutoResumeHelp", autoResume);
    }

    // 固定左栏宽度，导航列表可独立滚动
    private CustomPanel createSidebar() {
        RoundedCard sidebar = new RoundedCard(0.06f, false,
                new BorderLayout(0, ScaleUtil.scale(16)));
        sidebar.setPreferredSize(new Dimension(SIDEBAR_WIDTH, 0));
        sidebar.setBorder(new HDEmptyBorder(16, 14, 14, 14));
        CustomBox header = CustomBox.createVerticalBox();
        CustomLabel heading = label("settingTitle", textColor);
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
        settingsSearchField.getAccessibleContext().setAccessibleName(I18n.getText("settingsSearch"));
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
        playbackDiagnostics.setActive(page == enginePage);
        for (SettingsPage item : pages) item.button.setSelected(item == page);
        titleLabel.setText(page.button.getText());
        setTitle(I18n.getText("settingTitle") + " · " + titleLabel.getText());
        anchorUnderline.select(null);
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
            titleLabel.setText(I18n.getText("settingsSearch"));
            anchorUnderline.select(null);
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
    private void addComboRow(CustomBox contentBox, CustomPanel panel, CustomLabel label,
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
        comboBox.setUI(new StringComboBoxUI(comboBox, f));
        for (String choice : choices) comboBox.addItem(choice);
    }

    // 添加一行文件夹设置项
    private void addDirectoryRow(CustomBox contentBox, CustomPanel panel, CustomLabel label, CustomTextField field) {
        DialogButton changeButton = new DialogButton(I18n.getText("change"), textColor);
        changeButton.addActionListener(e -> {
            File dir = PathChooser.openDirectory(this, I18n.getText("chooseFolder"), new File(field.getText()));
            if (dir != null) field.setText(dir.getAbsolutePath());
        });

        DialogButton openButton = new DialogButton(I18n.getText("dialogOpen"), textColor);
        openButton.addActionListener(e -> {
            File dir = new File(field.getText());
            if (dir.exists()) DesktopUtil.open(dir);
            else new TipDialog(f, I18n.getText("catalogNotFoundMsg"), true).showDialog();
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
        if (cacheDetails != null) cacheDetails.cancel();
        super.dispose();
    }

    // 按标签页的显示顺序加载设置
    private void initSettings() {
        // 常规
        autoUpdateCheckBox.setSelected(f.autoUpdate);
        langOptions.setSelectedIndex(I18n.getConfiguredLanguageIndex());
        closeOptions.setSelectedIndex(f.currCloseWindowOption);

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
        lockDesktopLyricCheckBox.setSelected(f.desktopLyricLocked);
        lyricListStyleComboBox.setSelectedIndex(f.getLyricListStyle().ordinal());
        lyricAlignmentOptions.setSelectedIndex(LyricAlignment.lyricAlignmentIndex);

        // 下载与缓存
        autoDownloadLyricCheckBox.setSelected(f.autoDownloadLyric);
        verbatimTimelineCheckBox.setSelected(f.verbatimTimeline);
        audioDownQualityComboBox.setSelectedIndex(AudioQuality.downQuality);
        videoDownQualityComboBox.setSelectedIndex(VideoQuality.downQuality);
        musicDownPathTextField.setText(new File(SimplePath.downloadMusicPath).getAbsolutePath());
        mvDownPathTextField.setText(new File(SimplePath.downloadMvPath).getAbsolutePath());
        cachePathTextField.setText(new File(SimplePath.cachePath).getAbsolutePath());
        maxCacheSizeTextField.setText(String.valueOf(f.maxCacheSize));
        MediaNetworkSettings network = f.getMediaNetworkSettings();
        networkRetries.setValue(network.retries);
        networkTimeout.setValue(network.timeout);
        networkBuffer.setValue(network.bufferMiB);
        networkBufferSeconds.setValue(network.bufferSeconds);
        networkProxy.setText(network.proxy);
        mediaDiskCache.setSelected(network.diskCache);
        preferLossless.setSelected(network.preferLossless);
        maxConcurrentTaskCountTextField.setText(String.valueOf(GlobalExecutors.downloadExecutor.getCorePoolSize()));

        // 播放与历史
        audioPlayQualityComboBox.setSelectedIndex(AudioQuality.playQuality);
        videoPlayQualityComboBox.setSelectedIndex(VideoQuality.playQuality);
        videoOnlyCheckBox.setSelected(f.videoOnly);
        PlaybackPreferences playback = f.getPlaybackPreferences();
        transitionMode.setSelectedIndex(playback.transition.ordinal());
        crossfadeSeconds.setValue(playback.fadeSeconds);
        crossfadeSeconds.setEnabled(playback.transition == PlaybackPreferences.Transition.CROSSFADE);
        preloadTrack.setSelected(playback.preload);
        smoothPause.setSelected(playback.smoothPause);
        fadeStop.setSelected(playback.fadeStop);
        rememberPosition.setSelected(playback.rememberPosition);
        autoResume.setSelected(playback.autoResume);
        keepEffects.setSelected(playback.keepEffects);
        replayGain.setSelected(f.getAudioEffects().enabled(AudioEffectSettings.Parameter.REPLAY_GAIN));
        fobComboBox.setSelectedIndex(Math.max(0, Math.min(fobComboBox.getItemCount() - 1, f.forwardOrBackwardTime / 5 - 1)));
        maxHistoryCountTextField.setText(String.valueOf(f.maxHistoryCount));
        maxSearchHistoryCountTextField.setText(String.valueOf(f.maxSearchHistoryCount));

    }

    private boolean applySettings() {
        AudioOutputSettings output;
        try {
            crossfadeSeconds.commitEdit();
            output = audioOutput.snapshot();
            networkRetries.commitEdit();
            networkTimeout.commitEdit();
            networkBuffer.commitEdit();
            networkBufferSeconds.commitEdit();
        } catch (java.text.ParseException failure) {
            new TipDialog(f, I18n.getText("settingsAudioInvalidValue")).showDialog();
            return false;
        }
        if (!MediaNetworkSettings.validProxy(networkProxy.getText()))
            return showInvalidSetting("settingsNetworkInvalidProxy", networkProxy);
        if (output.mode != AudioOutputSettings.Mode.EXCLUSIVE && !AudioDevices.supportsFormat(output)) {
            new TipDialog(f, I18n.getText("settingsAudioFormatUnsupported")).showDialog();
            return false;
        }
        SettingsDraft draft = new SettingsDraft(musicDownPathTextField.getText(), mvDownPathTextField.getText(),
                cachePathTextField.getText(), maxCacheSizeTextField.getText(), maxConcurrentTaskCountTextField.getText(),
                maxHistoryCountTextField.getText(), maxSearchHistoryCountTextField.getText(),
                new MediaNetworkSettings(networkRetries.intValue(), networkTimeout.intValue(),
                        networkBuffer.intValue(), networkBufferSeconds.intValue(), networkProxy.getText(),
                        mediaDiskCache.isSelected(), preferLossless.isSelected()),
                new PlaybackPreferences(PlaybackPreferences.Transition.values()[transitionMode.getSelectedIndex()],
                        crossfadeSeconds.intValue(), preloadTrack.isSelected(), smoothPause.isSelected(), fadeStop.isSelected(),
                        rememberPosition.isSelected(), autoResume.isSelected(), keepEffects.isSelected()), output);
        if (!draft.music.isDirectory()) return showInvalidSetting("invalidMusicDown", musicDownPathTextField);
        if (!draft.video.isDirectory()) return showInvalidSetting("invalidMvDown", mvDownPathTextField);
        if (!draft.cache.isDirectory()) return showInvalidSetting("invalidCache", cachePathTextField);
        if (draft.cacheMiB < 0) return showInvalidSetting("invalidMaxCacheSize", maxCacheSizeTextField);
        if (draft.downloads < 0)
            return showInvalidSetting("invalidConcurrentTaskCount", maxConcurrentTaskCountTextField);
        if (draft.history < 0) return showInvalidSetting("invalidHistoryCount", maxHistoryCountTextField);
        if (draft.searches < 0) return showInvalidSetting("invalidSearchHistoryCount", maxSearchHistoryCountTextField);
        applyValidatedSettings(draft);
        return true;
    }

    private void applyValidatedSettings(SettingsDraft draft) {
        // 常规
        f.autoUpdate = autoUpdateCheckBox.isSelected();
        f.currCloseWindowOption = closeOptions.getSelectedIndex();

        // 外观
        f.windowSize = windowSizeComboBox.getSelectedIndex();
        f.windowWidth = WindowSize.DIMENSIONS[f.windowSize][0];
        f.windowHeight = WindowSize.DIMENSIONS[f.windowSize][1];
        f.x = f.y = 0x3f3f3f3f;
        if (f.windowState != WindowState.MAXIMIZED) f.setSize(f.windowWidth, f.windowHeight);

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
        f.desktopLyricLocked = lockDesktopLyricCheckBox.isSelected();
        f.updateDesktopLyricLocking();
        LyricAlignment.lyricAlignmentIndex = lyricAlignmentOptions.getSelectedIndex();
        f.setLyricListStyle(LyricListStyle.values()[lyricListStyleComboBox.getSelectedIndex()]);

        // 下载与缓存
        f.autoDownloadLyric = autoDownloadLyricCheckBox.isSelected();
        f.verbatimTimeline = verbatimTimelineCheckBox.isSelected();
        AudioQuality.downQuality = audioDownQualityComboBox.getSelectedIndex();
        VideoQuality.downQuality = videoDownQualityComboBox.getSelectedIndex();
        SimplePath.downloadMusicPath = draft.music.getAbsolutePath();
        SimplePath.downloadMvPath = draft.video.getAbsolutePath();
        long cacheLimit = draft.cacheMiB;
        boolean cacheChanged = f.maxCacheSize != cacheLimit || !new File(SimplePath.cachePath).getAbsoluteFile().equals(draft.cache.getAbsoluteFile());
        SimplePath.cachePath = draft.cache.getAbsolutePath();
        FileUtil.mkDir(SimplePath.getImageCacheDirectory());
        f.maxCacheSize = cacheLimit;
        if (cacheChanged) f.applyMediaCacheLimit();
        GlobalExecutors.configureDownloads(draft.downloads);

        // 播放与历史
        AudioQuality.playQuality = audioPlayQualityComboBox.getSelectedIndex();
        f.setMediaNetworkSettings(draft.network);
        VideoQuality.playQuality = videoPlayQualityComboBox.getSelectedIndex();
        f.videoOnly = videoOnlyCheckBox.isSelected();
        f.setPlaybackPreferences(draft.playback);
        f.getAudioEffects().set(AudioEffectSettings.Parameter.REPLAY_GAIN, replayGain.isSelected() ? 1 : 0);
        f.applyAudioEffects();
        f.setAudioOutputSettings(draft.output);
        f.forwardOrBackwardTime = (fobComboBox.getSelectedIndex() + 1) * 5;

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
        f.applyAppearance(langOptions.getSelectedIndex(), fontOptions.getSelectedIndex(), this);
    }

    private String[] seekIntervals() {
        String[] seconds = new String[12];
        for (int i = 0; i < seconds.length; i++) seconds[i] = ((i + 1) * 5) + I18n.getText("seconds");
        return seconds;
    }

    // 带百分比或单位的组合文案需要重新生成，索引保持不变
    private void refreshChoices(CustomComboBox<String> box, String[] values) {
        int selected = box.getSelectedIndex();
        box.setModel(new DefaultComboBoxModel<>(values));
        box.setSelectedIndex(selected);
    }

    public void refreshAppearance(boolean languageChanged) {
        if (languageChanged) {
            refreshChoices(windowSizeComboBox, WindowSize.NAMES);
            refreshChoices(fobComboBox, seekIntervals());
            audioOutput.refresh();
            noResultsLabel.setText(I18n.getText("settingsNoResults"));
            settingsSearchField.getAccessibleContext().setAccessibleName(I18n.getText("settingsSearch"));
            closeButton.getAccessibleContext().setAccessibleName(I18n.getText("settingsClose"));
        }
        for (SettingsPage page : pages) {
            for (SettingsCard card : page.cards) {
                card.anchor.setFont(Fonts.NAVIGATION);
                card.anchor.setText(I18n.localize(card.title));
            }
        }
        if (languageChanged && !settingsSearchField.getText().trim().isEmpty()) filterSettings();
        setTitle(I18n.getText("settingTitle") + " · " + titleLabel.getText());
        revalidate();
        repaint();
        SwingUtilities.invokeLater(anchors::updateActiveAnchor);
    }

    // 提示不合法的值，并滚动到对应的设置卡片
    private boolean showInvalidSetting(String textKey, CustomTextField field) {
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
