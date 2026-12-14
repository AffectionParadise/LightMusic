package net.doge.ui.shell;

import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.core.PopupPlacement;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.playback.PlaybackTransportLayout;
import net.doge.ui.shell.navigation.ChangePaneButton;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.menu.CustomSeparator;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.popup.PopupMotion;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.ui.playback.TimeSliderUI;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 托盘使用独立的可聚焦窗口，主窗口隐藏或处于迷你模式时仍可控制播放。
final class TrayMenu extends CustomPanel {
    private final MainFrame frame;
    private final ChangePaneButton track = new ChangePaneButton();
    private final CustomButton previous = new CustomButton(), playback = new CustomButton(), next = new CustomButton();
    private final CustomButton mute = new CustomButton();
    private final CustomSlider volume = new CustomSlider();
    private final CustomLabel level = new CustomLabel();
    private final CustomButton desktopLock = new CustomButton(), desktopRestore = new CustomButton();
    private final CustomLabel lyricTitle = new CustomLabel();
    private final CustomCheckBox lyrics = new CustomCheckBox();
    private final CustomButton open = new CustomButton(), quit = new CustomButton();
    private JDialog popup;
    private boolean transparent, closing;
    private int directionX, directionY;
    private final PopupMotion motion = new PopupMotion(this::repaint, open -> {
        if (!open && popup != null) popup.setVisible(false);
    });

    TrayMenu(MainFrame frame, Runnable restore, Runnable exit) {
        this.frame = frame;
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(new HDEmptyBorder(12, 14, 10, 14));
        track.setBorder(new HDEmptyBorder(3, 4, 3, 4));
        track.setFocusable(true);
        track.addActionListener(e -> runAndHide(restore));
        CustomPanel title = new CustomPanel(new BorderLayout());
        title.add(track);
        row(title, 56);
        CustomPanel transport = new CustomPanel(new PlaybackTransportLayout());
        bind(transport, previous, frame.lastButton, 40);
        bind(transport, playback, frame.playOrPauseButton, 48);
        bind(transport, next, frame.nextButton, 40);
        row(transport, 54);

        CustomPanel sound = new CustomPanel(new BorderLayout(scale(6), 0));
        mute.setFocusable(true);
        mute.setPreferredSize(new HDDimension(34, 34));
        mute.addActionListener(e -> frame.muteButton.doClick(0));
        volume.setModel(frame.volumeSlider.getModel());
        volume.setUI(TimeSliderUI.volume(volume));
        volume.setFocusable(true);
        volume.addChangeListener(e -> updateLevel());
        level.setHorizontalAlignment(SwingConstants.RIGHT);
        level.setFont(Fonts.NORMAL_TINY);
        level.setPreferredSize(new HDDimension(44, 30));
        sound.add(mute, BorderLayout.WEST);
        sound.add(volume, BorderLayout.CENTER);
        sound.add(level, BorderLayout.EAST);
        row(sound, 40);
        row(new CustomSeparator(), 12);

        CustomPanel desktop = new CustomPanel(new BorderLayout(scale(8), 0));
        desktop.setBorder(new HDEmptyBorder(0, 5, 0, 2));
        lyricTitle.setLabelFor(lyrics);
        lyricTitle.setHorizontalAlignment(SwingConstants.LEADING);
        lyricTitle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        lyricTitle.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event)) lyrics.doClick(0);
            }
        });
        lyrics.addActionListener(e -> frame.toggleDesktopLyrics());
        desktop.add(lyricTitle, BorderLayout.CENTER);
        desktop.add(lyrics, BorderLayout.EAST);
        row(desktop, 38);
        command(desktopLock, () -> frame.setDesktopLocked(!frame.desktopLyricLocked));
        command(desktopRestore, frame.desktopLyricDialog::recenter);
        row(new CustomSeparator(), 12);
        command(open, restore);
        command(quit, exit);
        frame.muteButton.addPropertyChangeListener("icon", e -> updateLevel());
        frame.playOrPauseButton.addPropertyChangeListener("icon", e -> playback.setIcon(frame.playOrPauseButton.getIcon()));
        frame.playOrPauseButton.addPropertyChangeListener(JComponent.TOOL_TIP_TEXT_KEY, e -> playback.setToolTipText(frame.playOrPauseButton.getToolTipText()));
        frame.changePaneButton.addPropertyChangeListener("icon", e -> track.setIcon(frame.changePaneButton.getIcon()));
        refresh();
    }

    // 菜单行与其他面板统一使用按显示比例换算的点击区域。
    void cancelDrag() {
        volume.cancelDrag();
    }

    private void row(JComponent child, int height) {
        child.setAlignmentX(LEFT_ALIGNMENT);
        child.setMaximumSize(new Dimension(Integer.MAX_VALUE, scale(height)));
        child.setPreferredSize(new HDDimension(250, height));
        add(child);
    }

    private void bind(Container group, CustomButton button, CustomButton action, int size) {
        button.setPreferredSize(new HDDimension(size, size));
        button.setFocusable(true);
        button.addActionListener(e -> action.doClick(0));
        button.setEnabled(action.isEnabled());
        action.addPropertyChangeListener("enabled", e -> button.setEnabled(action.isEnabled()));
        group.add(button);
    }

    private void command(CustomButton button, Runnable action) {
        button.setHorizontalAlignment(SwingConstants.LEADING);
        button.setIconTextGap(scale(12));
        button.setFocusable(true);
        button.addActionListener(e -> runAndHide(action));
        button.setParentHighlight(true);
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (button.isEnabled()) motion.highlight(button.getBounds(), true);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                SwingUtilities.invokeLater(() -> {
                    if (!isShowing() || closing) return;
                    Point p = getMousePosition();
                    Component child = p == null ? null : getComponentAt(p);
                    if (child != open && child != quit && child != desktopLock && child != desktopRestore)
                        motion.highlight(null, false);
                });
            }
        });
        row(button, 36);
    }

    private void runAndHide(Runnable action) {
        hideMenu();
        action.run();
    }

    // 关闭桌面歌词窗口时同步开关，无须重新打开菜单。
    void setDesktopLyrics(boolean enabled) {
        lyrics.setSelected(enabled);
    }

    void updateTrack(String title, String artist, String status) {
        track.setTrackText(title, artist, status);
    }

    private void updateLevel() {
        level.setText(volume.getValue() + "%");
        level.setOpacity(frame.isMute ? .5f : 1);
        mute.setIcon(frame.muteButton.getIcon());
        mute.setToolTipText(I18n.getText(frame.isMute ? "player.sound" : "player.mute"));
    }

    // 每次打开时读取当前主题、语言及播放状态，不复制播放器状态机。
    void refresh() {
        ThemeColors colors = ThemeManager.target();
        track.setForeground(colors.text);
        track.setIcon(frame.changePaneButton.getIcon());
        track.refreshFont();
        level.setForeground(colors.secondary);
        updateLevel();
        volume.getAccessibleContext().setAccessibleName(I18n.getText("player.volumeControl"));
        previous.setIcon(frame.lastButton.getIcon());
        previous.setToolTipText(I18n.getText("player.previous"));
        playback.setIcon(frame.playOrPauseButton.getIcon());
        playback.setToolTipText(frame.playOrPauseButton.getToolTipText());
        next.setIcon(frame.nextButton.getIcon());
        next.setToolTipText(I18n.getText("player.next"));
        lyrics.setForeground(colors.text);
        lyricTitle.setForeground(colors.text);
        lyricTitle.setText(I18n.getText("toolbar.desktopLyric"));
        lyrics.getAccessibleContext().setAccessibleName(lyricTitle.getText());
        lyrics.setSelected(frame.showDesktopLyric);
        lyrics.updateIconTheme();
        desktopLock.setForeground(colors.text);
        desktopLock.setText(I18n.getText(frame.desktopLyricLocked ? "lyrics.desktop.unlock" : "settings.lockDesktopLyric"));
        desktopLock.setThemedIcon(ThemeIcon.load(frame.desktopLyricLocked ? "window.unlock" : "window.lock", 18));
        desktopRestore.setForeground(colors.text);
        desktopRestore.setText(I18n.getText("lyrics.desktop.recenter"));
        desktopRestore.setThemedIcon(ThemeIcon.load("window.recenter", 18));
        open.setForeground(colors.text);
        open.setThemedIcon(ThemeIcon.load("window.open", 18));
        open.setText(I18n.getText("app.menu.openMainFrame"));
        quit.setForeground(colors.error);
        quit.setThemedIcon(ThemeIcon.load("window.exit", 18));
        quit.setText(I18n.getText("app.menu.exit"));
    }

    // 以托盘所在屏幕的可用范围定位，点击桌面、切换窗口或按 Esc 时关闭。
    void showAt(Point eventPoint) {
        // TrayIcon 的事件坐标在部分缩放环境下是物理像素，优先取 Swing 同坐标系的指针和显示器。
        PointerInfo pointer = MouseInfo.getPointerInfo();
        Point point = pointer == null ? eventPoint : pointer.getLocation();
        GraphicsConfiguration screen = pointer == null ? null : pointer.getDevice().getDefaultConfiguration();
        Rectangle area = screen == null ? PopupPlacement.screenArea(null, point) : SwingUtil.usableBounds(screen);
        if (popup != null && screen != null && popup.getGraphicsConfiguration().getDevice() != screen.getDevice()) {
            dispose();
            popup = null;
        }
        if (popup == null) {
            popup = new JDialog((Frame) null, "", false, screen);
            popup.setUndecorated(true);
            popup.setType(Window.Type.POPUP);
            popup.setAlwaysOnTop(true);
            transparent = popup.getGraphicsConfiguration().getDevice()
                    .isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT);
            if (transparent) popup.setBackground(new Color(0, 0, 0, 0));
            popup.setContentPane(this);
            popup.addWindowFocusListener(new WindowAdapter() {
                @Override
                public void windowLostFocus(WindowEvent event) {
                    if (event.getWindow() == popup) hideMenu();
                }
            });
            registerKeyboardAction(e -> hideMenu(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), WHEN_IN_FOCUSED_WINDOW);
        }
        refresh();
        popup.pack();
        popup.setLocation(PopupPlacement.forTray(point, popup.getSize(), area));
        directionX = point.x < area.x ? -1 : point.x >= area.x + area.width ? 1 : 0;
        directionY = directionX != 0 ? 0 : popup.getY() < point.y ? 1 : -1;
        closing = false;
        motion.highlight(null, false);
        motion.run(true);
        popup.setVisible(true);
        popup.toFront();
        playback.requestFocusInWindow();
    }

    void hideMenu() {
        if (popup == null || !popup.isVisible() || closing) return;
        closing = true;
        motion.run(false);
    }

    void dispose() {
        motion.reset();
        if (popup != null) popup.dispose();
    }

    @Override
    public boolean contains(int x, int y) {
        return !closing && super.contains(x, y);
    }

    @Override
    protected boolean isPaintingOrigin() {
        return motion.progress() < 1;
    }

    @Override
    public void paint(Graphics g) {
        motion.paint(g, getWidth(), getHeight(), directionX, directionY, super::paint);
    }

    @Override
    public void paintComponent(Graphics graphics) {
        Graphics2D g = GraphicsUtil.setup(graphics.create());
        int arc = transparent ? scale(22) : 0;
        g.setColor(ThemeManager.colors().elevated);
        g.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
        g.setColor(ThemeManager.colors().border);
        g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        motion.paintHighlight(g, false);
        g.dispose();
    }
}
