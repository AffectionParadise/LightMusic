package net.doge.ui.widget.dialog;

import com.alibaba.fastjson2.JSONObject;
import net.doge.constant.core.async.GlobalExecutors;
import net.doge.constant.core.lang.I18n;
import net.doge.constant.core.media.AudioQuality;
import net.doge.constant.core.media.VideoQuality;
import net.doge.constant.core.os.SimplePath;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.IconSizes;
import net.doge.constant.core.ui.image.BackgroundEffectConstants;
import net.doge.constant.core.ui.lyric.LyricAlignment;
import net.doge.constant.core.ui.lyric.LyricListStyle;
import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.constant.core.ui.window.CloseWindowOptions;
import net.doge.constant.core.ui.window.WindowSize;
import net.doge.constant.core.ui.window.WindowState;
import net.doge.entity.core.player.PlaybackPreferences;
import net.doge.entity.core.player.gstreamer.AudioDevices;
import net.doge.entity.core.player.gstreamer.AudioEffectSettings;
import net.doge.entity.core.player.gstreamer.AudioOutputSettings;
import net.doge.entity.core.player.gstreamer.MediaNetworkSettings;
import net.doge.entity.core.ui.UIStyle;
import net.doge.ui.MainFrame;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.core.layout.KeywordFlowLayout;
import net.doge.ui.core.layout.SettingControlColumn;
import net.doge.ui.core.layout.SettingRowLayout;
import net.doge.ui.widget.base.SlidingUnderline;
import net.doge.ui.widget.base.TextSelectionStyle;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.button.NavigationButton;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.ui.StringComboBoxUI;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.*;
import net.doge.ui.widget.pathchooser.PathChooser;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.spinner.CustomSpinner;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.textfield.filter.LimitedDocumentFilter;
import net.doge.util.core.StringUtil;
import net.doge.util.core.collection.ListUtil;
import net.doge.util.core.img.ImageUtil;
import net.doge.util.core.io.FileUtil;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.core.os.DesktopUtil;
import net.doge.util.core.os.KeyUtil;
import net.doge.util.core.text.HtmlUtil;
import net.doge.util.lmdata.manager.LMIconManager;
import net.doge.util.ui.ColorUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * @author Doge
 * @description 设置对话框
 * @date 2020/12/15
 */
public class SettingDialog extends AbstractTitledDialog {
    private final SettingControlColumn comboColumn = new SettingControlColumn();
    private final SettingControlColumn fieldColumn = new SettingControlColumn();
    private final SettingControlColumn spinnerColumn = new SettingControlColumn();
    private static final int[] OUTPUT_RATES = {0, 44100, 48000, 88200, 96000, 176400, 192000};
    private static final int[] OUTPUT_BITS = {0, 16, 24, 32};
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
    private final CustomComboBox<String> outputDevice = new CustomComboBox<>();
    private final SegmentedControl outputMode = new SegmentedControl(I18n.getText("settingsAudioAutoShort"),
            I18n.getText("settingsAudioWasapi"), I18n.getText("settingsAudioExclusive"));
    private final CustomComboBox<String> outputRate = new CustomComboBox<>();
    private final SegmentedControl outputBits = new SegmentedControl(outputChoices(OUTPUT_BITS, " bit", "settingsAudioAutoShort"));
    private final CustomSpinner resampleQuality = new CustomSpinner(4, 0, 10, 1);
    private final CustomSpinner networkRetries = new CustomSpinner(2, 0, 5, 1);
    private final CustomSpinner networkTimeout = new CustomSpinner(15, 3, 120, 1);
    private final CustomSpinner networkBuffer = new CustomSpinner(4, 1, 64, 1);
    private final CustomSpinner networkBufferSeconds = new CustomSpinner(0, 0, 30, 1);
    private final CustomTextField networkProxy = new CustomTextField(20);
    private final CustomCheckBox mediaDiskCache = new CustomCheckBox(I18n.getText("settingsMediaDiskCache"));
    private final CustomCheckBox preferLossless = new CustomCheckBox(I18n.getText("settingsPreferLossless"));
    private final CustomCheckBox lowLatency = new CustomCheckBox(I18n.getText("settingsAudioLowLatency"));
    private final CustomCheckBox bypassEffects = new CustomCheckBox(I18n.getText("settingsAudioBypass"));
    private List<AudioDevices.Device> audioDevices = java.util.Collections.emptyList();
    private boolean offeredWasapi;
    private static final long ANCHOR_SCROLL_DURATION_NANOS = 300_000_000L;
    private static final long CARD_EMPHASIS_RISE_NANOS = 90_000_000L;
    private static final long CARD_EMPHASIS_HOLD_NANOS = 180_000_000L;
    private static final long CARD_EMPHASIS_FADE_NANOS = 530_000_000L;
    private final UIStyle style = UIStyleStorage.currUIStyle;
    private final Color textColor = style.getTextColor();
    private final Color iconColor = style.getIconColor();
    private final Color secondaryTextColor = ColorUtil.deriveAlpha(textColor, 0.8f);
    private final int WIDTH = ScaleUtil.scale(920);
    private final int HEIGHT = ScaleUtil.scale(670);
    private final int SIDEBAR_WIDTH = ScaleUtil.scale(208);
    // 目录不存在提示
    private final String CATALOG_NOT_FOUND_MSG = I18n.getText("catalogNotFoundMsg");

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
    private final Timer anchorScrollTimer = new Timer(15, e -> updateAnchorScroll());
    private final Timer cardEmphasisTimer = new Timer(15, e -> updateCardEmphasis());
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
    private SettingsCard cacheDetailsCard;
    private SettingsPage currentPage;
    private SettingsCard scrollTarget;
    private long anchorScrollStart;
    private int anchorStartY;
    private int anchorScrollY;
    private SettingsCard emphasizedCard;
    private long cardEmphasisStart;
    private final CustomLabel cacheTotalValue = new CustomLabel();
    private final CustomLabel cacheImagesValue = new CustomLabel();
    private final CustomLabel cacheOtherValue = new CustomLabel();
    private final CustomLabel cacheScanStatus = new CustomLabel();
    private SwingWorker<CacheUsage, Void> cacheScan;
    private String measuredCachePath;
    private boolean cacheClearing;

    // 常规
    private final CustomPanel autoUpdatePanel = new CustomPanel();
    private final CustomCheckBox autoUpdateCheckBox = new CustomCheckBox(I18n.getText("autoUpdate"));
    private final CustomPanel langPanel = new CustomPanel();
    private final CustomLabel langLabel = new CustomLabel(I18n.getText("lang"));
    private final SegmentedControl langOptions = new SegmentedControl(I18n.getLanguageNames());
    private final CustomPanel closeOptionPanel = new CustomPanel();
    private final CustomLabel closeOptionLabel = new CustomLabel(I18n.getText("closeOption"));
    private final SegmentedControl closeOptions = new SegmentedControl(CloseWindowOptions.NAMES);
    private final CustomPanel backupPanel = new CustomPanel();
    private final CustomLabel backupLabel = new CustomLabel(I18n.getText("backupAndRestore"));

    // 外观
    private final CustomPanel fontPanel = new CustomPanel();
    private final CustomLabel fontLabel = new CustomLabel(I18n.getText("font"));
    private final SegmentedControl fontOptions = new SegmentedControl(Fonts.NAMES);
    private final CustomPanel windowSizePanel = new CustomPanel();
    private final CustomLabel windowSizeLabel = new CustomLabel(I18n.getText("windowSize"));
    private final CustomComboBox<String> windowSizeComboBox = new CustomComboBox<>();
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
    private final CustomPanel gsFactorPanel = new CustomPanel();
    private final CustomLabel gsFactorLabel = new CustomLabel(I18n.getText("gsFactor"));
    private final CustomComboBox<String> gsFactorComboBox = new CustomComboBox<>();
    private final CustomPanel darkerFactorPanel = new CustomPanel();
    private final CustomLabel darkerFactorLabel = new CustomLabel(I18n.getText("darkerFactor"));
    private final CustomComboBox<String> darkerFactorComboBox = new CustomComboBox<>();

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
    private final int maxCacheSizeLimit = 4096;
    private final CustomPanel maxCacheSizePanel = new CustomPanel();
    private final CustomLabel maxCacheSizeLabel = new CustomLabel(String.format(I18n.getText("maxCacheSize"), maxCacheSizeLimit));
    private final CustomTextField maxCacheSizeTextField = new CustomTextField(10);
    private final int maxConcurrentTaskCountLimit = 3;
    private final CustomPanel maxConcurrentTaskCountPanel = new CustomPanel();
    private final CustomLabel maxConcurrentTaskCountLabel = new CustomLabel(String.format(I18n.getText("maxConcurrentTaskCount"), maxConcurrentTaskCountLimit));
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
    private final int maxHistoryCountLimit = 500;
    private final CustomPanel maxHistoryCountPanel = new CustomPanel();
    private final CustomLabel maxHistoryCountLabel = new CustomLabel(String.format(I18n.getText("maxHistoryCount"), maxHistoryCountLimit));
    private final CustomTextField maxHistoryCountTextField = new CustomTextField(10);
    private final int maxSearchHistoryLimit = 100;
    private final CustomPanel maxSearchHistoryCountPanel = new CustomPanel();
    private final CustomLabel maxSearchHistoryCountLabel = new CustomLabel(String.format(I18n.getText("maxSearchHistoryCount"), maxSearchHistoryLimit));
    private final CustomTextField maxSearchHistoryCountTextField = new CustomTextField(10);

    // 快捷键
    private final List<Integer> playOrPauseKeys = new ArrayList<>();
    private final List<Integer> playLastKeys = new ArrayList<>();
    private final List<Integer> playNextKeys = new ArrayList<>();
    private final List<Integer> backwardKeys = new ArrayList<>();
    private final List<Integer> forwardKeys = new ArrayList<>();
    private final List<Integer> videoFullScreenKeys = new ArrayList<>();
    private final List<Integer> currKeys = new ArrayList<>();
    private final CustomPanel keyPanel = new CustomPanel();
    private final CustomCheckBox enableKeyCheckBox = new CustomCheckBox(I18n.getText("key"));
    private final CustomPanel playOrPausePanel = new CustomPanel();
    private final CustomLabel playOrPauseLabel = new CustomLabel(I18n.getText("playOrPause"));
    private final CustomTextField playOrPauseTextField = new CustomTextField(10);
    private final CustomPanel playLastPanel = new CustomPanel();
    private final CustomLabel playLastLabel = new CustomLabel(I18n.getText("playLast"));
    private final CustomTextField playLastTextField = new CustomTextField(10);
    private final CustomPanel playNextPanel = new CustomPanel();
    private final CustomLabel playNextLabel = new CustomLabel(I18n.getText("playNext"));
    private final CustomTextField playNextTextField = new CustomTextField(10);
    private final CustomPanel backwardPanel = new CustomPanel();
    private final CustomLabel backwardLabel = new CustomLabel(I18n.getText("backward"));
    private final CustomTextField backwardTextField = new CustomTextField(10);
    private final CustomPanel forwardPanel = new CustomPanel();
    private final CustomLabel forwardLabel = new CustomLabel(I18n.getText("forward"));
    private final CustomTextField forwardTextField = new CustomTextField(10);
    private final CustomPanel videoFullScreenPanel = new CustomPanel();
    private final CustomLabel videoFullScreenLabel = new CustomLabel(I18n.getText("videoFullScreen"));
    private final CustomTextField videoFullScreenTextField = new CustomTextField(10);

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

        f.currDialogs.add(this);
        Timer watchDevices = new Timer(1000, e -> {
            if (audioDevices != AudioDevices.getDevices() || offeredWasapi != AudioDevices.supportsWasapi())
                refreshAudioDeviceOptions(selectedAudioDevice(), selectedOutputMode());
        });
        watchDevices.start();
        try {
            setVisible(true);
        } finally {
            watchDevices.stop();
            playbackDiagnostics.setActive(false);
        }
    }

    private void initView() {
        CustomBox interfaceGroup = addNavigationGroup("settingsGroupInterface");
        initAppearanceView(addPage(interfaceGroup, "appearance", "title.style"),
                addPage(interfaceGroup, "settingsLyrics", "control.lyricStyle"));
        CustomBox musicGroup = addNavigationGroup("settingsGroupMusic");
        initPlaybackView(addPage(musicGroup, "settingsPlayback", "control.play"));
        initAudioOutputView(addPage(musicGroup, "settingsAudioOutput", "control.sound"));
        initDownloadView(addPage(musicGroup, "settingsDownloads", "control.download"));
        CustomBox applicationGroup = addNavigationGroup("settingsGroupApplication");
        initGeneralView(addPage(applicationGroup, "generalTab", "menu.settings"));
        initStorageView(addPage(applicationGroup, "settingsNetworkCache", "menu.folder"));
        CustomBox advancedGroup = addNavigationGroup("settingsGroupAdvanced");
        enginePage = addPage(advancedGroup, "settingsPlaybackEngine", "control.equalizer");
        initEngineView(enginePage);
        initHotKeyView(addPage(advancedGroup, "hotkey", "tab.playQueue"));

        configureScrollPane(settingsScrollPane);
        settingsScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        settingsScrollPane.getViewport().addChangeListener(e -> updateActiveAnchor());
        settingsScrollPane.addMouseWheelListener(e -> {
            if (scrollTarget == null) return;
            stopAnchorScroll();
            updateActiveAnchor();
        });
        settingsScrollPane.getVerticalScrollBar().addAdjustmentListener(e -> {
            if (scrollTarget == null || e.getValue() == anchorScrollY) return;
            stopAnchorScroll();
            SwingUtilities.invokeLater(this::updateActiveAnchor);
        });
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

    // 备份与恢复沿用现有播放列表文件格式
    private void initBackupView(SettingsPage page) {
        CustomBox backup = addCard(page, "settingsBackupRestore").rows;
        String jsonFile = I18n.getText("jsonFile");
        DialogButton backupListButton = new DialogButton(I18n.getText("backup"), textColor);
        backupListButton.addActionListener(e -> {
            File output = PathChooser.saveFile(this, I18n.getText("saveFile"), jsonFile, "json");
            if (output == null) return;
            JSONObject config = new JSONObject();
            f.putLocalMusicList(config);
            f.putCollectedItemList(config);
            GlobalExecutors.requestExecutor.execute(() -> {
                String result = JsonUtil.toFile(config, output) ? "backupSuccess" : "backupFailed";
                SwingUtilities.invokeLater(() -> new TipDialog(f, I18n.getText(result), true).showDialog());
            });
        });
        DialogButton restoreListButton = new DialogButton(I18n.getText("restore"), textColor);
        restoreListButton.addActionListener(e -> {
            File input = PathChooser.openFile(this, I18n.getText("chooseFile"), jsonFile, "json");
            if (input == null) return;
            GlobalExecutors.requestExecutor.execute(() -> {
                JSONObject config = JsonUtil.read(input);
                SwingUtilities.invokeLater(() -> {
                    if (config == null) {
                        new TipDialog(f, I18n.getText("restoreFailed"), true).showDialog();
                        return;
                    }
                    f.loadLocalMusicList(config);
                    f.loadCollectedMusicList(config);
                    new TipDialog(f, I18n.getText("restoreSuccess"), true).showDialog();
                });
            });
        });
        backupLabel.setText(HtmlUtil.renderFontFallback(I18n.getText("settingsBackupDescription")));
        addSettingRow(backup, backupPanel, backupLabel);
        addSettingRow(backup, new CustomPanel(), backupListButton, restoreListButton);
    }

    // 将界面、动态效果和歌词设置拆分成可独立浏览的分组
    private void initAppearanceView(SettingsPage page, SettingsPage lyricsPage) {
        CustomBox window = addCard(page, "settingsWindowAndText").rows;
        addSettingRow(window, fontPanel, fontLabel, fontOptions);
        addComboRow(window, windowSizePanel, windowSizeLabel, windowSizeComboBox, WindowSize.NAMES);

        CustomBox sidebar = addCard(page, "settingsNavigation").rows;
        addSettingRow(sidebar, showTabTextPanel, showTabTextCheckBox);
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
        addComboRow(background, gsFactorPanel, gsFactorLabel, gsFactorComboBox, BackgroundEffectConstants.GAUSSIAN_FACTOR_NAME);
        addComboRow(background, darkerFactorPanel, darkerFactorLabel, darkerFactorComboBox, BackgroundEffectConstants.DARKER_FACTOR_NAME);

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

        cacheDetailsCard = addCard(page, "settingsCacheDetails");
        CustomBox summary = cacheDetailsCard.rows;
        addSettingRow(summary, new CustomPanel(), label("settingsCacheTotal", textColor), cacheTotalValue);
        addSettingRow(summary, new CustomPanel(), label("settingsCacheImages", textColor), cacheImagesValue);
        addSettingRow(summary, new CustomPanel(), label("settingsCacheOther", textColor), cacheOtherValue);
        DialogButton refresh = new DialogButton(I18n.getText("refreshTip"), textColor);
        refresh.addActionListener(e -> refreshCacheDetails());
        DialogButton clear = new DialogButton(I18n.getText("settingsClearCache"), textColor);
        clear.addActionListener(e -> {
            boolean started = f.requestCacheClear(() -> {
                if (!isDisplayable()) return;
                cacheClearing = false;
                clear.setEnabled(true);
                refresh.setEnabled(true);
                refreshCacheDetails();
            });
            if (!started) return;
            cacheClearing = true;
            if (cacheScan != null) cacheScan.cancel(true);
            clear.setEnabled(false);
            refresh.setEnabled(false);
            cacheScanStatus.setText(I18n.getText("settingsCacheClearing"));
        });
        addSettingRow(summary, new CustomPanel(), cacheScanStatus, refresh, clear);
        cacheScanStatus.setForeground(secondaryTextColor);
        initBackupView(page);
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

        String[] seconds = new String[12];
        for (int i = 0; i < seconds.length; i++) seconds[i] = ((i + 1) * 5) + I18n.getText("seconds");
        addComboRow(controls, fobPanel, fobLabel, fobComboBox, seconds);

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

    private void initAudioOutputView(SettingsPage page) {
        CustomBox device = addCard(page, "settingsAudioDevice").rows;
        addDescribedComboRow(device, new CustomPanel(), "settingsAudioDeviceHelp", label("settingsAudioDevice", textColor), outputDevice);
        addDescribedSettingRow(device, new CustomPanel(), "settingsAudioExclusiveHint", label("settingsAudioMode", textColor), outputMode);
        addDescribedSettingRow(device, new CustomPanel(), "settingsAudioLowLatencyHelp", lowLatency);
        addDescribedSettingRow(device, new CustomPanel(), "settingsAudioBypassHelp", bypassEffects);
        CustomBox format = addCard(page, "settingsAudioFormat").rows;
        addDescribedComboRow(format, new CustomPanel(), "settingsAudioRateHelp", label("settingsAudioRate", textColor), outputRate,
                outputChoices(OUTPUT_RATES, " Hz", "settingsAudioAuto"));
        addDescribedSettingRow(format, new CustomPanel(), "settingsAudioDepthHelp", label("settingsAudioDepth", textColor), outputBits);
        addDescribedSettingRow(format, new CustomPanel(), "settingsAudioQualityHelp", label("settingsAudioQuality", textColor), resampleQuality);
        refreshAudioDeviceOptions(f.getAudioOutputSettings().deviceId, f.getAudioOutputSettings().mode);
    }

    private static String[] outputChoices(int[] values, String unit, String autoKey) {
        String[] options = new String[values.length];
        options[0] = I18n.getText(autoKey);
        for (int i = 1; i < values.length; i++) options[i] = values[i] + unit;
        return options;
    }

    // 刷新设备时保留待应用的选择，移除的端点回到系统默认
    private void refreshAudioDeviceOptions(String deviceId, AudioOutputSettings.Mode mode) {
        audioDevices = AudioDevices.getDevices();
        offeredWasapi = AudioDevices.supportsWasapi();
        DefaultComboBoxModel<String> devices = new DefaultComboBoxModel<>();
        devices.addElement(I18n.getText("settingsAudioDefault"));
        int index = 0;
        for (AudioDevices.Device device : audioDevices) {
            devices.addElement(device.name);
            if (device.id.equals(deviceId)) index = devices.getSize() - 1;
        }
        outputDevice.setModel(devices);
        outputDevice.setSelectedIndex(index);
        String unsupported = I18n.getText("settingsAudioWasapiUnavailable");
        outputMode.setOptionEnabled(AudioOutputSettings.Mode.WASAPI.ordinal(), offeredWasapi, unsupported);
        outputMode.setOptionEnabled(AudioOutputSettings.Mode.EXCLUSIVE.ordinal(), offeredWasapi, unsupported);
        outputMode.setSelectedIndex(offeredWasapi ? mode.ordinal() : 0);
    }

    private String selectedAudioDevice() {
        int index = outputDevice.getSelectedIndex();
        return index <= 0 ? "" : audioDevices.get(index - 1).id;
    }

    private AudioOutputSettings.Mode selectedOutputMode() {
        return AudioOutputSettings.Mode.values()[Math.max(0, outputMode.getSelectedIndex())];
    }

    private static int optionIndex(int[] options, int value) {
        for (int i = 0; i < options.length; i++) if (options[i] == value) return i;
        return 0;
    }


    // 热键
    private void initHotKeyView(SettingsPage page) {
        addSettingRow(addCard(page, "settingsShortcutGeneral").rows, keyPanel, enableKeyCheckBox);
        KeyAdapter keyAdapter = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                // 保持按下状态会多次出发，屏蔽多余的按键
                if (currKeys.contains(code)) return;
                currKeys.add(code);
                // 检查重复按键
                List<Integer> keyList = checkKeyDuplicated();
                if (keyList != null) {
                    if (keyList == playOrPauseKeys) {
                        playOrPauseKeys.clear();
                        playOrPauseTextField.setText("");
                    } else if (keyList == playLastKeys) {
                        playLastKeys.clear();
                        playLastTextField.setText("");
                    } else if (keyList == playNextKeys) {
                        playNextKeys.clear();
                        playNextTextField.setText("");
                    } else if (keyList == backwardKeys) {
                        backwardKeys.clear();
                        backwardTextField.setText("");
                    } else if (keyList == forwardKeys) {
                        forwardKeys.clear();
                        forwardTextField.setText("");
                    } else if (keyList == videoFullScreenKeys) {
                        videoFullScreenKeys.clear();
                        videoFullScreenTextField.setText("");
                    }
                }
                // 暂存快捷键
                CustomTextField tf = (CustomTextField) e.getSource();
                if (tf == playOrPauseTextField) {
                    playOrPauseKeys.clear();
                    playOrPauseKeys.addAll(currKeys);
                } else if (tf == playLastTextField) {
                    playLastKeys.clear();
                    playLastKeys.addAll(currKeys);
                } else if (tf == playNextTextField) {
                    playNextKeys.clear();
                    playNextKeys.addAll(currKeys);
                } else if (tf == backwardTextField) {
                    backwardKeys.clear();
                    backwardKeys.addAll(currKeys);
                } else if (tf == forwardTextField) {
                    forwardKeys.clear();
                    forwardKeys.addAll(currKeys);
                } else if (tf == videoFullScreenTextField) {
                    videoFullScreenKeys.clear();
                    videoFullScreenKeys.addAll(currKeys);
                }
                tf.setText(KeyUtil.toStr(currKeys));
            }

            @Override
            public void keyReleased(KeyEvent e) {
                if (currKeys.isEmpty()) return;
                ListUtil.removeLastOccurrence(currKeys, e.getKeyCode());
            }

            // 检查是否有重复按键
            private List<Integer> checkKeyDuplicated() {
                if (ListUtil.equalsIgnoreOrder(currKeys, playOrPauseKeys)) return playOrPauseKeys;
                if (ListUtil.equalsIgnoreOrder(currKeys, playLastKeys)) return playLastKeys;
                if (ListUtil.equalsIgnoreOrder(currKeys, playNextKeys)) return playNextKeys;
                if (ListUtil.equalsIgnoreOrder(currKeys, backwardKeys)) return backwardKeys;
                if (ListUtil.equalsIgnoreOrder(currKeys, forwardKeys)) return forwardKeys;
                if (ListUtil.equalsIgnoreOrder(currKeys, videoFullScreenKeys)) return videoFullScreenKeys;
                return null;
            }
        };
        CustomBox playback = addCard(page, "settingsPlaybackControls").rows;
        addHotKeyRow(playback, playOrPausePanel, playOrPauseLabel, playOrPauseTextField, playOrPauseKeys, keyAdapter);
        addHotKeyRow(playback, playLastPanel, playLastLabel, playLastTextField, playLastKeys, keyAdapter);
        addHotKeyRow(playback, playNextPanel, playNextLabel, playNextTextField, playNextKeys, keyAdapter);
        addHotKeyRow(playback, backwardPanel, backwardLabel, backwardTextField, backwardKeys, keyAdapter);
        addHotKeyRow(playback, forwardPanel, forwardLabel, forwardTextField, forwardKeys, keyAdapter);
        addHotKeyRow(addCard(page, "settingsVideoShortcuts").rows, videoFullScreenPanel, videoFullScreenLabel,
                videoFullScreenTextField, videoFullScreenKeys, keyAdapter);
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
        search.add(new CustomLabel(ImageUtil.dye(LMIconManager.getIcon("toolbar.search"), iconColor)), BorderLayout.LINE_START);
        search.add(settingsSearchField, BorderLayout.CENTER);
        search.highlightOnFocus(settingsSearchField);
        settingsSearchField.setBorder(new HDEmptyBorder(2, 0, 2, 0));
        settingsSearchField.setHorizontalAlignment(SwingConstants.LEADING);
        settingsSearchField.setFont(Fonts.NORMAL_TINY);
        applyTextFieldStyle(settingsSearchField);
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
        ImageIcon icon = LMIconManager.getIcon(iconKey, IconSizes.PRIMARY_NAVIGATION);
        SettingsPage page = new SettingsPage(I18n.getText(titleKey), icon);
        page.button.addActionListener(e -> showPage(page));
        group.add(page.button);
        pages.add(page);
        return page;
    }

    // 使用同一个标题创建圆角卡片和顶部锚点
    private SettingsCard addCard(SettingsPage page, String titleKey) {
        SettingsCard card = new SettingsCard(I18n.getText(titleKey));
        card.anchor.addActionListener(e -> jumpToCard(card));
        page.cards.add(card);
        page.content.add(card);
        return card;
    }

    // 左侧分类切换整页卡片，右侧导航显示当前可见的锚点
    private void showPage(SettingsPage page) {
        stopAnchorScroll();
        stopCardEmphasis();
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
        updateActiveAnchor();
    }

    // 从当前滚动位置开始定位，连续点击时可直接切换目标
    private void jumpToCard(SettingsCard card) {
        if (!card.isVisible() || card.getParent() != settingsScrollPane.getViewportView()) return;
        validate();
        settingsScrollPane.stopWheelScrolling();
        stopCardEmphasis();
        anchorStartY = anchorScrollY = settingsScrollPane.getVBarValue();
        if (anchorStartY == getAnchorPosition(card)) {
            stopAnchorScroll();
            updateActiveAnchor();
            startCardEmphasis(card);
            return;
        }
        scrollTarget = card;
        selectAnchor(card);
        anchorScrollStart = System.nanoTime();
        anchorScrollTimer.restart();
    }

    // 每帧按真实耗时缓入缓出，到达时对齐卡片顶部
    private void updateAnchorScroll() {
        SettingsCard card = scrollTarget;
        double progress = Math.min(1.0, (double) (System.nanoTime() - anchorScrollStart) / ANCHOR_SCROLL_DURATION_NANOS);
        double eased = progress * progress * (3.0 - 2.0 * progress);
        int destination = getAnchorPosition(card);
        anchorScrollY = anchorStartY + (int) Math.round((destination - anchorStartY) * eased);
        settingsScrollPane.setVBarValue(anchorScrollY);
        if (progress == 1.0 && scrollTarget == card) {
            stopAnchorScroll();
            updateActiveAnchor();
            startCardEmphasis(card);
        }
    }

    // 限制锚点位置，避免布局变化后超出滚动范围
    private int getAnchorPosition(SettingsCard card) {
        JScrollBar bar = settingsScrollPane.getVerticalScrollBar();
        int position = card.getY() - currentPage.content.getInsets().top;
        return Math.max(bar.getMinimum(), Math.min(position, bar.getMaximum() - bar.getVisibleAmount()));
    }

    // 清除滚动目标，由调用方在视口就绪后同步选中项
    private void stopAnchorScroll() {
        if (scrollTarget == null) return;
        anchorScrollTimer.stop();
        scrollTarget = null;
    }

    // 到达锚点后单独强调目标卡片的边缘
    private void startCardEmphasis(SettingsCard card) {
        emphasizedCard = card;
        cardEmphasisStart = System.nanoTime();
        cardEmphasisTimer.restart();
    }

    // 边框亮起后停留片刻，再平滑渐隐
    private void updateCardEmphasis() {
        long elapsed = System.nanoTime() - cardEmphasisStart;
        long fadeElapsed = Math.max(0L, elapsed - CARD_EMPHASIS_RISE_NANOS - CARD_EMPHASIS_HOLD_NANOS);
        if (fadeElapsed >= CARD_EMPHASIS_FADE_NANOS) {
            stopCardEmphasis();
            return;
        }
        float intensity = elapsed < CARD_EMPHASIS_RISE_NANOS
                ? (float) elapsed / CARD_EMPHASIS_RISE_NANOS
                : 1f - (float) fadeElapsed / CARD_EMPHASIS_FADE_NANOS;
        emphasizedCard.surface.setEmphasis(intensity * intensity * (3f - 2f * intensity));
    }

    // 清除上一次定位的边框状态
    private void stopCardEmphasis() {
        if (emphasizedCard == null) return;
        cardEmphasisTimer.stop();
        emphasizedCard.surface.setEmphasis(0f);
        emphasizedCard = null;
    }

    // 随视口位置更新指示线，并在缓存详情进入视口时读取统计
    private void updateActiveAnchor() {
        if (currentPage == null || settingsScrollPane.getViewportView() != currentPage.content) return;
        Rectangle visible = settingsScrollPane.getViewport().getViewRect();
        if (cacheDetailsCard.getParent() == currentPage.content && cacheDetailsCard.isVisible()
                && visible.intersects(cacheDetailsCard.getBounds())
                && !cachePathTextField.getText().trim().equals(measuredCachePath)) refreshCacheDetails();
        // 自动跳转期间保持目标选中，避免经过的锚点抢占指示线
        if (scrollTarget != null) return;
        int top = visible.y + currentPage.content.getInsets().top;
        SettingsCard active = null;
        for (SettingsCard card : currentPage.cards) {
            if (!card.isVisible()) continue;
            if (active != null && (card.getHeight() == 0 || card.getY() > top)) break;
            active = card;
        }
        selectAnchor(active);
    }

    // 锚点文字状态独立过渡，底部指示线在组内移动
    private void selectAnchor(SettingsCard active) {
        for (SettingsCard card : currentPage.cards) card.anchor.setSelected(card == active);
        anchorUnderline.select(active == null ? null : active.anchor);
    }

    // 搜索设置名称，保留原有控件和正在编辑的值
    private void filterSettings() {
        stopAnchorScroll();
        stopCardEmphasis();
        String query = settingsSearchField.getText().trim().toLowerCase(Locale.ROOT);
        SettingsPage firstMatch = null;
        for (SettingsPage page : pages) {
            boolean pageMatches = false;
            boolean wholePage = containsSettingText(page.button.getText(), query);
            for (SettingsCard card : page.cards) {
                boolean wholeCard = wholePage || containsSettingText(card.title, query);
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
        if (firstMatch == null) {
            titleLabel.setText(I18n.getText("settingsSearch"));
            anchorUnderline.select(null);
            anchorBar.setVisible(false);
            settingsScrollPane.setViewportView(noResultsLabel);
        } else {
            showPage(currentPage != null && currentPage.button.isVisible() ? currentPage : firstMatch);
        }
    }

    // 匹配设置项的标签和开关名称
    private boolean matchesSettingRow(Component component, String query) {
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
    private boolean containsSettingText(String value, String query) {
        if (value == null) return false;
        if (value.startsWith("<html>")) value = HtmlUtil.strip(value);
        return value.toLowerCase(Locale.ROOT).contains(query);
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

    private static CustomLabel label(String key, Color color) {
        CustomLabel result = new CustomLabel(I18n.getText(key));
        result.setForeground(color);
        result.setHorizontalAlignment(SwingConstants.LEADING);
        return result;
    }

    // 添加一行设置项
    private void addSettingRow(CustomBox contentBox, CustomPanel panel, JComponent... components) {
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
    private void addSettingRow(CustomBox content, CustomPanel row, CustomCheckBox checkBox) {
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
            applySettingComponentStyle(components[0]);
            controls = column.add(components[0], this::getSettingRowWidth);
        }
        panel.add(controls, BorderLayout.CENTER);
    }

    // 在标题旁放置说明入口，说明内容在当前设置项下方展开
    private void addDescribedSettingRow(CustomBox content, CustomPanel row, String descriptionKey,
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
    private void addDescribedSettingRow(CustomBox content, CustomPanel row, String descriptionKey, CustomCheckBox checkBox) {
        SettingHeading heading = new SettingHeading(checkBox.getText(), checkBox, textColor);
        SettingExplanation explanation = new SettingExplanation(heading.getTitle(), I18n.getText(descriptionKey), textColor, this::getSettingRowWidth);
        heading.add(explanation.getButton(), BorderLayout.LINE_END);
        addExplainedSettingRow(content, row, heading, checkBox, explanation);
    }

    // 在设置项 Panel 中添加组件
    private void addSettingComponents(CustomPanel panel, JComponent... components) {
        for (JComponent component : components) {
            applySettingComponentStyle(component);
            panel.add(component);
        }
    }

    // 列式输入框和其他设置控件共用主题样式
    private void applySettingComponentStyle(JComponent component) {
        component.setForeground(textColor);
        if (component instanceof CustomCheckBox) ((CustomCheckBox) component).updateIconStyle();
        else if (component instanceof CustomTextField) applyTextFieldStyle((CustomTextField) component);
    }

    // 搜索和输入框共用主题文字、光标和选区颜色
    private void applyTextFieldStyle(JTextField field) {
        field.setForeground(textColor);
        field.setCaretColor(textColor);
        TextSelectionStyle.apply(field);
    }

    // 添加一行下拉框设置项
    private void addComboRow(CustomBox contentBox, CustomPanel panel, CustomLabel label,
                             CustomComboBox<String> comboBox, String... choices) {
        prepareComboBox(comboBox, choices);
        addSettingRow(contentBox, panel, label, comboBox);
    }

    // 为带说明的下拉设置沿用通用下拉框样式和候选项
    private void addDescribedComboRow(CustomBox content, CustomPanel panel, String descriptionKey, CustomLabel label,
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
            else new TipDialog(f, CATALOG_NOT_FOUND_MSG, true).showDialog();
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

    // 添加一行热键设置项
    private void addHotKeyRow(CustomBox contentBox, CustomPanel panel, CustomLabel label, CustomTextField field,
                              List<Integer> keys, KeyAdapter listener) {
        field.setEditable(false);
        field.setAfterClear(keys::clear);
        field.addKeyListener(listener);
        addSettingRow(contentBox, panel, label, field);
    }

    // 在后台读取当前缓存目录，避免扫描期间阻塞设置窗口
    private void refreshCacheDetails() {
        if (cacheClearing) return;
        if (cacheScan != null) cacheScan.cancel(true);
        String path = cachePathTextField.getText().trim();
        measuredCachePath = path;
        cacheTotalValue.setText("—");
        cacheImagesValue.setText("—");
        cacheOtherValue.setText("—");
        if (path.isEmpty()) {
            cacheScanStatus.setText(I18n.getText("settingsCacheUnavailable"));
            return;
        }
        cacheScanStatus.setText(I18n.getText("settingsCacheScanning"));
        cacheScan = new SwingWorker<CacheUsage, Void>() {
            @Override
            protected CacheUsage doInBackground() throws IOException {
                return scanCache(Paths.get(path).toRealPath());
            }

            @Override
            protected void done() {
                if (cacheScan != this || isCancelled()) return;
                try {
                    CacheUsage usage = get();
                    cacheTotalValue.setText(FileUtil.getUnitString(usage.total));
                    cacheImagesValue.setText(FileUtil.getUnitString(usage.images));
                    cacheOtherValue.setText(FileUtil.getUnitString(usage.total - usage.images));
                    cacheScanStatus.setText("");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    cacheScanStatus.setText(I18n.getText("settingsCacheUnavailable"));
                }
            }
        };
        cacheScan.execute();
    }

    // 一次遍历汇总缓存，并使用应用的 img 子目录区分图片
    private static CacheUsage scanCache(Path directory) throws IOException {
        if (!Files.isDirectory(directory)) throw new NotDirectoryException(directory.toString());
        CacheUsage usage = new CacheUsage();
        Path images = directory.resolve("img");
        Files.walkFileTree(directory, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attributes) throws IOException {
                if (Thread.currentThread().isInterrupted()) return FileVisitResult.TERMINATE;
                return dir.toRealPath().equals(dir) ? FileVisitResult.CONTINUE : FileVisitResult.SKIP_SUBTREE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                if (Thread.currentThread().isInterrupted()) return FileVisitResult.TERMINATE;
                if (attributes.isRegularFile()) {
                    usage.total += attributes.size();
                    if (file.startsWith(images)) usage.images += attributes.size();
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return usage;
    }

    @Override
    public void dispose() {
        stopAnchorScroll();
        stopCardEmphasis();
        if (cacheScan != null) cacheScan.cancel(true);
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
        gsFactorComboBox.setSelectedIndex(BackgroundEffectConstants.gsFactorIndex);
        darkerFactorComboBox.setSelectedIndex(BackgroundEffectConstants.darkerFactorIndex);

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
        AudioOutputSettings output = f.getAudioOutputSettings();
        outputRate.setSelectedIndex(optionIndex(OUTPUT_RATES, output.rate));
        outputBits.setSelectedIndex(optionIndex(OUTPUT_BITS, output.bits));
        resampleQuality.setValue(output.resampleQuality);
        lowLatency.setSelected(output.lowLatency);
        bypassEffects.setSelected(output.bypass);
        fobComboBox.setSelectedItem(f.forwardOrBackwardTime + I18n.getText("seconds"));
        maxHistoryCountTextField.setText(String.valueOf(f.maxHistoryCount));
        maxSearchHistoryCountTextField.setText(String.valueOf(f.maxSearchHistoryCount));

        // 快捷键
        enableKeyCheckBox.setSelected(f.keyEnabled);
        playOrPauseKeys.addAll(f.playOrPauseKeys);
        playOrPauseTextField.setText(KeyUtil.toStr(f.playOrPauseKeys));
        playLastKeys.addAll(f.playLastKeys);
        playLastTextField.setText(KeyUtil.toStr(f.playLastKeys));
        playNextKeys.addAll(f.playNextKeys);
        playNextTextField.setText(KeyUtil.toStr(f.playNextKeys));
        backwardKeys.addAll(f.backwardKeys);
        backwardTextField.setText(KeyUtil.toStr(f.backwardKeys));
        forwardKeys.addAll(f.forwardKeys);
        forwardTextField.setText(KeyUtil.toStr(f.forwardKeys));
        videoFullScreenKeys.addAll(f.videoFullScreenKeys);
        videoFullScreenTextField.setText(KeyUtil.toStr(f.videoFullScreenKeys));
    }

    private boolean applySettings() {
        try {
            crossfadeSeconds.commitEdit();
            resampleQuality.commitEdit();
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
        AudioOutputSettings output = new AudioOutputSettings(selectedAudioDevice(), selectedOutputMode(),
                OUTPUT_RATES[outputRate.getSelectedIndex()], OUTPUT_BITS[outputBits.getSelectedIndex()],
                resampleQuality.intValue(), lowLatency.isSelected(), bypassEffects.isSelected());
        if (output.mode != AudioOutputSettings.Mode.EXCLUSIVE && !AudioDevices.supportsFormat(output)) {
            new TipDialog(f, I18n.getText("settingsAudioFormatUnsupported")).showDialog();
            return false;
        }
        // 按显示顺序验证输入，全部通过后再更新设置
        File musicDir = new File(musicDownPathTextField.getText());
        if (!musicDir.exists()) return showInvalidSetting("invalidMusicDown", musicDownPathTextField);
        File mvDir = new File(mvDownPathTextField.getText());
        if (!mvDir.exists()) return showInvalidSetting("invalidMvDown", mvDownPathTextField);
        File cacheDir = new File(cachePathTextField.getText());
        if (!cacheDir.isDirectory()) return showInvalidSetting("invalidCache", cachePathTextField);

        String maxCacheSize = maxCacheSizeTextField.getText();
        if (StringUtil.isEmpty(maxCacheSize)) return showInvalidSetting("invalidMaxCacheSize", maxCacheSizeTextField);
        String maxConcurrentTaskCount = maxConcurrentTaskCountTextField.getText();
        if (StringUtil.isEmpty(maxConcurrentTaskCount))
            return showInvalidSetting("invalidConcurrentTaskCount", maxConcurrentTaskCountTextField);

        String maxHistoryCount = maxHistoryCountTextField.getText();
        if (StringUtil.isEmpty(maxHistoryCount))
            return showInvalidSetting("invalidHistoryCount", maxHistoryCountTextField);
        String maxSearchHistoryCount = maxSearchHistoryCountTextField.getText();
        if (StringUtil.isEmpty(maxSearchHistoryCount))
            return showInvalidSetting("invalidSearchHistoryCount", maxSearchHistoryCountTextField);

        // 常规
        f.autoUpdate = autoUpdateCheckBox.isSelected();
        I18n.setConfiguredLanguageIndex(langOptions.getSelectedIndex());
        f.currCloseWindowOption = closeOptions.getSelectedIndex();

        // 外观
        Fonts.currFont = fontOptions.getSelectedIndex();
        f.windowSize = windowSizeComboBox.getSelectedIndex();
        f.windowWidth = WindowSize.DIMENSIONS[f.windowSize][0];
        f.windowHeight = WindowSize.DIMENSIONS[f.windowSize][1];
        f.x = f.y = 0x3f3f3f3f;
        if (f.windowState != WindowState.MAXIMIZED) f.setSize(f.windowWidth, f.windowHeight);

        f.showTabText = showTabTextCheckBox.isSelected();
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


        int gsFactorIndex = BackgroundEffectConstants.gsFactorIndex;
        int darkerFactorIndex = BackgroundEffectConstants.darkerFactorIndex;
        BackgroundEffectConstants.gsFactorIndex = gsFactorComboBox.getSelectedIndex();
        BackgroundEffectConstants.darkerFactorIndex = darkerFactorComboBox.getSelectedIndex();
        if (gsFactorIndex != BackgroundEffectConstants.gsFactorIndex || darkerFactorIndex != BackgroundEffectConstants.darkerFactorIndex)
            f.updateBgImg();

        // 下载与缓存
        f.autoDownloadLyric = autoDownloadLyricCheckBox.isSelected();
        f.verbatimTimeline = verbatimTimelineCheckBox.isSelected();
        AudioQuality.downQuality = audioDownQualityComboBox.getSelectedIndex();
        VideoQuality.downQuality = videoDownQualityComboBox.getSelectedIndex();
        SimplePath.downloadMusicPath = musicDir.getAbsolutePath();
        SimplePath.downloadMvPath = mvDir.getAbsolutePath();
        long cacheLimit = Long.parseLong(maxCacheSize);
        boolean cacheChanged = f.maxCacheSize != cacheLimit || !new File(SimplePath.cachePath).getAbsoluteFile().equals(cacheDir.getAbsoluteFile());
        SimplePath.cachePath = cacheDir.getAbsolutePath();
        FileUtil.mkDir(SimplePath.getImageCacheDirectory());
        f.maxCacheSize = cacheLimit;
        if (cacheChanged) f.applyMediaCacheLimit();
        GlobalExecutors.downloadExecutor = (ThreadPoolExecutor) Executors.newFixedThreadPool(Integer.parseInt(maxConcurrentTaskCount));

        // 播放与历史
        AudioQuality.playQuality = audioPlayQualityComboBox.getSelectedIndex();
        f.setMediaNetworkSettings(new MediaNetworkSettings(networkRetries.intValue(), networkTimeout.intValue(),
                networkBuffer.intValue(), networkBufferSeconds.intValue(), networkProxy.getText(),
                mediaDiskCache.isSelected(), preferLossless.isSelected()));
        VideoQuality.playQuality = videoPlayQualityComboBox.getSelectedIndex();
        f.videoOnly = videoOnlyCheckBox.isSelected();
        f.setPlaybackPreferences(new PlaybackPreferences(PlaybackPreferences.Transition.values()[transitionMode.getSelectedIndex()],
                crossfadeSeconds.intValue(), preloadTrack.isSelected(), smoothPause.isSelected(), fadeStop.isSelected(),
                rememberPosition.isSelected(), autoResume.isSelected(), keepEffects.isSelected()));
        f.getAudioEffects().set(AudioEffectSettings.Parameter.REPLAY_GAIN, replayGain.isSelected() ? 1 : 0);
        f.applyAudioEffects();
        f.setAudioOutputSettings(output);
        f.forwardOrBackwardTime = Integer.parseInt(((String) fobComboBox.getSelectedItem()).replace(I18n.getText("seconds"), ""));

        f.maxHistoryCount = Integer.parseInt(maxHistoryCount);
        for (int i = f.maxHistoryCount, s = f.historyModel.size(); i < s; i++)
            f.historyModel.remove(f.maxHistoryCount);

        f.maxSearchHistoryCount = Integer.parseInt(maxSearchHistoryCount);
        CustomPanel[] searchHistoryPanels = {f.netMusicHistorySearchInnerPanel2, f.netPlaylistHistorySearchInnerPanel2,
                f.netAlbumHistorySearchInnerPanel2, f.netArtistHistorySearchInnerPanel2, f.netRadioHistorySearchInnerPanel2,
                f.netMvHistorySearchInnerPanel2, f.netUserHistorySearchInnerPanel2};
        for (CustomPanel panel : searchHistoryPanels) {
            for (int i = f.maxSearchHistoryCount, count = panel.getComponentCount(); i < count; i++)
                panel.remove(f.maxSearchHistoryCount);
        }

        // 快捷键
        f.keyEnabled = enableKeyCheckBox.isSelected();
        f.playOrPauseKeys.clear();
        f.playOrPauseKeys.addAll(playOrPauseKeys);
        f.playLastKeys.clear();
        f.playLastKeys.addAll(playLastKeys);
        f.playNextKeys.clear();
        f.playNextKeys.addAll(playNextKeys);
        f.backwardKeys.clear();
        f.backwardKeys.addAll(backwardKeys);
        f.forwardKeys.clear();
        f.forwardKeys.addAll(forwardKeys);
        f.videoFullScreenKeys.clear();
        f.videoFullScreenKeys.addAll(videoFullScreenKeys);

        return true;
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
                    settingsScrollPane.setVBarValue(getAnchorPosition(card));
                    field.scrollRectToVisible(new Rectangle(0, 0, field.getWidth(), field.getHeight()));
                    field.requestFocus();
                });
            }
        }
        new TipDialog(f, I18n.getText(textKey), true).showDialog();
        return false;
    }

    private final class SettingsPage {
        final NavigationButton button;
        final SettingsContent content = new SettingsContent();
        final List<SettingsCard> cards = new ArrayList<>();

        SettingsPage(String title, ImageIcon icon) {
            button = new NavigationButton(title, icon, false);
        }
    }

    private final class SettingsContent extends CustomPanel implements Scrollable {
        SettingsContent() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(contentPadding);
        }

        // 为末尾卡片留出足够的滚动空间，使每个锚点都能对齐到顶部
        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            Container viewport = getParent();
            if (viewport == null) return size;
            for (int i = getComponentCount() - 1; i >= 0; i--) {
                Component card = getComponent(i);
                if (!card.isVisible()) continue;
                Insets insets = getInsets();
                size.height += Math.max(0, viewport.getHeight() - card.getPreferredSize().height - insets.top - insets.bottom);
                break;
            }
            return size;
        }

        @Override
        public void doLayout() {
            super.doLayout();
            if (settingsScrollPane.getViewportView() == this) updateActiveAnchor();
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

    private final class SettingsCard extends CustomPanel {
        final String title;
        final NavigationButton anchor;
        final CustomBox rows = CustomBox.createVerticalBox();
        final RoundedCard surface = new RoundedCard(0.1f, true, new BorderLayout(0, ScaleUtil.scale(6)));

        SettingsCard(String title) {
            super(new BorderLayout());
            this.title = title;
            anchor = new NavigationButton(title, null, true);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setBorder(new HDEmptyBorder(0, 0, 12, 0));
            surface.setBorder(cardPadding);
            CustomLabel heading = new CustomLabel(title);
            heading.setHorizontalAlignment(SwingConstants.LEADING);
            heading.setForeground(textColor);
            heading.setFont(Fonts.NORMAL_TITLE2);
            surface.add(heading, BorderLayout.NORTH);
            surface.add(rows, BorderLayout.CENTER);
            add(surface, BorderLayout.CENTER);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    private static final class CacheUsage {
        long total;
        long images;
    }
}
