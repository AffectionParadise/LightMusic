package net.doge.ui.playback.video;

import net.doge.app.GlobalExecutors;
import net.doge.catalog.detail.ResourceDetails;
import net.doge.catalog.detail.VideoSource;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.source.NetResourceSource;
import net.doge.i18n.I18n;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.platform.chooser.PathChooser;
import net.doge.playback.VideoQuality;
import net.doge.playback.engine.gstreamer.GstMediaSession;
import net.doge.playback.engine.gstreamer.VideoStreams;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.playback.PlaybackProgress;
import net.doge.ui.playback.SpeedDialog;
import net.doge.ui.playback.TimeSliderUI;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.shell.WindowSize;
import net.doge.ui.theme.Colors;
import net.doge.ui.theme.Theme;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.dialog.ConfirmDialog;
import net.doge.ui.widget.dialog.TipDialog;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.menu.*;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.util.core.math.MathUtil;
import net.doge.util.media.DurationUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author Doge
 * @description 播放 MV 的对话框
 * @date 2020/12/15
 */
public class VideoDialog extends AbstractTitledDialog<MainFrame> implements VideoController.View {
    private final String DEFAULT_TIME = "00:00";
    private final int TIME_BAR_MIN = 0;
    private final int TIME_BAR_MAX = 0x3f3f3f3f;
    private final int MAX_VOLUME = 100;

    // 播放图标
    private final ImageIcon playIcon = ThemeIcon.load("player.play");
    // 暂停图标
    private final ImageIcon pauseIcon = ThemeIcon.load("player.pause");
    // 声音图标
    private final ImageIcon soundIcon = ThemeIcon.load("player.volume");
    // 静音图标
    private final ImageIcon muteIcon = ThemeIcon.load("player.mute");
    // 未收藏图标
    private final ImageIcon collectIcon = ThemeIcon.load("action.favorite");
    // 已收藏图标
    private final ImageIcon hasCollectedIcon = ThemeIcon.load("action.favorited");
    // 下载图标
    private final ImageIcon downloadIcon = ThemeIcon.load("action.download");
    // 播放速度图标
    private final ImageIcon speedIcon = ThemeIcon.load("player.speed");
    // 全屏图标
    private final ImageIcon fullScreenIcon = ThemeIcon.load("player.fullscreen");
    // 快退图标
    private final ImageIcon backwIcon = ThemeIcon.load("player.rewind");
    // 快进图标
    private final ImageIcon forwIcon = ThemeIcon.load("player.fastForward");
    // 快进快退时间图标
    private final ImageIcon fobTimeIcon = ThemeIcon.load("player.seekInterval");

    private boolean isMute;


    // 进度条面板
    private final CustomPanel progressPanel = new CustomPanel();
    private final CustomSlider timeBar = new CustomSlider();
    private GstMediaSession seeking;
    private final CustomLabel currTimeLabel = new CustomLabel(DEFAULT_TIME);
    private final PlaybackProgress.TimeLabel durationLabel = new PlaybackProgress.TimeLabel("--:--");

    // 控制面板
    private final CustomPanel controlPanel = new CustomPanel();
    private final CustomPanel volumePanel = new CustomPanel();
    private final CustomButton playOrPauseButton = new CustomButton(playIcon);
    public final CustomButton backwardButton = new CustomButton(backwIcon);
    public final CustomButton forwardButton = new CustomButton(forwIcon);
    public final CustomButton muteButton = new CustomButton(soundIcon);
    private final CustomSlider volumeSlider = new CustomSlider();
    private final CustomButton collectButton = new CustomButton(collectIcon);
    private final CustomButton downloadButton = new CustomButton(downloadIcon);
    private final CustomButton speedButton = new CustomButton(speedIcon);
    private final CustomButton fobTimeButton = new CustomButton(fobTimeIcon);
    private final CustomButton fullScreenButton = new CustomButton(fullScreenIcon);
    private CustomPopupMenu fobTimePopupMenu;
    private final List<CustomRadioButtonMenuItem> fobButtonGroup = new ArrayList<>();
    private static final int[] SEEK_INTERVALS = {5, 10, 15, 20, 25, 30, 45, 60};

    // 底部盒子
    private final CustomBox bottomBox = new CustomBox(BoxLayout.Y_AXIS);

    private double displayedDuration;
    private boolean fullScreen, mini, closed, fill;
    private Rectangle previous;
    private boolean isLocal;
    private NetMvInfo mvInfo;
    private final ResourceDetails details;
    private VideoController controller;
    private final VideoQueue queue;
    private final VideoRequest nextRequest = new VideoRequest();
    private boolean continuous, advancing;
    private final VideoCanvas canvas;
    private final Timer hideControls = new Timer(2400, e -> hideControls());
    private final CustomButton options = new CustomButton(ThemeIcon.load("player.more"));
    private final CustomPopupMenu menu;
    private VideoStreams streams;
    private SubtitleTrack subtitles;
    private int subtitleSize = 20, offsetMillis, subtitleTicket, audioTrack = -1, textTrack = -1;
    private boolean loop, controlsPressed;
    private final MouseAdapter controlActivity = new MouseAdapter() {
        @Override
        public void mousePressed(MouseEvent e) {
            controlsPressed = true;
            reveal();
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            controlsPressed = false;
            reveal();
        }
    };
    private double mediaTime;
    private final MouseAdapter mouse = new MouseAdapter() {
        @Override
        public void mouseMoved(MouseEvent e) {
            reveal();
        }

        @Override
        public void mousePressed(MouseEvent e) {
            reveal();
            if (SwingUtilities.isRightMouseButton(e)) menu.show(e.getComponent(), e.getX(), e.getY());
            else if (SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 2) switchWindow();
        }
    };

    public VideoDialog(VideoSource source, MainFrame frame, ResourceDetails details, VideoQueue queue) {
        // 仅显示视频时移除隐藏主窗的所有权，让系统为视频建立独立的任务栏入口。
        super(frame.videoOnly ? null : frame, frame, source.item.toSimpleString());
        setIconImages(frame.getIconImages());
        isLocal = source.file != null;
        mvInfo = source.item;
        this.details = details;
        this.queue = queue;
        controller = new VideoController(frame, details, source, this);
        canvas = new VideoCanvas(mvInfo.getCoverImgThumb());
        // 在定位和启动淡入前完成组装，避免首帧先绘制旧尺寸或不透明的菜单文字。
        menu = new CustomPopupMenu(frame) {
            @Override
            public void show(Component invoker, int x, int y) {
                if (isVisible()) return;
                rebuildMenu();
                super.show(invoker, x, y);
            }
        };
        menu.setLightWeightPopupEnabled(true);
        initTitleBar();
        globalPanel.add(canvas, BorderLayout.CENTER);
        canvas.addMouseListener(mouse);
        canvas.addMouseMotionListener(mouse);
        canvas.setFocusable(true);
        initTimeBar();
        initControlPanel();
        trackControls(bottomBox);
        initMenu();
        rebuildMenu();
        volumeSlider.setValue(f.behavior().videoLevel(f.volumeSlider.getValue()));
        if (f.behavior().separateVideoVolume) f.behavior().videoVolume = volumeSlider.getValue();
        Rectangle area = VideoScreen.usable(frame.getGraphicsConfiguration());
        setSize(WindowSize.video(f.windowSize, area, 2 * pixels, 2 * pixels
                + topPanel.getPreferredSize().height + bottomBox.getPreferredSize().height));
        setLocationRelativeTo(frame);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        hideControls.setRepeats(false);
        hideControls.setInitialDelay(f.behavior().videoHideMs);
        updateBgImg();
    }

    public void showDialog() {
        controller.rebuild();
        setVisible(true);
    }

    @Override
    public void attach(VideoFrames video) {
        streams = null;
        displayedDuration = 0;
        timeBar.setEnabled(false);
        canvas.attach(video);
    }

    @Override
    public void streams(VideoStreams streams) {
        this.streams = streams;
        GstMediaSession session = getSession();
        if (session == null) return;
        if (audioTrack >= 0 && audioTrack < streams.audio.size()) session.selectVideoTrack(true, audioTrack);
        if (textTrack >= 0 && textTrack < streams.subtitles.size()) session.selectVideoTrack(false, textTrack);
    }

    @Override
    public void state(String key, boolean playing, boolean retry) {
        canvas.status(key.isEmpty() ? "" : I18n.getText(key), key.equals("video.preparing"));
        boolean pause = playing && !retry;
        playOrPauseButton.setIcon(ThemeIcon.dye(pause ? pauseIcon : playIcon, ThemeManager.target().icon));
        playOrPauseButton.setToolTipText(I18n.getText(retry ? "update.retry" : pause ? "player.pause" : "player.play"));
        if (retry || !playing) reveal();
        if (key.equals("video.ended") && (loop || continuous)) SwingUtilities.invokeLater(() -> {
            if (closed || !"video.ended".equals(controller.status())) return;
            if (loop) controller.toggle();
            else if (continuous && queue.hasNext()) nextVideo();
        });
    }

    @Override
    public void clock(double position, double duration, boolean seekable) {
        mediaTime = position;
        GstMediaSession session = getSession();
        double end = session == null ? 0 : session.getSeekEndSeconds();
        double start = session == null ? 0 : session.getSeekStartSeconds();
        boolean usable = seekable && end > start;
        TimeSliderUI.updateBuffer(timeBar, session);
        if (timeBar.isEnabled() != usable) timeBar.setEnabled(usable);
        if (!timeBar.getValueIsAdjusting()) {
            if (usable)
                timeBar.setValue((int) (MathUtil.clamp((position - start) / (end - start), 0, 1) * TIME_BAR_MAX));
        }
        double total = Double.isFinite(duration) && duration > 0 ? duration : 0;
        if (displayedDuration != total) {
            displayedDuration = total;
            updateTimeLabel();
        }
        updateTimes(timeBar.getValueIsAdjusting() ? previewSeconds() : position);
        updateSubtitles();
    }

    private double previewSeconds() {
        GstMediaSession session = getSession();
        if (session == null) return 0;
        double start = session.getSeekStartSeconds();
        return start + (session.getSeekEndSeconds() - start) * timeBar.getValue() / TIME_BAR_MAX;
    }

    public GstMediaSession getSession() {
        return controller.session();
    }

    public void cancelDrag() {
        timeBar.cancelDrag();
        volumeSlider.cancelDrag();
    }

    public void audioDevicesChanged() {
        if (getSession() != null) getSession().audioDevicesChanged();
    }

    public void restoreAudioDevice(String deviceId) {
        if (getSession() != null) getSession().restoreAudioDevice(deviceId);
    }

    public void refreshAudioOutput() {
        controller.rebuild();
    }

    @Override
    public void dispose() {
        if (closed) return;
        closed = true;
        if (fullScreen) f.desktopLyricDialog.videoFullscreen(false);
        nextRequest.cancel();
        subtitleTicket++;
        hideControls.stop();
        canvas.overlay(null);
        canvas.detach();
        controller.close();
        menu.setVisible(false);
        fobTimePopupMenu.setVisible(false);
        super.dispose();
    }

    private void updateTimeLabel() {
        PlaybackProgress.measureTimes(currTimeLabel, durationLabel, Math.max(displayedDuration, mediaTime));
    }

    private void updateTimes(double position) {
        String left = DurationUtil.format(position);
        String right = PlaybackProgress.endTime(displayedDuration, position, f.videoTimeElapsedMode);
        if (!left.equals(currTimeLabel.getText())) {
            if (left.length() != currTimeLabel.getText().length()) updateTimeLabel();
            currTimeLabel.setText(left);
        }
        durationLabel.display(right, f.videoTimeElapsedMode);
    }

    private void initTimeBar() {
        Theme theme = ThemeManager.displayed();
        Color textColor = theme.getTextColor();

        currTimeLabel.setForeground(textColor);
        durationLabel.setForeground(textColor);

        currTimeLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        durationLabel.setHorizontalAlignment(SwingConstants.LEFT);

        currTimeLabel.setFont(Fonts.NORMAL_TINY);
        durationLabel.setFont(Fonts.NORMAL_TINY);
        timeBar.getAccessibleContext().setAccessibleName(I18n.getText("player.playbackPosition"));
        int bw = 6;
        currTimeLabel.setBorder(new HDEmptyBorder(0, 0, 0, bw));
        durationLabel.setBorder(new HDEmptyBorder(0, bw, 0, 0));
        updateTimeLabel();

        // 当前播放时间
        durationLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        durationLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                f.videoTimeElapsedMode = !f.videoTimeElapsedMode;
                updateTimes(timeBar.getValueIsAdjusting() ? previewSeconds() : mediaTime);
            }
        });
        timeBar.setEnabled(false);
        timeBar.setMinimum(TIME_BAR_MIN);
        timeBar.setMaximum(TIME_BAR_MAX);
        timeBar.setValue(TIME_BAR_MIN);
        timeBar.setUI(TimeSliderUI.video(timeBar, this, this::getSession));      // 自定义进度条 UI
        timeBar.setTimelineStep(direction -> controller.skip(direction * f.videoForwardOrBackwardTime));
        // 仅向开始拖动时的会话提交一次定位，取消或换源时丢弃预览。
        timeBar.addChangeListener(e -> {
            if (timeBar.getValueIsAdjusting()) {
                if (seeking == null) seeking = getSession();
                updateTimes(previewSeconds());
            } else if (seeking != null) {
                GstMediaSession started = seeking;
                seeking = null;
                if (timeBar.isEnabled() && !timeBar.isCancelling() && started == getSession())
                    controller.seek(previewSeconds());
                else updateTimes(mediaTime);
            }
        });
        // 设置进度条最佳大小
        progressPanel.setBorder(new HDEmptyBorder(0, 10, 0, 10));
        progressPanel.setLayout(new BoxLayout(progressPanel, BoxLayout.X_AXIS));
        progressPanel.add(currTimeLabel);
        progressPanel.add(timeBar);
        progressPanel.add(durationLabel);
        bottomBox.add(progressPanel);
    }

    public static int[] seekIntervals() {
        return SEEK_INTERVALS.clone();
    }

    public void refreshTimeControls() {
        for (int i = 0; i < fobButtonGroup.size(); i++)
            fobButtonGroup.get(i).setSelected(SEEK_INTERVALS[i] == f.videoForwardOrBackwardTime);
        updateTimes(timeBar.getValueIsAdjusting() ? previewSeconds() : mediaTime);
    }

    // 切换语言时只改单位，跳转时间仍由秒数控制
    public void refreshSeekLabels() {
        for (int i = 0; i < fobButtonGroup.size(); i++)
            fobButtonGroup.get(i).setText(SEEK_INTERVALS[i] + I18n.getText("unit.seconds"));
    }

    // 控制面板
    private void initControlPanel() {
        Color iconColor = ThemeManager.target().icon;

        playOrPauseButton.setToolTipText(I18n.getText("player.play"));
        playOrPauseButton.setIcon(ThemeIcon.dye(pauseIcon, iconColor));
        playOrPauseButton.addActionListener(e -> playOrPause());
        // 快退
        backwardButton.setToolTipText(I18n.getText("player.rewind"));
        backwardButton.updateIconTheme();
        backwardButton.addActionListener(e -> {
            controller.skip(-f.videoForwardOrBackwardTime);
        });
        backwardButton.setVisible(f.showFobButton);
        // 快进
        forwardButton.setToolTipText(I18n.getText("player.fastForward"));
        forwardButton.updateIconTheme();
        forwardButton.addActionListener(e -> {
            controller.skip(f.videoForwardOrBackwardTime);
        });
        forwardButton.setVisible(f.showFobButton);
        // 静音
        muteButton.setToolTipText(I18n.getText("player.sound"));
        muteButton.setIcon(ThemeIcon.dye(soundIcon, iconColor));
        muteButton.addActionListener(e -> {
            if (isMute = !isMute) {
                muteButton.setToolTipText(I18n.getText("player.mute"));
                muteButton.setIcon(ThemeIcon.dye(muteIcon, iconColor));
            } else {
                muteButton.setToolTipText(I18n.getText("player.sound"));
                muteButton.setIcon(ThemeIcon.dye(soundIcon, iconColor));
            }
            if (getSession() != null) getSession().setMute(isMute);
        });
        // 音量调节滑动条
        volumeSlider.setUI(TimeSliderUI.volume(volumeSlider));
        volumeSlider.setPreferredSize(new HDDimension(100, 32));
        volumeSlider.setMaximum(MAX_VOLUME);
        volumeSlider.addChangeListener(e -> {
            if (!volumeSlider.getValueIsAdjusting() && f.behavior().separateVideoVolume)
                f.behavior().videoVolume = volumeSlider.getValue();
            if (getSession() != null) getSession().setVolume((float) volumeSlider.getValue() / MAX_VOLUME);
            if (!isMute) return;
            muteButton.setToolTipText(I18n.getText("player.sound"));
            muteButton.setIcon(ThemeIcon.dye(soundIcon, iconColor));
            isMute = false;
            if (getSession() != null) getSession().setMute(false);
        });
        // 收藏
        boolean collected = f.hasBeenCollected(mvInfo);
        collectButton.setToolTipText(I18n.getText(collected ? "player.favorited" : "player.addFavorite"));
        collectButton.setIcon(ThemeIcon.dye(collected ? hasCollectedIcon : collectIcon, iconColor));
        collectButton.addActionListener(e -> {
            if (!f.hasBeenCollected(mvInfo)) {
                // 加载 MV 基本信息
                mvInfo.setInvokeLater(() -> SwingUtilities.invokeLater(() -> f.updateRenderer(f.collectionList)));
                NetMvInfo favorite = mvInfo;
                GlobalExecutors.requestExecutor.execute(() -> details.fillMvDetail(favorite));
                f.mvCollectionModel.add(0, mvInfo);
                collectButton.setToolTipText(I18n.getText("player.favorited"));
                collectButton.setIcon(ThemeIcon.dye(hasCollectedIcon, iconColor));
                new TipDialog(f, I18n.getText("favorites.added"), true).showDialog();
            } else {
                f.mvCollectionModel.removeElement(mvInfo);
                collectButton.setToolTipText(I18n.getText("player.addFavorite"));
                collectButton.setIcon(ThemeIcon.dye(collectIcon, iconColor));
                new TipDialog(f, I18n.getText("favorites.removed"), true).showDialog();
            }
        });
        // 下载
        downloadButton.setEnabled(!isLocal);
        downloadButton.setToolTipText(I18n.getText("player.download"));
        downloadButton.setIcon(ThemeIcon.dye(downloadIcon, iconColor));
        downloadButton.setDisabledIcon(ThemeIcon.dye(downloadIcon, ColorUtil.darker(iconColor)));
        downloadButton.addActionListener(e -> downloadMv());
        speedButton.setForeground(iconColor);
        speedButton.setToolTipText(I18n.getText("player.speed.title"));
        speedButton.updateIconTheme();
        speedButton.addActionListener(e -> {
            SpeedDialog dialog = new SpeedDialog(f, this, speedButton);
            dialog.showDialog();
        });
        // 快进/快退时间
        fobTimePopupMenu = new CustomPopupMenu(f);
        fobTimePopupMenu.setLightWeightPopupEnabled(true);
        CustomRadioButtonMenuItem selectedFobMenuItem = null;
        for (int time : SEEK_INTERVALS) {
            CustomRadioButtonMenuItem menuItem = new CustomRadioButtonMenuItem(time + I18n.getText("unit.seconds"));
            Color textColor = ThemeManager.target().text;
            menuItem.setForeground(textColor);
            if (time == f.videoForwardOrBackwardTime) selectedFobMenuItem = menuItem;
            menuItem.addActionListener(e -> {
                f.videoForwardOrBackwardTime = time;
                updateMenuItemStatus(menuItem);
            });
            fobButtonGroup.add(menuItem);
            fobTimePopupMenu.add(menuItem);
        }
        fobTimeButton.setForeground(iconColor);
        fobTimeButton.setToolTipText(I18n.getText("player.seekInterval"));
        fobTimeButton.updateIconTheme();
        fobTimePopupMenu.bindToButton(fobTimeButton);
        fullScreenButton.setForeground(iconColor);
        fullScreenButton.setToolTipText(I18n.getText("player.fullScreen"));
        fullScreenButton.updateIconTheme();
        fullScreenButton.addActionListener(e -> switchWindow());

        updateMenuItemStatus(selectedFobMenuItem);

        HDFlowLayout fl = new HDFlowLayout();
        fl.setHgap(ScaleUtil.scale(3));
        controlPanel.setLayout(fl);
        controlPanel.add(CustomBox.createHorizontalGlue());
        controlPanel.add(collectButton);
        controlPanel.add(downloadButton);
        controlPanel.add(backwardButton);
        controlPanel.add(playOrPauseButton);
        controlPanel.add(forwardButton);

        fl = new HDFlowLayout();
        fl.setHgap(ScaleUtil.scale(0));
        volumePanel.setLayout(fl);
        muteButton.setPreferredSize(new HDDimension(30, 30));
        volumePanel.add(muteButton);
        volumePanel.add(volumeSlider);
        controlPanel.add(volumePanel);

        controlPanel.add(speedButton);
        controlPanel.add(fobTimeButton);
        controlPanel.add(options);
        controlPanel.add(fullScreenButton);
        controlPanel.add(CustomBox.createHorizontalGlue());
        controlPanel.addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentResized(java.awt.event.ComponentEvent e) {
                updateControlWidth();
            }
        });
        bottomBox.add(controlPanel);
        globalPanel.add(bottomBox, BorderLayout.SOUTH);
    }

    // 根据实际控件宽度折叠低频操作，避免小窗底部换行后被裁掉。
    private void updateControlWidth() {
        int available = controlPanel.getWidth();
        if (available <= 0) return;
        int needed = ScaleUtil.scale(44);
        for (Component child : controlPanel.getComponents()) {
            if (child == volumePanel)
                needed += muteButton.getPreferredSize().width + volumeSlider.getPreferredSize().width;
            else if (child != downloadButton || !isLocal) needed += child.getPreferredSize().width;
        }
        boolean wide = available >= needed;
        collectButton.setVisible(wide);
        downloadButton.setVisible(wide && !isLocal);
        int compact = needed - collectButton.getPreferredSize().width - (isLocal ? 0 : downloadButton.getPreferredSize().width);
        fobTimeButton.setVisible(available >= compact);
        volumeSlider.setVisible(available >= compact - fobTimeButton.getPreferredSize().width);
    }

    private void initMenu() {
        options.setToolTipText(I18n.getText("player.more"));
        options.setForeground(ThemeManager.target().icon);
        options.updateIconTheme();
        menu.bindToButton(options);
        menu.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent event) {
            }

            public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent event) {
                reveal();
            }

            public void popupMenuCanceled(javax.swing.event.PopupMenuEvent event) {
                reveal();
            }
        });
    }

    // 窄窗中的折叠项始终复用原按钮的状态与动作。
    private void item(CustomButton button) {
        CustomMenuItem option = new CustomMenuItem(button.getToolTipText());
        option.setIcon(button.getIcon());
        option.setForeground(ThemeManager.target().text);
        option.setEnabled(button.isEnabled());
        option.addActionListener(e -> {
            if (button.isEnabled()) button.doClick(0);
        });
        menu.add(option);
    }

    private void item(JPopupMenu target, String icon, String text, Runnable action) {
        CustomMenuItem item = new CustomMenuItem(text);
        item.setIcon(ThemeIcon.load(icon, 17).tint(ThemeManager.target().icon));
        item.setForeground(ThemeManager.target().text);
        item.addActionListener(e -> action.run());
        target.add(item);
    }

    // 随父菜单一起按当前视频重建，悬停或按方向键进入对应选项。
    private void group(String icon, String title, java.util.function.Consumer<JPopupMenu> entries) {
        CustomSubMenu group = new CustomSubMenu(title, icon);
        entries.accept(group.getPopupMenu());
        menu.add(group);
    }

    private void choose(JPopupMenu target, String name, boolean selected, Runnable action) {
        CustomRadioButtonMenuItem option = new CustomRadioButtonMenuItem(name);
        option.setForeground(ThemeManager.target().text);
        option.setSelected(selected);
        option.addActionListener(e -> action.run());
        target.add(option);
    }

    // 请求档位和实际分辨率分开显示，流未协商时保持未知。
    private void rebuildMenu() {
        menu.removeAll();
        if (!collectButton.isVisible()) {
            item(collectButton);
            if (!isLocal) item(downloadButton);
            menu.addSeparator();
        }
        if (!fobTimeButton.isVisible()) group("player.seekInterval", fobTimeButton.getToolTipText(), popup -> {
            for (var option : fobButtonGroup)
                choose(popup, option.getText(), option.isSelected(), () -> option.doClick(0));
        });
        if (!isLocal) group("video.quality", I18n.getText("video.qualityMenu") + "  " + resolution(), popup -> {
            for (int i = 0; i < VideoQuality.NAMES.length; i++) {
                int quality = i;
                choose(popup, VideoQuality.NAMES[i], controller.source().requestedQuality == i,
                        () -> controller.quality(quality));
            }
        });
        if (streams != null && streams.audio.size() > 1)
            group("video.soundtrack", I18n.getText("video.audioTrack"), popup -> {
                for (int i = 0; i < streams.audio.size(); i++) {
                    int index = i;
                    choose(popup, streams.audio.get(i), i == (audioTrack >= 0 ? audioTrack : streams.audioIndex), () -> {
                        audioTrack = index;
                        if (getSession() != null) getSession().selectVideoTrack(true, index);
                    });
                }
            });
        group("video.subtitles", I18n.getText("video.subtitles"), this::subtitleMenu);
        item(menu, fill ? "view.fit" : "video.fill", I18n.getText(fill ? "video.fit" : "video.fill"), () -> canvas.fill(fill = !fill));
        item(menu, "mode.repeatOne", I18n.getText(loop ? "video.loopOff" : "video.loopOn"), () -> {
            loop = !loop;
            if (loop) continuous = false;
        });
        if (queue.hasNext() && !advancing) {
            item(menu, "player.next", I18n.getText("video.next"), this::nextVideo);
            item(menu, "video.autoNext", I18n.getText(continuous ? "video.autoNextOff" : "video.autoNextOn"), () -> {
                continuous = !continuous;
                if (continuous) loop = false;
            });
        }
        item(menu, mini ? "window.restore" : "video.mini", I18n.getText(mini ? "video.restore" : "video.mini"), this::toggleMini);
        menu.addSeparator();
        item(menu, "video.diagnostics", I18n.getText("video.diagnostics"), this::diagnostics);
    }

    // 下一条解析成功后再关闭原会话，失败停留在原视频并允许跳过该条。
    private void nextVideo() {
        if (closed || advancing || !queue.hasNext()) return;
        advancing = true;
        VideoQueue.Entry next = queue.next();
        canvas.status(I18n.getText("video.resolving"), false);
        nextRequest.open(details, next.item, next.file, VideoQuality.playQuality, source -> {
            advancing = false;
            controller.close();
            controller = new VideoController(f, details, source, this);
            mvInfo = source.item;
            isLocal = source.file != null;
            updateDialogTitle(mvInfo.toSimpleString());
            boolean collected = f.hasBeenCollected(mvInfo);
            collectButton.setIcon(ThemeIcon.dye(collected ? hasCollectedIcon : collectIcon, ThemeManager.target().icon));
            collectButton.setToolTipText(I18n.getText(collected ? "player.favorited" : "player.addFavorite"));
            downloadButton.setEnabled(!isLocal);
            updateControlWidth();
            subtitleTicket++;
            subtitles = null;
            streams = null;
            audioTrack = textTrack = -1;
            offsetMillis = 0;
            mediaTime = displayedDuration = 0;
            timeBar.setEnabled(false);
            timeBar.setValue(0);
            currTimeLabel.setText(DEFAULT_TIME);
            durationLabel.display("--:--", f.videoTimeElapsedMode);
            canvas.reset(mvInfo.getCoverImgThumb());
            controller.rebuild();
        }, error -> {
            advancing = false;
            canvas.status(I18n.getText("video.nextFailed"), false);
            reveal();
        });
    }

    private void subtitleMenu(JPopupMenu popup) {
        item(popup, "action.import", I18n.getText("video.subtitleOpen"), this::loadSubtitle);
        item(popup, "video.subtitlesOff", I18n.getText("video.subtitleOff"), () -> selectSubtitle(-1));
        if (streams != null) for (int i = 0; i < streams.subtitles.size(); i++) {
            int index = i;
            choose(popup, streams.subtitles.get(i), textTrack == i, () -> selectSubtitle(index));
        }
        if (subtitles == null) return;
        popup.add(new CustomSeparator());
        for (int size : new int[]{16, 20, 26, 32})
            choose(popup, I18n.getText("video.subtitleSize") + "  " + size, subtitleSize == size, () -> {
                subtitleSize = size;
                updateSubtitles();
            });
        for (int delta : new int[]{-250, 0, 250})
            item(popup, "video.subtitleDelay", I18n.getText("video.subtitleDelay") + "  " + (delta == 0 ? "0" : (offsetMillis + delta)) + " ms", () -> {
                offsetMillis = delta == 0 ? 0 : offsetMillis + delta;
                updateSubtitles();
            });
    }

    private void selectSubtitle(int index) {
        subtitleTicket++;
        textTrack = index;
        subtitles = null;
        if (getSession() != null) getSession().selectVideoTrack(false, index);
        updateSubtitles();
    }

    private void loadSubtitle() {
        File file = PathChooser.openFile(this, I18n.getText("video.subtitleOpen"), "SRT / WebVTT", "srt", "vtt");
        if (file == null) return;
        int ticket = ++subtitleTicket;
        GlobalExecutors.requestExecutor.execute(() -> {
            try {
                SubtitleTrack loaded = SubtitleTrack.read(file.toPath());
                SwingUtilities.invokeLater(() -> {
                    if (ticket != subtitleTicket || closed) return;
                    selectSubtitle(-1);
                    subtitles = loaded;
                    offsetMillis = 0;
                    updateSubtitles();
                });
            } catch (java.io.IOException | RuntimeException error) {
                SwingUtilities.invokeLater(() -> {
                    if (!closed && ticket == subtitleTicket)
                        new ConfirmDialog(this, I18n.getText("video.subtitleError"),
                                I18n.getText("action.ok")).showDialog();
                });
            }
        });
    }

    private void updateSubtitles() {
        canvas.subtitles(subtitles == null ? "" : subtitles.at(Math.round(mediaTime * 1000) - offsetMillis), subtitleSize);
    }

    private String resolution() {
        return streams == null || streams.width <= 0 || streams.height <= 0 ? I18n.getText("common.unknown")
                : streams.width + " × " + streams.height;
    }

    // 摘要仅使用结构化字段，不包含签名地址、文件名和请求头。
    private void diagnostics() {
        VideoDetailsDialog dialog = new VideoDetailsDialog(this, mvInfo.toSimpleString());
        dialog.group("video.source",
                dialog.value("audio.info.sourceType", () -> isLocal ? I18n.getText("audio.info.local")
                        : NetResourceSource.NAMES[mvInfo.getSource()]),
                dialog.value("audio.info.container", () -> streams == null ? null : streams.container),
                dialog.value("audio.info.codec", () -> streams == null ? null : streams.codec),
                dialog.value("video.resolution", this::resolution),
                dialog.value("video.frameRate", () -> streams == null || streams.frameRate.isEmpty()
                        ? null : streams.frameRate + " fps"),
                dialog.value("video.audioTrack", () -> streams == null ? null : String.valueOf(streams.audio.size())),
                dialog.value("audio.info.duration", () -> displayedDuration > 0 ? DurationUtil.format(displayedDuration) : null));
        dialog.group("video.rendering",
                dialog.value("video.decoder", () -> streams == null ? null : streams.decoder),
                dialog.value("video.renderedFps", () -> canvas.paintedFps() > 0
                        ? String.format(java.util.Locale.ROOT, "%.1f fps", canvas.paintedFps()) : null),
                dialog.value("video.firstPaint", () -> canvas.firstPaintMillis() > 0 ? canvas.firstPaintMillis() + " ms" : null));
        dialog.group("audio.info.engine",
                dialog.value("audio.info.engineName", () -> getSession() == null ? null : getSession().getEngineVersion()),
                dialog.value("video.outputPreference", this::outputPreference),
                dialog.value("settings.networkRetries", () -> String.valueOf(controller.retries())),
                dialog.value("video.status", () -> I18n.getText(controller.status().isEmpty()
                        ? "theme.role.playing" : controller.status())));
        dialog.showDialog();
    }

    private String outputPreference() {
        switch (f.getAudioOutputSettings().mode) {
            case WASAPI:
                return I18n.getText("settings.audioWasapi");
            case EXCLUSIVE:
                return I18n.getText("settings.audioExclusive");
            default:
                return I18n.getText("settings.audioAuto");
        }
    }

    // 活动由输入事件决定，鼠标静止和焦点留在按钮上不应永久阻止收起。
    private void trackControls(Component component) {
        component.addMouseListener(controlActivity);
        component.addMouseMotionListener(mouse);
        if (component instanceof Container)
            for (Component child : ((Container) component).getComponents()) trackControls(child);
    }

    private void reveal() {
        if (!fullScreen || closed) return;
        canvas.showControls(true);
        if (hideControls.getInitialDelay() > 0) hideControls.restart();
    }

    public void updateControlDelay() {
        if (hideControls.getInitialDelay() == f.behavior().videoHideMs) return;
        hideControls.stop();
        hideControls.setInitialDelay(f.behavior().videoHideMs);
        reveal();
    }

    public void changeVolume(int delta) {
        if (delta == 0) muteButton.doClick(0);
        else volumeSlider.setValue(volumeSlider.getValue() + delta);
    }

    private void hideControls() {
        if (!fullScreen || closed || hideControls.getInitialDelay() == 0) return;
        if (timeBar.getValueIsAdjusting() || volumeSlider.getValueIsAdjusting()
                || MenuSelectionManager.defaultManager().getSelectedPath().length > 0
                || controlsPressed || bottomBox.getMousePosition(true) != null) {
            hideControls.restart();
            return;
        }
        if (getFocusOwner() != null && bottomBox.isAncestorOf(getFocusOwner())) canvas.requestFocusInWindow();
        canvas.showControls(false);
    }

    public boolean handleKey(KeyEvent event) {
        if (!isActive() || event.getID() != KeyEvent.KEY_PRESSED || event.isConsumed()
                || getFocusOwner() instanceof javax.swing.text.JTextComponent
                || MenuSelectionManager.defaultManager().getSelectedPath().length != 0) return false;
        reveal();
        if (getFocusOwner() instanceof JSlider && (event.getKeyCode() == KeyEvent.VK_LEFT
                || event.getKeyCode() == KeyEvent.VK_RIGHT
                || event.getKeyCode() == KeyEvent.VK_ESCAPE && ((JSlider) getFocusOwner()).getValueIsAdjusting()))
            return false;
        if (event.isControlDown() || event.isAltDown() || event.isMetaDown()) return false;
        switch (event.getKeyCode()) {
            case KeyEvent.VK_ESCAPE:
                if (fullScreen || mini) restoreWindow();
                else close();
                break;
            case KeyEvent.VK_SPACE:
                if (getFocusOwner() instanceof AbstractButton) return false;
                playOrPause();
                break;
            case KeyEvent.VK_LEFT:
                controller.skip(-f.videoForwardOrBackwardTime);
                break;
            case KeyEvent.VK_RIGHT:
                controller.skip(f.videoForwardOrBackwardTime);
                break;
            case KeyEvent.VK_M:
                muteButton.doClick(0);
                break;
            default:
                return false;
        }
        event.consume();
        return true;
    }

    public void switchWindow() {
        if (fullScreen || mini) {
            restoreWindow();
            return;
        }
        previous = getBounds();
        Rectangle screen = getGraphicsConfiguration().getBounds();
        fullScreen = true;
        f.desktopLyricDialog.videoFullscreen(true);
        // 全屏没有透明阴影，关闭逐像素窗口合成，避免每帧额外复制整个窗口。
        setBackground(Color.BLACK);
        fullScreenButton.setThemedIcon(ThemeIcon.load("video.exitFullscreen", 20));
        topPanel.setVisible(false);
        globalPanel.eraseBorder();
        bottomBox.setBackground(ThemeManager.colors().elevated);
        bottomBox.setOpaque(true);
        canvas.overlay(bottomBox);
        setBounds(screen);
        reveal();
    }

    private void toggleMini() {
        if (mini) {
            restoreWindow();
            return;
        }
        if (fullScreen) restoreWindow();
        previous = getBounds();
        Rectangle area = VideoScreen.usable(getGraphicsConfiguration());
        int w = Math.min(ScaleUtil.scale(480), area.width), h = w * 9 / 16;
        mini = true;
        topPanel.setVisible(false);
        bottomBox.setVisible(false);
        globalPanel.eraseBorder();
        setAlwaysOnTop(true);
        setBounds(area.x + area.width - w, area.y + area.height - h, w, h);
    }

    private void restoreWindow() {
        hideControls.stop();
        if (mini) setAlwaysOnTop(false);
        if (fullScreen) {
            setBackground(Colors.TRANSPARENT);
            f.desktopLyricDialog.videoFullscreen(false);
        }
        fullScreen = mini = controlsPressed = false;
        fullScreenButton.setThemedIcon(fullScreenIcon);
        canvas.overlay(null);
        bottomBox.setOpaque(false);
        globalPanel.add(bottomBox, BorderLayout.SOUTH);
        bottomBox.setVisible(true);
        topPanel.setVisible(true);
        globalPanel.initBorder();
        setBounds(VideoScreen.restore(previous, getGraphicsConfiguration()));
        revalidate();
    }

    public void playOrPause() {
        controller.toggle();
    }

    @Override
    public void configure(GstMediaSession session) {
        session.setVolume((double) volumeSlider.getValue() / MAX_VOLUME);
        session.setMute(isMute);
        session.setSpeed(f.currVideoSpeed);
        session.setAudioEffects(f.getAudioEffects());
    }

    public void applyAudioEffects() {
        if (getSession() != null) getSession().setAudioEffects(f.getAudioEffects());
    }

    public void setSpeed(double speed) {
        if (getSession() != null) getSession().setSpeed(speed);
    }

    // 下载 MV
    private void downloadMv() {
        f.multiDownloadMv(Collections.singletonList(mvInfo), true);
    }

    // 更新单选菜单项状态
    private void updateMenuItemStatus(CustomRadioButtonMenuItem menuItem) {
        fobButtonGroup.forEach(mi -> mi.setSelected(mi == menuItem));
    }
}
