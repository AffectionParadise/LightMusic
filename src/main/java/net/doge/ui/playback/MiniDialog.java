package net.doge.ui.playback;

import net.doge.catalog.model.base.MusicResource;
import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ImageUtil;
import net.doge.ui.widget.label.PreviewIcon;
import net.doge.playback.PlaybackController;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.shell.navigation.ChangePaneButton;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.widget.menu.CustomCheckBoxMenuItem;
import net.doge.ui.widget.menu.CustomMenuItem;
import net.doge.ui.widget.menu.CustomPopupMenu;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.WindowSurface;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.slider.CustomSlider;

import javax.swing.*;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.beans.PropertyChangeListener;
import java.util.function.Consumer;

import static net.doge.infra.image.ScaleUtil.scale;

// 与主窗口共用播放会话，单独管理小窗的进度预览、尺寸与贴边状态。
public class MiniDialog extends AbstractMiniDialog {
    private final MiniDock dock;
    private final PlaybackProgress progress;
    private final CustomSlider timeline = new CustomSlider();
    private final CustomSlider volume = new CustomSlider();
    private final CustomLabel lyric = new CustomLabel();
    private final CustomPopupMenu menu, sound, queue;
    private final CustomButton previous = button("player.previous", "player.previous");
    private final CustomButton playback = button("player.play", "player.play");
    private final CustomButton next = button("player.next", "player.next");
    private final CustomButton more = button("player.more", "player.more");
    private final CustomButton restore = button("window.restore", "app.menu.openMainFrame");
    private final CustomButton audio = button("player.volume", "player.volumeControl");
    private final CustomButton tracks = button("player.queue", "navigation.playQueue");
    private final CustomButton mute = button("player.mute", "player.mute");
    private final PropertyChangeListener changed = event -> syncControls();
    private final PropertyChangeListener artwork = event -> updateCover();
    private final CustomPanel body = new CustomPanel(null) {
        @Override
        public void doLayout() {
            layoutPlayer();
        }
    };
    private final CustomPanel handle = new CustomPanel() {
        @Override
        public void paintComponent(Graphics g) {
            g.setColor(ThemeManager.colors().elevated);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(ThemeManager.colors().accent);
            double ratio = timeline.getValue() / (double) timeline.getMaximum();
            boolean vertical = getHeight() > getWidth();
            int extent = (int) Math.round((vertical ? getHeight() : getWidth()) * ratio);
            if (vertical) g.fillRect(0, getHeight() - extent, getWidth(), extent);
            else g.fillRect(0, 0, extent, getHeight());
        }
    };
    private BufferedImage lastCard;
    private final OpacityTransition cardFade = new OpacityTransition(body);
    public final ChangePaneButton trackCard = new ChangePaneButton() {
        @Override
        public void paint(Graphics g) {
            super.paint(g);
            if (lastCard == null) return;
            if (cardFade.getProgress() >= 1) {
                lastCard = null;
                return;
            }
            Graphics2D copy = (Graphics2D) g.create();
            GraphicsUtil.srcOver(copy, 1 - cardFade.getProgress());
            copy.drawImage(lastCard, 0, 0, null);
            copy.dispose();
        }

        @Override
        public Component getComponentAt(int x, int y) {
            return this;
        }
    };
    private boolean compact, wide, disposed;
    private int lyricWidth = -1;
    private String displayedLine;
    private String title = "", currentLine = "";
    private int coverSize;
    private long lastCheck;

    // 透明窗口用主窗同款像素覆盖蒙版，避免系统二值圆角裁剪形成锯齿。
    @Override
    protected JRootPane createRootPane() {
        WindowSurface surface = new WindowSurface();
        surface.setOpaque(false);
        return surface;
    }

    // 贴边收起只用矩形限制原生鼠标区域，圆角保留在合成层。
    void updateOutline(int x, int y) {
        Rectangle visible = new Rectangle(Math.max(0, -x), Math.max(0, -y),
                getWidth() - Math.abs(x), getHeight() - Math.abs(y));
        ((WindowSurface) getRootPane()).setRoundedRegion(visible, scale(18));
        if (getGraphicsConfiguration().getDevice().isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSPARENT)) {
            if (x != 0 || y != 0) setShape(visible);
            else if (getShape() != null) setShape(null);
        }
    }

    public MiniDialog(MainFrame f) {
        super(f);
        menu = new CustomPopupMenu(f);
        sound = new CustomPopupMenu(f);
        queue = new CustomPopupMenu(f);
        dock = new MiniDock(this, f);
        progress = f.miniProgress(timeline);
        progress.install();
        timeline.setUI(TimeSliderUI.music(timeline, this, f.player::getSession, f::getTimeLyric));
        timeline.getAccessibleContext().setAccessibleName(I18n.getText("mini.seek"));
        timeline.addChangeListener(e -> {
            if (handle.isVisible()) handle.repaint();
        });
        globalPanel.add(body, BorderLayout.CENTER);
        body.add(handle);
        handle.setVisible(false);
        body.add(trackCard);
        body.add(lyric);
        body.add(timeline);
        trackCard.setBorder(null);
        trackCard.setFocusable(false);
        lyric.setFont(Fonts.NORMAL_TINY);
        lyric.setHorizontalAlignment(SwingConstants.CENTER);
        lyric.setOpacity(.82f);
        for (CustomButton control : new CustomButton[]{previous, playback, next, audio, tracks, more, restore}) {
            body.add(control);
            control.setFocusable(true);
            control.setBorder(null);
        }
        previous.addActionListener(e -> f.playLast());
        playback.addActionListener(e -> f.playOrPause());
        next.addActionListener(e -> f.playNext());
        restore.addActionListener(e -> restoreMainWindow());
        more.addActionListener(e -> showMenu());
        audio.addActionListener(e -> showSound(audio));
        tracks.addActionListener(e -> showQueue(tracks));
        for (Component child : body.getComponents()) {
            if (child == handle || child == trackCard || child == lyric) dock.attach(child);
            else child.addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) {
                    dock.mouseEntered(e);
                }

                public void mouseExited(MouseEvent e) {
                    dock.mouseExited(e);
                }
            });
        }
        dock.attach(body);
        bindKeys();
        initSound();
        f.changePaneButton.addPropertyChangeListener("icon", artwork);
        for (AbstractButton b : sources()) b.addPropertyChangeListener(changed);
        setAlwaysOnTop(f.miniPin);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent event) {
                restoreMainWindow();
            }
        });
        resizePlayer();
        dock.place();
        syncControls();
        resetProgress();
        updateBgImg();
    }

    private CustomButton button(String key, String name) {
        CustomButton button = CustomButton.icon(key, name, 32);
        button.updateIconTheme();
        return button;
    }

    private AbstractButton[] sources() {
        return new AbstractButton[]{f.playOrPauseButton, f.lastButton, f.nextButton, f.muteButton};
    }

    private void syncControls() {
        if (disposed) return;
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::syncControls);
            return;
        }
        mirror(previous, f.lastButton);
        mirror(playback, f.playOrPauseButton);
        mirror(next, f.nextButton);
        mirror(audio, f.muteButton);
        mirror(mute, f.muteButton);
        audio.setToolTipText(I18n.getText("player.volumeControl"));
        audio.getAccessibleContext().setAccessibleName(audio.getToolTipText());
    }

    private void mirror(CustomButton control, AbstractButton source) {
        if (source.getIcon() != null) control.setIcon(source.getIcon());
        control.setEnabled(source.isEnabled());
        control.setToolTipText(source.getToolTipText());
        control.getAccessibleContext().setAccessibleName(source.getToolTipText());
    }

    public void applyOptions(boolean resize) {
        setAlwaysOnTop(f.miniPin);
        if (resize) {
            resizePlayer();
            dock.place();
            resetProgress();
            updateBgImg();
        }
        dock.changed();
    }

    public void showDialog() {
        setVisible(true);
    }

    public void restoreMainWindow() {
        if (disposed) return;
        dispose();
        f.miniDialog = null;
        f.setVisible(true);
        if (f.showSpectrum) f.openSpectrum();
        f.lyricList.updateActiveIndex();
        f.toFront();
    }

    @Override
    public void dispose() {
        if (!disposed) {
            disposed = true;
            dock.stop();
            for (CustomPopupMenu popup : new CustomPopupMenu[]{menu, sound, queue}) popup.setVisible(false);
            for (AbstractButton b : sources()) b.removePropertyChangeListener(changed);
            f.changePaneButton.removePropertyChangeListener("icon", artwork);
            volume.setModel(new DefaultBoundedRangeModel());
            lastCard = null;
        }
        super.dispose();
    }

    // 正在拖动时阻止主窗口提前触发自动切歌。
    public boolean isSeeking() {
        return timeline.getValueIsAdjusting();
    }

    boolean busy() {
        return timeline.getValueIsAdjusting() || volume.getValueIsAdjusting() || isActive() && dock.keyboardActive()
                || MenuSelectionManager.defaultManager().getSelectedPath().length > 0 || f.miniPopupOpen();
    }

    void updateHandle(boolean hidden, int edge) {
        handle.setVisible(hidden);
        if (!hidden) return;
        int width = getWidth(), height = getHeight(), size = scale(10);
        boolean side = edge == MiniPlacement.LEFT || edge == MiniPlacement.RIGHT;
        handle.setBounds(edge == MiniPlacement.LEFT ? width - size : 0, edge == MiniPlacement.TOP ? height - size : 0,
                side ? size : width, side ? height : size);
    }

    void resizePlayer() {
        int width = f.miniWidth;
        compact = width < (isShowing() && compact ? 432 : 420);
        wide = width >= (isShowing() && wide ? 508 : 520);
        setBounds(f.miniX, f.miniY, scale(width), scale((compact ? 76 : 84) + (f.miniLyric ? 30 : 0)));
        if (coverSize != scale(compact ? 40 : 48)) {
            coverSize = scale(compact ? 40 : 48);
            updateCover();
        }
        restore.setVisible(!compact);
        tracks.setVisible(wide);
        audio.setVisible(wide);
        lyric.setVisible(f.miniLyric);
        body.revalidate();
        body.repaint();
    }

    private void layoutPlayer() {
        int w = body.getWidth(), h = body.getHeight();
        int left = scale(12), x = w - scale(10), y = (h - scale(f.miniLyric ? 58 : 32)) / 2;
        for (CustomButton b : new CustomButton[]{restore, more, tracks, audio, next, playback, previous}) {
            if (!b.isVisible()) continue;
            int edge = scale(b == playback ? 44 : b == next || b == previous ? 36 : 32);
            x -= edge;
            b.setBounds(x, y - edge / 2, edge, edge);
            x -= scale(4);
        }
        trackCard.setBounds(left, Math.max(0, y - coverSize / 2), Math.max(0, x - left - scale(4)), coverSize);
        lyric.setBounds(left, h - scale(58), Math.max(0, w - left * 2), scale(26));
        timeline.setBounds(scale(6), h - scale(32), Math.max(1, w - scale(12)), scale(32));
        if (f.miniLyric) showLine();
    }

    private void updateCover() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::updateCover);
            return;
        }
        if (disposed) return;
        Icon icon = f.changePaneButton.getIcon();
        if (icon instanceof PreviewIcon preview && coverSize > 0) icon = preview.atSize(coverSize);
        trackCard.setIcon(icon);
    }

    public void updateTrack(String song, String singer, String detail) {
        if (!title.equals(song) && isShowing() && !ThemeManager.reduceMotion && trackCard.getWidth() > 0) {
            lastCard = null;
            BufferedImage previous = ImageUtil.createTransparentImage(trackCard.getWidth(), trackCard.getHeight());
            Graphics2D g = previous.createGraphics();
            trackCard.paint(g);
            g.dispose();
            lastCard = previous;
            cardFade.jumpTo(false);
            cardFade.transitionTo(true);
        }
        title = song;
        trackCard.setTrackText(song, detail.isEmpty() ? singer : detail, "");
        trackCard.setToolTipText(SwingText.renderFontFallback(song + (singer.isEmpty() ? "" : "\n" + singer)));
    }

    public void cancelDrag() {
        timeline.cancelDrag();
        volume.cancelDrag();
    }

    public void resetProgress() {
        progress.reset(f.player.getDurationSeconds());
        PlaybackController.Binding binding = f.currentPlayback();
        currentLine = "";
        if (binding != null) updateProgress(binding, f.player.getCurrTimeSeconds(), f.player.getDurationSeconds());
        else showLine();
    }

    public void updateProgress(PlaybackController.Binding binding, double position, double duration) {
        progress.update(binding, position, duration);
        if (f.miniLyric) {
            String nextLine = f.getTimeLyric(position);
            if (!currentLine.equals(nextLine)) {
                currentLine = nextLine;
                showLine();
            }
        }
        if (System.nanoTime() - lastCheck > 2_000_000_000L) {
            lastCheck = System.nanoTime();
            dock.ensureVisible();
        }
    }

    private void showLine() {
        if (!f.miniLyric || lyric.getWidth() <= 0) return;
        String text = currentLine.isEmpty() ? I18n.getText("lyrics.unavailable") : currentLine;
        if (lyricWidth == lyric.getWidth() && text.equals(displayedLine)) return;
        lyricWidth = lyric.getWidth();
        displayedLine = text;
        lyric.setText(SwingText.renderFontFallback(SwingText.shortenLineToWidth(text, lyric.getWidth(), lyric), true, true));
    }

    private void bindKeys() {
        JRootPane root = getRootPane();
        root.registerKeyboardAction(e -> f.playOrPause(), KeyStroke.getKeyStroke("SPACE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        root.registerKeyboardAction(e -> {
            if (busy() && MenuSelectionManager.defaultManager().getSelectedPath().length > 0)
                MenuSelectionManager.defaultManager().clearSelectedPath();
            else restoreMainWindow();
        }, KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private void initSound() {
        volume.setModel(f.volumeSlider.getModel());
        volume.setUI(TimeSliderUI.volume(volume));
        volume.setPreferredSize(new Dimension(scale(164), scale(32)));
        mute.addActionListener(e -> f.togglePlaybackMute());
        MouseWheelListener wheel = event -> {
            int delta = Math.max(1, volume.getMaximum() / 50);
            volume.setValue(volume.getValue() - delta * event.getWheelRotation());
            event.consume();
        };
        audio.addMouseWheelListener(wheel);
        volume.addMouseWheelListener(wheel);
        CustomPanel controls = new CustomPanel(new BorderLayout(scale(6), 0));
        controls.setBorder(new HDEmptyBorder(6, 8, 6, 8));
        controls.add(PlaybackActionsPanel.volumeButtonSlot(mute), BorderLayout.WEST);
        controls.add(volume, BorderLayout.CENTER);
        CustomButton device = button("player.output", "settings.audioDefault");
        device.addActionListener(e -> {
            sound.setVisible(false);
            f.showMiniDevices(wide ? audio : more);
        });
        controls.add(PlaybackActionsPanel.volumeButtonSlot(device), BorderLayout.EAST);
        sound.add(controls);
    }

    private void showSound(CustomButton owner) {
        sound.show(owner, 0, 0);
    }

    private void showQueue(CustomButton owner) {
        queue.removeAll();
        CustomList<MusicResource> list = new CustomList<>();
        f.bindMiniQueue(list, () -> queue.setVisible(false));
        list.addMouseListener(new MouseAdapter() {
            public void mouseReleased(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event) && event.getClickCount() == 2 && list.indexAt(event.getPoint()) >= 0)
                    list.runAction(ListAction.PLAY);
            }
        });
        CustomScrollPane scroll = new CustomScrollPane(list);
        scroll.setPreferredSize(new Dimension(Math.min(scale(510), getWidth()), scale(320)));
        queue.add(scroll);
        queue.addPopupMenuListener(new PopupMenuListener() {
            public void popupMenuWillBecomeVisible(PopupMenuEvent e) {
            }

            public void popupMenuCanceled(PopupMenuEvent e) {
            }

            public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {
                list.setModel(new DefaultListModel<>());
                queue.removePopupMenuListener(this);
            }
        });
        queue.show(owner, 0, 0);
        SwingUtilities.invokeLater(() -> {
            if (list.getSelectedIndex() >= 0) list.ensureIndexIsVisible(list.getSelectedIndex());
        });
    }

    // 共享动作的临时入口不长期引用主窗口控件。
    // 资源操作需要主窗口作为父级，先还原窗口再调用实际动作。
    public void addMainCommand(CustomButton source, Runnable action) {
        if (!source.isVisible()) return;
        addCommand(source, () -> {
            restoreMainWindow();
            action.run();
        });
    }

    public void addCommand(CustomButton source, Runnable action) {
        CustomMenuItem item = command(source.getToolTipText(), () -> {
            if (source.isEnabled()) action.run();
        });
        item.setIcon(source.getIcon());
        item.setEnabled(source.isEnabled());
    }

    private CustomMenuItem command(String name, Runnable action) {
        CustomMenuItem item = new CustomMenuItem(name);
        item.addActionListener(e -> SwingUtilities.invokeLater(() -> {
            if (!disposed) action.run();
        }));
        menu.add(item);
        return item;
    }

    private void toggle(String key, boolean initial, Consumer<Boolean> action) {
        CustomCheckBoxMenuItem item = new CustomCheckBoxMenuItem(I18n.getText(key));
        item.setSelected(initial);
        item.addActionListener(e -> {
            item.setSelected(!item.isSelected());
            action.accept(item.isSelected());
        });
        menu.add(item);
    }

    // 把常用曲目操作与播放设置分组，宽窗已外显的按钮无需重复。
    public void addPlaybackGroup() {
        if (!wide) command(I18n.getText("navigation.playQueue"), () -> showQueue(more)).setIcon(tracks.getIcon());
        menu.addSeparator();
        if (!wide) command(I18n.getText("player.volumeControl"), () -> showSound(more)).setIcon(audio.getIcon());
    }

    private void showMenu() {
        menu.removeAll();
        if (compact)
            command(I18n.getText("app.menu.openMainFrame"), this::restoreMainWindow).setIcon(restore.getIcon());
        f.addMiniActions(this, more);
        menu.addSeparator();
        toggle("mini.pin", f.miniPin, value -> f.applyMiniOptions(value, f.miniHide, f.miniLyric));
        toggle("mini.autoHide", f.miniHide, value -> f.applyMiniOptions(f.miniPin, value, f.miniLyric));
        toggle("mini.lyric", f.miniLyric, value -> f.applyMiniOptions(f.miniPin, f.miniHide, value));
        menu.addSeparator();
        if (!compact)
            command(I18n.getText("app.menu.openMainFrame"), this::restoreMainWindow).setIcon(restore.getIcon());
        if (f.hasTray()) command(I18n.getText("window.close.hide"), () -> {
            dispose();
            f.miniDialog = null;
        }).setIcon(ThemeIcon.load("window.minimize", 18));
        CustomMenuItem exit = command(I18n.getText("app.menu.exit"), f::exitFromMini);
        exit.setIcon(ThemeIcon.load("window.exit", 18));
        exit.setDangerous(true);
        for (Component child : menu.getComponents()) {
            if (!(child instanceof CustomMenuItem)) continue;
            CustomMenuItem item = (CustomMenuItem) child;
            Icon icon = item.getIcon();
            if (!(icon instanceof ImageIcon)) continue;
            ImageIcon source = icon instanceof ThemeIcon ? ((ThemeIcon) icon).atSize(18) : (ImageIcon) icon;
            item.setIcon(ThemeIcon.dye(source, ThemeManager.colors().icon));
            item.setDisabledIcon(ThemeIcon.dye(source, ThemeManager.colors().disabled));
        }
        menu.show(more, 0, 0);
    }
}
