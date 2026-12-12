package net.doge.ui.playback;

import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.widget.dialog.TipDialog;
import net.doge.app.GlobalExecutors;
import net.doge.i18n.I18n;
import net.doge.ui.typography.Fonts;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.shell.WindowSize;
import net.doge.catalog.source.NetResourceSource;
import net.doge.playback.engine.gstreamer.GstMediaSession;
import net.doge.ui.theme.Theme;
import net.doge.catalog.model.NetMvInfo;
import net.doge.playback.engine.gstreamer.GstMediaException;
import net.doge.catalog.detail.ResourceDetails;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.menu.CustomPopupMenu;
import net.doge.ui.widget.menu.CustomRadioButtonMenuItem;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.infra.log.LogUtil;
import net.doge.util.media.DurationUtil;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.ScaleUtil;
import org.freedesktop.gstreamer.swing.GstVideoComponent;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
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
public class VideoDialog extends AbstractTitledDialog<MainFrame> {
    private final String DEFAULT_TIME = "00:00";
    private final int TIME_BAR_MIN = 0;
    private final int TIME_BAR_MAX = 0x3f3f3f3f;
    private final int MAX_VOLUME = 100;
    private final int mediaCanvasWidth;
    private final int mediaCanvasHeight;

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

    private final CustomPanel videoPanel = new CustomPanel(new BorderLayout());

    // 进度条面板
    private final CustomPanel progressPanel = new CustomPanel();
    private final CustomSlider timeBar = new CustomSlider();
    private final CustomLabel currTimeLabel = new CustomLabel(DEFAULT_TIME);
    private final CustomLabel durationLabel = new CustomLabel(DEFAULT_TIME);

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
    private int tryTime;
    private final boolean isLocal;
    private boolean fullScreen;
    private String uri;

    private final int x = 0x3f3f3f3f;
    private final int y = 0x3f3f3f3f;

    private volatile GstMediaSession mp;
    private boolean videoPlayRequested;

    // 全局字体

    private final NetMvInfo mvInfo;
    private final ResourceDetails details;

    public VideoDialog(NetMvInfo mvInfo, String dest, MainFrame f, ResourceDetails details) {
        super(f, mvInfo.toSimpleString());
        this.isLocal = dest != null;
        this.mvInfo = mvInfo;
        this.details = details;
        this.uri = isLocal ? dest : mvInfo.getPlayUrl();

        mediaCanvasWidth = WindowSize.VIDEO_DIMENSIONS[f.windowSize][0];
        mediaCanvasHeight = WindowSize.VIDEO_DIMENSIONS[f.windowSize][1];

        try {
            GstMediaSession.initialize();
            initUI();
        } catch (RuntimeException failure) {
            dispose();
            throw failure;
        }
    }

    private void initUI() {
        // 取消桌面歌词置顶避免遮挡视线
        f.desktopLyricDialog.setAlwaysOnTop(false);

        // 保持在屏幕正中间
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (fullScreen) return;
                if (x == 0x3f3f3f3f && y == 0x3f3f3f3f) setLocationRelativeTo(null);
                else setLocation(x, y);
                currTimeLabel.revalidate();
                timeBar.setPreferredSize(new Dimension(getWidth() - 2 * pixels - currTimeLabel.getPreferredSize().width - durationLabel.getPreferredSize().width - ScaleUtil.scale(20 * 2), ScaleUtil.scale(30)));
                setSize(mediaCanvasWidth + 2 * pixels, mediaCanvasHeight + topPanel.getHeight() + bottomBox.getHeight() - ScaleUtil.scale(2) + 2 * pixels);
            }
        });

        setSize(mediaCanvasWidth + 2 * pixels, mediaCanvasHeight + 2 * pixels);

        initTitleBar();
        globalPanel.add(videoPanel, BorderLayout.CENTER);
        initView();
        initTimeBar();
        initControlPanel();
        volumeSlider.setValue(f.volumeSlider.getValue());
        playVideo();

        updateBgImg();
    }

    public void showDialog() {
        setVisible(true);
    }

    // 更新时间标签
    private void updateTimeLabel() {
        // 设置当前播放时间标签的最佳大小，避免导致进度条长度发生变化！
        String t = durationLabel.getText().replaceAll("[1-9]", "0");
        FontMetrics m = durationLabel.getFontMetrics(Fonts.NORMAL);
        Dimension d = new Dimension(m.stringWidth(t) + ScaleUtil.scale(40), durationLabel.getHeight());
        currTimeLabel.setPreferredSize(d);
        durationLabel.setPreferredSize(d);
    }

    // 使用 Swing 视频输出组件，画面随窗口调整并保持原始宽高比
    private void initView() {
        initView(false);
    }

    private void initView(boolean adaptive) {
        GstVideoComponent video = new GstVideoComponent();
        video.setKeepAspect(true);
        GstMediaSession session;
        try {
            String source = isLocal ? new File(uri).toURI().toString() : uri;
            session = new GstMediaSession(source, !isLocal && mvInfo.getSource() == NetResourceSource.BI,
                    video.getElement(), f.getAudioOutputSettings(), f.getMediaNetworkSettings(), null, null, adaptive, SwingUtilities::invokeLater);
        } catch (RuntimeException failure) {
            video.getElement().dispose();
            throw failure;
        }
        mp = session;
        MouseAdapter videoClicks = new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (fullScreen && SwingUtilities.isRightMouseButton(e)
                        || e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) switchWindow();
            }
        };
        video.addMouseListener(videoClicks);
        for (Component child : video.getComponents()) child.addMouseListener(videoClicks);
        videoPanel.removeAll();
        videoPanel.add(video, BorderLayout.CENTER);
        videoPanel.revalidate();
        videoPanel.repaint();

        session.setListener(new GstMediaSession.Listener() {
            @Override
            public void timeChanged(double position, double duration, double buffered) {
                if (session != mp) return;
                timeBar.repaint();
                if (duration <= 0) return;
                if (!timeBar.getValueIsAdjusting())
                    timeBar.setValue((int) (Math.min(1, position / duration) * TIME_BAR_MAX));
                if (Math.abs(duration - displayedDuration) < 0.05) return;
                displayedDuration = duration;
                if (!f.videoTimeElapsedMode) currTimeLabel.setText(DurationUtil.format(duration));
                durationLabel.setText(DurationUtil.format(duration));
                updateTimeLabel();
            }

            @Override
            public void ended() {
                if (session != mp) return;
                session.pause();
                session.seek(0);
                updatePlayButton(false);
                timeBar.setValue(0);
            }

            @Override
            public void failed(GstMediaException failure) {
                if (session == mp) handleVideoError(session, failure);
            }
        });
        session.prepare();
    }

    // 链接刷新在后台进行，关闭窗口后丢弃请求和旧管线事件
    private void handleVideoError(GstMediaSession session, GstMediaException failure) {
        LogUtil.error("GStreamer 视频播放失败", failure);
        boolean refresh = !isLocal && failure.getKind() == GstMediaException.Kind.NETWORK;
        boolean reopen = failure.getKind() == GstMediaException.Kind.OUTPUT;
        if (refresh && session.needsAdaptivePipeline()) {
            reopenVideo(session, uri, true);
            return;
        }
        if (++tryTime > (refresh ? f.getMediaNetworkSettings().retries : 2) || !refresh && !reopen) {
            closeButton.doClick();
            new TipDialog(f, I18n.getText("videoErrorMsg"), true).showDialog();
            return;
        }
        if (!refresh || tryTime == 1) {
            reopenVideo(session, uri, session.usesAdaptivePipeline());
            return;
        }
        GlobalExecutors.requestExecutor.execute(() -> {
            if (session != mp) return;
            try {
                mvInfo.setPlayUrl("");
                details.fillMvInfo(mvInfo, false);
                String newUri = mvInfo.getPlayUrl();
                SwingUtilities.invokeLater(() -> reopenVideo(session, newUri, session.usesAdaptivePipeline()));
            } catch (RuntimeException error) {
                LogUtil.error("刷新 GStreamer 视频链接失败", error);
                SwingUtilities.invokeLater(() -> {
                    if (session != mp) return;
                    closeButton.doClick();
                    new TipDialog(f, I18n.getText("videoErrorMsg"), true).showDialog();
                });
            }
        });
    }

    private void reopenVideo(GstMediaSession previous, String source, boolean adaptive) {
        if (mp != previous) return;
        double position = previous.getPositionSeconds();
        previous.close();
        mp = null;
        try {
            uri = source;
            displayedDuration = 0;
            initView(adaptive);
            configureAudio();
            mp.restorePlayback(position, videoPlayRequested);
        } catch (RuntimeException error) {
            LogUtil.error("重新初始化 GStreamer 视频失败", error);
            closeButton.doClick();
            new TipDialog(f, I18n.getText("videoErrorMsg"), true).showDialog();
        }
    }

    public GstMediaSession getSession() {
        return mp;
    }

    // 热插拔时由当前媒体会话重建输出，保留画面、进度和暂停状态
    public void audioDevicesChanged() {
        GstMediaSession session = mp;
        if (session != null) session.audioDevicesChanged();
    }

    public void restoreAudioDevice(String deviceId) {
        GstMediaSession session = mp;
        if (session != null) session.restoreAudioDevice(deviceId);
    }

    // 切换音频端点时重新建立视频管线并恢复进度和暂停状态
    public void refreshAudioOutput() {
        GstMediaSession previous = mp;
        if (previous == null) return;
        double position = previous.getPositionSeconds();
        boolean playing = videoPlayRequested;
        previous.close();
        mp = null;
        try {
            initView(previous.usesAdaptivePipeline());
            configureAudio();
            mp.restorePlayback(position, playing);
            updatePlayButton(playing);
        } catch (RuntimeException failure) {
            LogUtil.error("重新打开 MV 音频输出失败", failure);
            closeButton.doClick();
        }
    }

    @Override
    public void dispose() {
        GstMediaSession session = mp;
        mp = null;
        if (session != null) session.close();
        f.desktopLyricDialog.setAlwaysOnTop(f.desktopLyricOnTop);
        super.dispose();
    }

    private double getDurationSeconds() {
        GstMediaSession session = mp;
        return session == null ? 0 : session.getDurationSeconds();
    }

    // 进度条
    private void initTimeBar() {
        Theme theme = ThemeManager.displayed();
        Color textColor = theme.getTextColor();

        currTimeLabel.setForeground(textColor);
        durationLabel.setForeground(textColor);

        currTimeLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        durationLabel.setHorizontalAlignment(SwingConstants.LEFT);

        int bw = 10;
        currTimeLabel.setBorder(new HDEmptyBorder(0, 0, 0, bw));
        durationLabel.setBorder(new HDEmptyBorder(0, bw, 0, 0));
        updateTimeLabel();

        // 当前播放时间
        currTimeLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        currTimeLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                f.videoTimeElapsedMode = !f.videoTimeElapsedMode;
                // 更新当前播放时间
                int val = timeBar.getValue();
                double t = (double) (f.videoTimeElapsedMode ? val : TIME_BAR_MAX - val) / TIME_BAR_MAX * getDurationSeconds();
                currTimeLabel.setText(DurationUtil.format(t));
            }
        });

        timeBar.setMinimum(TIME_BAR_MIN);
        timeBar.setMaximum(TIME_BAR_MAX);
        timeBar.setValue(TIME_BAR_MIN);
        timeBar.setUI(TimeSliderUI.video(timeBar, f, () -> mp));      // 自定义进度条 UI
        // 拖动播放时间条
        timeBar.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                double t = (double) timeBar.getValue() / TIME_BAR_MAX * getDurationSeconds();
                if (mp != null) mp.seek(t);
            }
        });
        // 改变时间条的值，当前时间标签的值随之改变
        timeBar.addChangeListener(e -> {
            int val = timeBar.getValue();
            double t = (double) (f.videoTimeElapsedMode ? val : TIME_BAR_MAX - val) / TIME_BAR_MAX * getDurationSeconds();
            currTimeLabel.setText(DurationUtil.format(t));
        });
        // 设置进度条最佳大小
        progressPanel.setLayout(new BoxLayout(progressPanel, BoxLayout.X_AXIS));
        progressPanel.add(currTimeLabel);
        progressPanel.add(timeBar);
        progressPanel.add(durationLabel);
        bottomBox.add(progressPanel);
    }

    // 切换语言时只改单位，跳转时间仍由秒数控制
    public void refreshSeekLabels() {
        for (int i = 0; i < fobButtonGroup.size(); i++)
            fobButtonGroup.get(i).setText(SEEK_INTERVALS[i] + I18n.getText("seconds"));
    }

    // 控制面板
    private void initControlPanel() {
        Color iconColor = ThemeManager.target().icon;

        playOrPauseButton.setToolTipText(I18n.getText("playTip"));
        playOrPauseButton.setIcon(ThemeIcon.dye(pauseIcon, iconColor));
        playOrPauseButton.addActionListener(e -> playOrPause());
        // 快退
        backwardButton.setToolTipText(I18n.getText("backwTip"));
        backwardButton.updateIconTheme();
        backwardButton.addActionListener(e -> {
            if (mp != null) mp.seek(mp.getPositionSeconds() - f.videoForwardOrBackwardTime);
        });
        backwardButton.setVisible(f.showFobButton);
        // 快进
        forwardButton.setToolTipText(I18n.getText("forwTip"));
        forwardButton.updateIconTheme();
        forwardButton.addActionListener(e -> {
            if (mp != null) mp.seek(mp.getPositionSeconds() + f.videoForwardOrBackwardTime);
        });
        forwardButton.setVisible(f.showFobButton);
        // 静音
        muteButton.setToolTipText(I18n.getText("soundTip"));
        muteButton.setIcon(ThemeIcon.dye(soundIcon, iconColor));
        muteButton.addActionListener(e -> {
            if (isMute = !isMute) {
                muteButton.setToolTipText(I18n.getText("muteTip"));
                muteButton.setIcon(ThemeIcon.dye(muteIcon, iconColor));
            } else {
                muteButton.setToolTipText(I18n.getText("soundTip"));
                muteButton.setIcon(ThemeIcon.dye(soundIcon, iconColor));
            }
            if (mp != null) mp.setMute(isMute);
        });
        // 音量调节滑动条
        volumeSlider.setUI(TimeSliderUI.volume(volumeSlider, f, true));
        volumeSlider.setPreferredSize(new HDDimension(100, 20));
        volumeSlider.setMaximum(MAX_VOLUME);
        volumeSlider.addChangeListener(e -> {
            if (mp != null) mp.setVolume((float) volumeSlider.getValue() / MAX_VOLUME);
            if (!isMute) return;
            muteButton.setToolTipText(I18n.getText("soundTip"));
            muteButton.setIcon(ThemeIcon.dye(soundIcon, iconColor));
            if (mp != null) mp.setMute(isMute = false);
        });
        // 收藏
        collectButton.setToolTipText(I18n.getText("collectTip"));
        collectButton.setIcon(ThemeIcon.dye(f.hasBeenCollected(mvInfo) ? hasCollectedIcon : collectIcon, iconColor));
        collectButton.addActionListener(e -> {
            if (!f.hasBeenCollected(mvInfo)) {
                // 加载 MV 基本信息
                mvInfo.setInvokeLater(() -> f.updateRenderer(f.collectionList));
                GlobalExecutors.requestExecutor.execute(() -> details.fillMvDetail(mvInfo));
                f.mvCollectionModel.add(0, mvInfo);
                collectButton.setToolTipText(I18n.getText("collectedTip"));
                collectButton.setIcon(ThemeIcon.dye(hasCollectedIcon, iconColor));
                new TipDialog(f, I18n.getText("collectSuccessMsg"), true).showDialog();
            } else {
                f.mvCollectionModel.removeElement(mvInfo);
                collectButton.setToolTipText(I18n.getText("collectTip"));
                collectButton.setIcon(ThemeIcon.dye(collectIcon, iconColor));
                new TipDialog(f, I18n.getText("cancelCollectionSuccessMsg"), true).showDialog();
            }
        });
        // 下载
        downloadButton.setEnabled(!isLocal || !mvInfo.isMp4PlayFormat());
        downloadButton.setToolTipText(I18n.getText("downloadTip"));
        downloadButton.setIcon(ThemeIcon.dye(downloadIcon, iconColor));
        downloadButton.setDisabledIcon(ThemeIcon.dye(downloadIcon, ColorUtil.darker(iconColor)));
        downloadButton.addActionListener(e -> downloadMv());
        speedButton.setForeground(iconColor);
        speedButton.setToolTipText(I18n.getText("playbackSpeed"));
        speedButton.updateIconTheme();
        speedButton.addActionListener(e -> {
            SpeedDialog dialog = new SpeedDialog(f, this, speedButton);
            dialog.showDialog();
        });
        // 快进/快退时间
        fobTimePopupMenu = new CustomPopupMenu(f);
        CustomRadioButtonMenuItem selectedFobMenuItem = null;
        for (int time : SEEK_INTERVALS) {
            CustomRadioButtonMenuItem menuItem = new CustomRadioButtonMenuItem(time + I18n.getText("seconds"));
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
        fobTimeButton.setToolTipText(I18n.getText("fobTimeTip"));
        fobTimeButton.updateIconTheme();
        fobTimePopupMenu.bindToButton(fobTimeButton);
        fullScreenButton.setForeground(iconColor);
        fullScreenButton.setToolTipText(I18n.getText("fullScreenTip"));
        fullScreenButton.updateIconTheme();
        fullScreenButton.addActionListener(e -> toFullScreen());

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
        volumePanel.add(muteButton);
        volumePanel.add(volumeSlider);
        controlPanel.add(volumePanel);

        controlPanel.add(speedButton);
        controlPanel.add(fobTimeButton);
        controlPanel.add(fullScreenButton);
        controlPanel.add(CustomBox.createHorizontalGlue());
        bottomBox.add(controlPanel);
        globalPanel.add(bottomBox, BorderLayout.SOUTH);
    }

    public void switchWindow() {
        if (fullScreen) restoreWindow();
        else toFullScreen();
    }

    private void toFullScreen() {
        fullScreen = true;
        Dimension ss = Toolkit.getDefaultToolkit().getScreenSize();
        topPanel.setVisible(false);
        bottomBox.setVisible(false);
        globalPanel.eraseBorder();
        setBounds(0, 0, ss.width, ss.height);
    }

    private void restoreWindow() {
        setSize(mediaCanvasWidth + 2 * pixels, mediaCanvasHeight + topPanel.getHeight() + bottomBox.getHeight() - ScaleUtil.scale(2) + 2 * pixels);
        fullScreen = false;
        topPanel.setVisible(true);
        bottomBox.setVisible(true);
        globalPanel.initBorder();
    }

    private void playVideo() {
        configureAudio();
        if (mp == null) return;
        mp.play();
        updatePlayButton(true);
    }

    private void configureAudio() {
        GstMediaSession session = mp;
        if (session == null) return;
        session.setVolume((double) volumeSlider.getValue() / MAX_VOLUME);
        session.setMute(isMute);
        session.setSpeed(f.currVideoSpeed);
        session.setAudioEffects(f.getAudioEffects());
    }

    public void playOrPause() {
        GstMediaSession session = mp;
        if (session == null) return;
        if (videoPlayRequested) {
            session.pause();
            updatePlayButton(false);
        } else {
            session.play();
            updatePlayButton(true);
        }
    }

    // 将当前音效应用于正在播放的 MV
    public void applyAudioEffects() {
        GstMediaSession session = mp;
        if (session != null) session.setAudioEffects(f.getAudioEffects());
    }

    public void setSpeed(double speed) {
        GstMediaSession session = mp;
        if (session != null) session.setSpeed(speed);
    }

    private void updatePlayButton(boolean playing) {
        videoPlayRequested = playing;
        playOrPauseButton.setIcon(ThemeIcon.dye(playing ? pauseIcon : playIcon, ThemeManager.target().icon));
        playOrPauseButton.setToolTipText(playing ? I18n.getText("pauseTip") : I18n.getText("playTip"));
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
