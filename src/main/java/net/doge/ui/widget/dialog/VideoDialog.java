package net.doge.ui.widget.dialog;

import net.doge.constant.core.async.GlobalExecutors;
import net.doge.constant.core.lang.I18n;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.constant.core.ui.window.WindowSize;
import net.doge.constant.service.source.NetResourceSource;
import net.doge.entity.core.player.gstreamer.GstMediaSession;
import net.doge.entity.core.ui.UIStyle;
import net.doge.entity.service.NetMvInfo;
import net.doge.exception.media.GstMediaException;
import net.doge.sdk.util.MusicServerUtil;
import net.doge.ui.MainFrame;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.menu.CustomPopupMenu;
import net.doge.ui.widget.menu.CustomRadioButtonMenuItem;
import net.doge.ui.widget.menu.ui.CustomMenuItemUI;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.ui.widget.slider.ui.TimeSliderUI;
import net.doge.util.core.img.ImageUtil;
import net.doge.util.core.log.LogUtil;
import net.doge.util.lmdata.manager.LMIconManager;
import net.doge.util.media.DurationUtil;
import net.doge.util.ui.ColorUtil;
import net.doge.util.ui.ScaleUtil;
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
public class VideoDialog extends AbstractTitledDialog {
    private final String DEFAULT_TIME = "00:00";
    private final int TIME_BAR_MIN = 0;
    private final int TIME_BAR_MAX = 0x3f3f3f3f;
    private final int MAX_VOLUME = 100;
    private final int mediaCanvasWidth;
    private final int mediaCanvasHeight;

    private final String FORWARD_TIP = I18n.getText("forwTip");
    private final String BACKWARD_TIP = I18n.getText("backwTip");
    private final String PLAY_TIP = I18n.getText("playTip");
    private final String PAUSE_TIP = I18n.getText("pauseTip");
    private final String SOUND_TIP = I18n.getText("soundTip");
    private final String MUTE_TIP = I18n.getText("muteTip");
    private final String COLLECT_TIP = I18n.getText("collectTip");
    private final String COLLECTED_TIP = I18n.getText("collectedTip");
    private final String DOWNLOAD_TIP = I18n.getText("downloadTip");
    private final String SPEED_TIP = I18n.getText("playbackSpeed");
    private final String FOB_TIME_TIP = I18n.getText("fobTimeTip");
    private final String FULL_SCREEN_TIP = I18n.getText("fullScreenTip");

    private final String COLLECT_SUCCESS_MSG = I18n.getText("collectSuccessMsg");
    private final String CANCEL_COLLECTION_SUCCESS_MSG = I18n.getText("cancelCollectionSuccessMsg");
    private final String ERROR_MSG = I18n.getText("videoErrorMsg");

    // 播放图标
    private final ImageIcon playIcon = LMIconManager.getIcon("control.play");
    // 暂停图标
    private final ImageIcon pauseIcon = LMIconManager.getIcon("control.pause");
    // 声音图标
    private final ImageIcon soundIcon = LMIconManager.getIcon("control.sound");
    // 静音图标
    private final ImageIcon muteIcon = LMIconManager.getIcon("control.mute");
    // 未收藏图标
    private final ImageIcon collectIcon = LMIconManager.getIcon("control.collect");
    // 已收藏图标
    private final ImageIcon hasCollectedIcon = LMIconManager.getIcon("control.collected");
    // 下载图标
    private final ImageIcon downloadIcon = LMIconManager.getIcon("control.download");
    // 播放速度图标
    private final ImageIcon speedIcon = LMIconManager.getIcon("control.rate");
    // 全屏图标
    private final ImageIcon fullScreenIcon = LMIconManager.getIcon("control.fullScreen");
    // 快退图标
    private final ImageIcon backwIcon = LMIconManager.getIcon("control.backw");
    // 快进图标
    private final ImageIcon forwIcon = LMIconManager.getIcon("control.forw");
    // 快进快退时间图标
    private final ImageIcon fobTimeIcon = LMIconManager.getIcon("control.fobTime");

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
    private final String SECONDS = I18n.getText("seconds");
    private final CustomRadioButtonMenuItem[] fobTimeMenuItems = {
            new CustomRadioButtonMenuItem("5" + SECONDS),
            new CustomRadioButtonMenuItem("10" + SECONDS),
            new CustomRadioButtonMenuItem("15" + SECONDS),
            new CustomRadioButtonMenuItem("20" + SECONDS),
            new CustomRadioButtonMenuItem("25" + SECONDS),
            new CustomRadioButtonMenuItem("30" + SECONDS),
            new CustomRadioButtonMenuItem("45" + SECONDS),
            new CustomRadioButtonMenuItem("60" + SECONDS)
    };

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
    private final Font globalFont = Fonts.NORMAL;

    private final NetMvInfo mvInfo;

    public VideoDialog(NetMvInfo mvInfo, String dest, MainFrame f) {
        super(f, mvInfo.toSimpleString());
        this.isLocal = dest != null;
        this.mvInfo = mvInfo;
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
        FontMetrics m = durationLabel.getFontMetrics(globalFont);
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
                    video.getElement(), f.getAudioOutputSettings(), f.getMediaNetworkSettings(), null, null, adaptive);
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
            new TipDialog(f, ERROR_MSG, true).showDialog();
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
                MusicServerUtil.fillMvInfo(mvInfo, false);
                String newUri = mvInfo.getPlayUrl();
                SwingUtilities.invokeLater(() -> reopenVideo(session, newUri, session.usesAdaptivePipeline()));
            } catch (RuntimeException error) {
                LogUtil.error("刷新 GStreamer 视频链接失败", error);
                SwingUtilities.invokeLater(() -> {
                    if (session != mp) return;
                    closeButton.doClick();
                    new TipDialog(f, ERROR_MSG, true).showDialog();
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
            new TipDialog(f, ERROR_MSG, true).showDialog();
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
        UIStyle style = UIStyleStorage.currUIStyle;
        Color textColor = style.getTextColor();
        Color timeBarColor = style.getTimeBarColor();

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
        timeBar.setUI(new TimeSliderUI(timeBar, timeBarColor, timeBarColor, f, () -> mp, true));      // 自定义进度条 UI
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

    // 控制面板
    private void initControlPanel() {
        Color iconColor = UIStyleStorage.currUIStyle.getIconColor();
        Color sliderColor = UIStyleStorage.currUIStyle.getSliderColor();

        playOrPauseButton.setToolTipText(PLAY_TIP);
        playOrPauseButton.setIcon(ImageUtil.dye(pauseIcon, iconColor));
        playOrPauseButton.addActionListener(e -> playOrPause());
        // 快退
        backwardButton.setToolTipText(BACKWARD_TIP);
        backwardButton.updateIconStyle();
        backwardButton.addActionListener(e -> {
            if (mp != null) mp.seek(mp.getPositionSeconds() - f.videoForwardOrBackwardTime);
        });
        backwardButton.setVisible(f.showFobButton);
        // 快进
        forwardButton.setToolTipText(FORWARD_TIP);
        forwardButton.updateIconStyle();
        forwardButton.addActionListener(e -> {
            if (mp != null) mp.seek(mp.getPositionSeconds() + f.videoForwardOrBackwardTime);
        });
        forwardButton.setVisible(f.showFobButton);
        // 静音
        muteButton.setToolTipText(SOUND_TIP);
        muteButton.setIcon(ImageUtil.dye(soundIcon, iconColor));
        muteButton.addActionListener(e -> {
            if (isMute = !isMute) {
                muteButton.setToolTipText(MUTE_TIP);
                muteButton.setIcon(ImageUtil.dye(muteIcon, iconColor));
            } else {
                muteButton.setToolTipText(SOUND_TIP);
                muteButton.setIcon(ImageUtil.dye(soundIcon, iconColor));
            }
            if (mp != null) mp.setMute(isMute);
        });
        // 音量调节滑动条
        volumeSlider.setUI(new TimeSliderUI(volumeSlider, sliderColor, sliderColor, f, () -> mp, false));
        volumeSlider.setPreferredSize(new HDDimension(100, 20));
        volumeSlider.setMaximum(MAX_VOLUME);
        volumeSlider.addChangeListener(e -> {
            if (mp != null) mp.setVolume((float) volumeSlider.getValue() / MAX_VOLUME);
            if (!isMute) return;
            muteButton.setToolTipText(SOUND_TIP);
            muteButton.setIcon(ImageUtil.dye(soundIcon, iconColor));
            if (mp != null) mp.setMute(isMute = false);
        });
        // 收藏
        collectButton.setToolTipText(COLLECT_TIP);
        collectButton.setIcon(ImageUtil.dye(f.hasBeenCollected(mvInfo) ? hasCollectedIcon : collectIcon, iconColor));
        collectButton.addActionListener(e -> {
            if (!f.hasBeenCollected(mvInfo)) {
                // 加载 MV 基本信息
                mvInfo.setInvokeLater(() -> f.updateRenderer(f.collectionList));
                GlobalExecutors.requestExecutor.execute(() -> MusicServerUtil.fillMvDetail(mvInfo));
                f.mvCollectionModel.add(0, mvInfo);
                collectButton.setToolTipText(COLLECTED_TIP);
                collectButton.setIcon(ImageUtil.dye(hasCollectedIcon, iconColor));
                new TipDialog(f, COLLECT_SUCCESS_MSG, true).showDialog();
            } else {
                f.mvCollectionModel.removeElement(mvInfo);
                collectButton.setToolTipText(COLLECT_TIP);
                collectButton.setIcon(ImageUtil.dye(collectIcon, iconColor));
                new TipDialog(f, CANCEL_COLLECTION_SUCCESS_MSG, true).showDialog();
            }
        });
        // 下载
        downloadButton.setEnabled(!isLocal || !mvInfo.isMp4PlayFormat());
        downloadButton.setToolTipText(DOWNLOAD_TIP);
        downloadButton.setIcon(ImageUtil.dye(downloadIcon, iconColor));
        downloadButton.setDisabledIcon(ImageUtil.dye(downloadIcon, ColorUtil.darker(iconColor)));
        downloadButton.addActionListener(e -> downloadMv());
        speedButton.setForeground(iconColor);
        speedButton.setToolTipText(SPEED_TIP);
        speedButton.updateIconStyle();
        speedButton.addActionListener(e -> {
            SpeedDialog dialog = new SpeedDialog(f, this, speedButton);
            dialog.showDialog();
        });
        // 快进/快退时间
        fobTimePopupMenu = new CustomPopupMenu(f);
        CustomRadioButtonMenuItem selectedFobMenuItem = null;
        for (CustomRadioButtonMenuItem menuItem : fobTimeMenuItems) {
            Color textColor = UIStyleStorage.currUIStyle.getTextColor();
            menuItem.setForeground(textColor);
            menuItem.setUI(new CustomMenuItemUI());
            int time = Integer.parseInt(menuItem.getText().replace(SECONDS, ""));
            if (time == f.videoForwardOrBackwardTime) selectedFobMenuItem = menuItem;
            menuItem.addActionListener(e -> {
                f.videoForwardOrBackwardTime = time;
                updateMenuItemStatus(menuItem);
            });
            fobButtonGroup.add(menuItem);
            fobTimePopupMenu.add(menuItem);
        }
        fobTimeButton.setForeground(iconColor);
        fobTimeButton.setToolTipText(FOB_TIME_TIP);
        fobTimeButton.updateIconStyle();
        fobTimePopupMenu.bindToButton(fobTimeButton);
        fullScreenButton.setForeground(iconColor);
        fullScreenButton.setToolTipText(FULL_SCREEN_TIP);
        fullScreenButton.updateIconStyle();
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
        playOrPauseButton.setIcon(ImageUtil.dye(playing ? pauseIcon : playIcon, UIStyleStorage.currUIStyle.getIconColor()));
        playOrPauseButton.setToolTipText(playing ? PAUSE_TIP : PLAY_TIP);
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
