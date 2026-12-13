package net.doge.ui.lyrics;

import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.settings.SettingDialog;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.Colors;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.dialog.TipDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.menu.CustomPopupMenu;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.ui.widget.slider.ui.TrackSliderUI;

import javax.swing.*;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.function.IntConsumer;

import static net.doge.infra.image.ScaleUtil.scale;

// 独立工具条跟随歌词窗口，按钮、弹层和拖动共享同一套延时收起逻辑。
final class DesktopLyricToolbar extends JWindow {
    private final DesktopLyricDialog owner;
    private final MainFrame f;
    private final DesktopLyricView lyrics;
    private final CustomButton lock = CustomButton.icon("window.lock", "lyrics.desktop.lock", 34);
    private final CustomButton font = CustomButton.icon("view.fontLarger", "lyrics.desktop.font", 34);
    private final CustomButton more = CustomButton.icon("player.more", "lyrics.desktop.more", 34);
    private final CustomButton close = CustomButton.icon("window.close", "lyrics.desktop.close", 34);
    private final CustomPopupMenu popup;
    private final Strip strip = new Strip();
    private final OpacityTransition reveal = new OpacityTransition(strip, this::animate);
    private final Timer enter = new Timer(120, e -> showTools());
    private final Timer leave = new Timer(350, e -> hideTools());
    private boolean held, open, keyboard;

    // 单独监听子按钮，跨越工具条与歌词之间的空隙时不闪退。
    DesktopLyricToolbar(DesktopLyricDialog owner, MainFrame frame, DesktopLyricView lyrics) {
        super(owner);
        this.owner = owner;
        f = frame;
        this.lyrics = lyrics;
        setBackground(Colors.TRANSPARENT);
        setAutoRequestFocus(false);
        setContentPane(strip);
        popup = new CustomPopupMenu(f);
        enter.setRepeats(false);
        leave.setRepeats(false);
        MouseAdapter hover = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                keyboard = false;
                if (f.desktopLyricLocked) return;
                leave.stop();
                if (!open) enter.restart();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                enter.stop();
                if (open && !held && !popup.isVisible()) leave.restart();
            }
        };
        for (CustomButton button : new CustomButton[]{lock, font, more, close}) {
            strip.add(button);
            button.addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    keyboard = true;
                    leave.stop();
                }
            });
            button.setFocusable(true);
            button.addMouseListener(hover);
        }
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowLostFocus(WindowEvent e) {
                keyboard = false;
                if (open && !popup.isVisible()) leave.restart();
            }
        });
        strip.addMouseListener(hover);
        lyrics.addMouseListener(hover);
        popup.addPopupMenuListener(new PopupMenuListener() {
            public void popupMenuWillBecomeVisible(PopupMenuEvent e) {
                leave.stop();
            }

            public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {
                if (open) leave.restart();
            }

            public void popupMenuCanceled(PopupMenuEvent e) {
                if (open) leave.restart();
            }
        });
        lock.addActionListener(e -> {
            new TipDialog(owner, I18n.getText("lyrics.desktop.lockHint"), true).showDialog();
            f.setDesktopLocked(true);
        });
        font.addActionListener(e -> showFont());
        more.addActionListener(e -> showOptions());
        close.addActionListener(e -> f.toggleDesktopLyrics());
        for (JComponent target : new JComponent[]{strip, lyrics}) {
            target.registerKeyboardAction(e -> {
                if (popup.isVisible()) popup.setVisible(false);
                else dismiss();
            }, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        }
        refresh();
    }

    // 图标保持统一逻辑尺寸，主题和语言切换后同步更新。
    void refresh() {
        lock.setThemedIcon(ThemeIcon.load("window.lock", 18));
        font.setThemedIcon(ThemeIcon.load("view.fontLarger", 18));
        more.setThemedIcon(ThemeIcon.load("player.more", 18));
        close.setThemedIcon(ThemeIcon.load("window.close", 18));
        lock.setToolTipText(I18n.getText("lyrics.desktop.lockHint"));
        font.setToolTipText(I18n.getText("lyrics.desktop.font"));
        more.setToolTipText(I18n.getText("lyrics.desktop.more"));
        close.setToolTipText(I18n.getText("lyrics.desktop.close"));
        strip.repaint();
    }

    // 拖动期间保留工具条。
    void hold(boolean value) {
        held = value;
        if (value) showTools();
        else leave.restart();
    }

    // 只在歌词可见且未锁定时展开。
    private void showTools() {
        if (f.desktopLyricLocked || !owner.isShowing()) return;
        leave.stop();
        open = true;
        lyrics.edit(true);
        if (!isShowing()) {
            refresh();
            pack();
            place();
            setVisible(true);
        }
        if (ThemeManager.reduceMotion) reveal.jumpTo(true);
        else reveal.transitionTo(true);
    }

    // 交互区域内的指针和键盘操作不会被延时器中断。
    private void hideTools() {
        if (held || keyboard && isFocused() || popup.isVisible() || getMousePosition() != null || owner.getMousePosition() != null)
            return;
        Component focus = getFocusOwner();
        if (focus instanceof AbstractButton && ((AbstractButton) focus).getModel().isPressed()) {
            leave.restart();
            return;
        }
        open = false;
        if (ThemeManager.reduceMotion) reveal.jumpTo(false);
        else reveal.transitionTo(false);
        animate();
    }

    // 锁定、隐藏和 Esc 立即取消所有未完成交互。
    void dismiss() {
        held = open = keyboard = false;
        enter.stop();
        leave.stop();
        popup.setVisible(false);
        reveal.jumpTo(false);
        setVisible(false);
        lyrics.edit(false);
    }

    // 复用统一透明度曲线驱动浮动工具条的四像素位移。
    private void animate() {
        if (!open && reveal.getProgress() == 0) {
            setVisible(false);
            lyrics.edit(false);
        } else {
            place();
            strip.repaint();
        }
    }

    // 上方放不下时翻转到下侧，不影响主行基线。
    void place() {
        if (!open && !isShowing()) return;
        Rectangle area = SwingUtil.usableBounds(owner.getGraphicsConfiguration());
        int x = owner.getX() + owner.getWidth() - getWidth();
        int gap = scale(6);
        int y = owner.getY() - getHeight() - gap;
        if (y < area.y) y = owner.getY() + owner.getHeight() + gap;
        if (!ThemeManager.reduceMotion) y += Math.round(scale(4) * (1 - reveal.getProgress()));
        setLocation(Math.max(area.x, Math.min(x, area.x + area.width - getWidth())),
                Math.max(area.y, Math.min(y, area.y + area.height - getHeight())));
    }

    // 生成带标题的单行控件。
    private CustomPanel row(String key, JComponent control) {
        CustomPanel panel = new CustomPanel(new BorderLayout(scale(14), 0));
        panel.setBorder(new HDEmptyBorder(4, 6, 4, 6));
        CustomLabel label = new CustomLabel(I18n.getText(key));
        label.setHorizontalAlignment(SwingConstants.LEADING);
        label.setLabelFor(control);
        panel.add(label);
        panel.add(control, BorderLayout.EAST);
        return panel;
    }

    // 减小、当前值、增大和恢复默认共享一组动作。
    private CustomPanel adjustment(String initial, Runnable minus, Runnable plus, Runnable reset, java.util.function.Supplier<String> read) {
        CustomPanel panel = new CustomPanel(new FlowLayout(FlowLayout.CENTER, scale(4), 0));
        CustomLabel value = new CustomLabel(initial);
        value.setPreferredSize(new HDDimension(60, 32));
        value.setHorizontalAlignment(SwingConstants.CENTER);
        CustomButton less = CustomButton.icon("action.minus", "lyrics.desktop.less", 32);
        CustomButton add = CustomButton.icon("action.add", "lyrics.desktop.add", 32);
        CustomButton restore = CustomButton.icon("action.reset", "action.reset", 32);
        for (CustomButton button : new CustomButton[]{less, add, restore}) button.updateIconTheme();
        less.addActionListener(e -> {
            minus.run();
            value.setText(read.get());
        });
        add.addActionListener(e -> {
            plus.run();
            value.setText(read.get());
        });
        restore.addActionListener(e -> {
            reset.run();
            value.setText(read.get());
        });
        panel.add(less);
        panel.add(value);
        panel.add(add);
        panel.add(restore);
        return panel;
    }

    // 字号调节实时预览，弹窗保持打开。
    private void showFont() {
        popup.removeAll();
        popup.add(row("lyrics.desktop.font", adjustment(Integer.toString(f.desktopLyricFontSize),
                () -> owner.updateFontSize(f.desktopLyricFontSize - 1),
                () -> owner.updateFontSize(f.desktopLyricFontSize + 1),
                () -> owner.updateFontSize(Fonts.DEFAULT_DESKTOP_LYRIC_SIZE),
                () -> Integer.toString(f.desktopLyricFontSize))));
        popup.show(font, 0, 0);
    }

    // 复用设置页分段样式，修改即生效。
    private SegmentedControl choices(int selected, IntConsumer save, String... keys) {
        String[] labels = new String[keys.length];
        for (int i = 0; i < keys.length; i++) labels[i] = I18n.getText(keys[i]);
        SegmentedControl control = new SegmentedControl(labels);
        control.setSelectedIndex(selected);
        control.addChangeListener(e -> {
            save.accept(control.getSelectedIndex());
            owner.applyOptions();
        });
        return control;
    }

    // 文字和底衬分别调节透明度。
    private CustomSlider slider(int min, int value, IntConsumer save) {
        CustomSlider slider = new CustomSlider();
        slider.setMinimum(min);
        slider.setValue(value);
        slider.setUI(new TrackSliderUI(slider));
        slider.setPreferredSize(new HDDimension(170, 28));
        slider.addChangeListener(e -> {
            save.accept(slider.getValue());
            lyrics.opacity(f.desktopLyricOpacity);
        });
        return slider;
    }

    // 将低频选项放在统一面板中，时间偏移复用主播放器操作。
    private void showOptions() {
        popup.removeAll();
        DesktopLyricOptions o = owner.options;
        popup.add(row("lyrics.desktop.layout", choices(o.layout, i -> o.layout = i,
                "lyrics.desktop.single", "lyrics.desktop.bilingual", "lyrics.desktop.singAlong")));
        popup.add(row("settings.lyricAlignment", choices(o.alignment, i -> o.alignment = i,
                "settings.left", "settings.center", "settings.right")));
        popup.add(row("theme.background", choices(o.background, i -> o.background = i,
                "lyrics.desktop.clear", "lyrics.desktop.soft", "lyrics.desktop.contrast")));
        popup.add(row("lyrics.desktop.opacity", slider(20, Math.round(f.desktopLyricOpacity * 100), i -> f.desktopLyricOpacity = i / 100f)));
        popup.add(row("lyrics.desktop.backingOpacity", slider(10, o.backingOpacity, i -> o.backingOpacity = i)));
        popup.add(row("lyrics.desktop.offset", adjustment(f.lyricOffsetText(),
                () -> f.adjustLyricOffset(-.1), () -> f.adjustLyricOffset(.1),
                () -> f.adjustLyricOffset(0), f::lyricOffsetText)));
        CustomCheckBox top = new CustomCheckBox(I18n.getText("lyrics.desktop.onTop"));
        top.setSelected(f.desktopLyricOnTop);
        top.addActionListener(e -> {
            f.desktopLyricOnTop = top.isSelected();
            owner.updateOnTop();
        });
        popup.add(row("lyrics.desktop.colors", choices(ThemeManager.desktopIndependent ? 1 : 0,
                i -> ThemeManager.desktopIndependent = i == 1, "lyrics.desktop.theme", "lyrics.desktop.custom")));
        popup.add(top);
        popup.addSeparator();
        CustomPanel actions = new CustomPanel(new GridLayout(1, 2, scale(6), 0));
        DialogButton restore = new DialogButton(I18n.getText("lyrics.desktop.restore"), ThemeManager.colors().text);
        restore.addActionListener(e -> {
            dismiss();
            owner.recenter();
        });
        DialogButton settings = new DialogButton(I18n.getText("app.menu.settings"), ThemeManager.colors().text);
        settings.addActionListener(e -> {
            dismiss();
            SwingUtilities.invokeLater(() -> new SettingDialog(f).showDesktopLyrics());
        });
        actions.add(restore);
        actions.add(settings);
        popup.add(actions);
        popup.show(more, 0, 0);
    }

    // 浮动层使用主题表面色，连同所有按钮一起渐隐。
    private final class Strip extends CustomPanel {
        private BufferedImage buffer;

        // 保留独立点击区域和等距间隔。
        Strip() {
            super(new FlowLayout(FlowLayout.CENTER, scale(4), scale(4)));
        }

        @Override
        public void paint(Graphics graphics) {
            float alpha = reveal.getProgress();
            if (alpha <= 0) return;
            if (buffer == null || buffer.getWidth() != getWidth() || buffer.getHeight() != getHeight())
                buffer = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D g = GraphicsUtil.setup(buffer.createGraphics());
            g.setComposite(AlphaComposite.Clear);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setComposite(AlphaComposite.SrcOver);
            g.setColor(ThemeManager.colors().elevated);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), scale(16), scale(16));
            super.paint(g);
            g.dispose();
            g = (Graphics2D) graphics.create();
            g.setComposite(AlphaComposite.SrcOver.derive(alpha));
            g.drawImage(buffer, 0, 0, null);
            g.dispose();
        }
    }
}
