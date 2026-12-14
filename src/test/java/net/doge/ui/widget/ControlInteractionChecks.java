package net.doge.ui.widget;

import net.doge.i18n.I18n;
import net.doge.playback.PlaybackChecks.Clock;
import net.doge.playback.PlaybackController;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.playback.PlaybackProgress;
import net.doge.ui.playback.TimeSliderUI;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.dialog.ConfirmDialog;
import net.doge.ui.widget.dialog.ConfirmDialogOptions;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.ui.widget.slider.ui.FocuslessSliderUI;
import net.doge.ui.widget.slider.ui.TrackSliderUI;
import net.doge.ui.widget.slider.ui.VerticalSliderUI;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.function.Consumer;

import static java.awt.event.KeyEvent.*;
import static java.awt.event.MouseEvent.*;
import static net.doge.infra.image.ScaleUtil.scale;

// 验证真实 Swing 事件路径，不访问网络、音频设备或用户文件。
public final class ControlInteractionChecks {
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(() -> {
            timeline();
            sliderThumb();
            circularThumb();
            playbackThumb();
            controls();
            if (!GraphicsEnvironment.isHeadless()) dialogs();
        });
    }

    private static final class Slider extends CustomSlider {
        void key(int code) {
            KeyStroke stroke = KeyStroke.getKeyStroke(code, 0);
            KeyEvent event = new KeyEvent(this, KEY_PRESSED, 0, 0, code, CHAR_UNDEFINED);
            check(processKeyBinding(stroke, event, WHEN_FOCUSED, true), "key " + code);
        }

        void mouse(int id, int x, int y, int clicks) {
            dispatchEvent(new MouseEvent(this, id, 0, 0, x, y, x, y, clicks, false,
                    id == MOUSE_DRAGGED ? NOBUTTON : BUTTON1));
        }

        void draw(int width, int height) {
            setSize(width, height);
            Graphics2D canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB).createGraphics();
            paint(canvas);
            canvas.dispose();
        }
    }

    // 拖出边界、撤销、设备断开、键盘定位和不可定位的直播流。
    private static void timeline() {
        Clock clock = new Clock();
        PlaybackController controller = new PlaybackController();
        PlaybackController.Binding binding = controller.bind(clock);
        Slider slider = new Slider();
        slider.setUI(TimeSliderUI.music(slider, null, () -> clock, null));
        PlaybackProgress progress = new PlaybackProgress(slider, new JLabel(), new JLabel(), controller,
                () -> clock, binding::seek);
        progress.setSeekStep(() -> 7);
        progress.install();
        progress.update(binding, 45, 180);
        slider.draw(400, 40);
        int start = slider.getValue();
        slider.mouse(MOUSE_PRESSED, 100, 20, 1);
        slider.mouse(MOUSE_DRAGGED, 350, -30, 1);
        check(slider.getValueIsAdjusting() && slider.getValue() > start && clock.seeks == 0, "preview");
        slider.key(VK_ESCAPE);
        slider.mouse(MOUSE_RELEASED, 350, -30, 1);
        check(!slider.getValueIsAdjusting() && slider.getValue() == start && clock.seeks == 0, "escape");
        slider.mouse(MOUSE_PRESSED, 160, 20, 1);
        slider.setEnabled(false);
        check(!slider.getValueIsAdjusting() && slider.getValue() == start && clock.seeks == 0, "disconnect");
        progress.update(binding, 45, 180);
        slider.key(VK_RIGHT);
        check(clock.seeks == 1 && clock.sought == 52, "configured step");
        slider.mouse(MOUSE_PRESSED, 150, 20, 1);
        slider.mouse(MOUSE_DRAGGED, 310, 65, 1);
        slider.mouse(MOUSE_RELEASED, 420, 65, 1);
        check(clock.seeks == 2 && slider.getValue() == slider.getMaximum(), "one release");
        clock.seekable = false;
        progress.update(binding, 60, 180);
        slider.mouse(MOUSE_PRESSED, 40, 20, 1);
        check(!slider.isEnabled() && !slider.getValueIsAdjusting() && slider.getToolTipText() == null, "live");
    }

    // 放大禁用态滑块，检查轨道、填充和中点标记没有穿透半透明圆点。
    private static void sliderThumb() {
        Slider slider = new Slider();
        slider.setOpaque(false);
        check(slider.getUI() instanceof TrackSliderUI, "default thumb");
        slider.setValue(50);
        slider.setNeutral(50);
        slider.setEnabled(false);
        slider.setSize(200, 32);
        for (double dpi : new double[]{1, 1.25, 1.5, 2}) {
            var image = new BufferedImage(400, 64, BufferedImage.TYPE_INT_ARGB);
            Graphics2D canvas = image.createGraphics();
            canvas.scale(dpi, dpi);
            slider.paint(canvas);
            canvas.dispose();
            int x = (int) (100 * dpi), y = (int) (16 * dpi);
            int center = image.getRGB(x, y);
            check((center >>> 24) > 0, "missing thumb");
            for (int dx = -2; dx <= 2; dx++)
                for (int dy = -2; dy <= 2; dy++)
                    check(image.getRGB(x + dx, y + dy) == center, "track through thumb at " + dpi);
        }
    }

    // 在同一个组件上改变画笔 DPI 和子像素偏移，检查圆点未被拉伸或重复缩放。
    private static void circularThumb() {
        Slider slider = new Slider();
        for (int size : new int[]{14, 10, 8}) {
            if (size == 10) slider.setUI(TimeSliderUI.music(slider, null, () -> null, null));
            if (size == 8) slider.setUI(TimeSliderUI.volume(slider));
            slider.draw(scale(200), scale(40));
            for (double dpi : new double[]{1, 1.25, 1.5, 1.75, 2}) {
                var image = new BufferedImage(scale(420), scale(90), BufferedImage.TYPE_INT_ARGB);
                var g = image.createGraphics();
                g.translate(.25, .75);
                g.scale(dpi, dpi);
                ((FocuslessSliderUI) slider.getUI()).paintThumb(g);
                g.dispose();
                Rectangle box = null;
                double area = 0;
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        int alpha = image.getRGB(x, y) >>> 24;
                        area += alpha / 255d;
                        if (alpha < 190) continue;
                        if (box == null) box = new Rectangle(x, y, 1, 1);
                        else {
                            box.add(x, y);
                            box.add(x + 1, y + 1);
                        }
                    }
                }
                int diameter = (int) Math.round(scale(size) * dpi);
                check(box != null && box.width == diameter && box.height == diameter,
                        "thumb diameter " + size + " at " + dpi + ": " + box);
                if (size == 14) {
                    double expected = Math.PI * diameter * diameter / 4;
                    check(Math.abs(area - expected) < expected * .015, "thumb coverage " + area + " vs " + expected);
                    for (int y = 0; y < diameter; y++)
                        for (int x = 0; x < diameter; x++) {
                            int alpha = image.getRGB(box.x + x, box.y + y) >>> 24;
                            int rotated = image.getRGB(box.x + diameter - y - 1, box.y + x) >>> 24;
                            check(Math.abs(alpha - rotated) < 8, "asymmetric thumb at " + dpi);
                        }
                }
            }
        }
    }

    // 直接绘制播放滑块，核对圆点大小、光晕衰减以及禁用时的隐藏行为。
    private static void playbackThumb() {
        for (boolean timeline : new boolean[]{true, false}) {
            Slider slider = new Slider();
            var ui = timeline ? TimeSliderUI.music(slider, null, () -> null, null) : TimeSliderUI.volume(slider);
            slider.setUI(ui);
            slider.setValue(50);
            int w = scale(200), h = scale(32);
            slider.draw(w, h);
            for (boolean enabled : new boolean[]{true, false}) {
                slider.setEnabled(enabled);
                var image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                var canvas = image.createGraphics();
                ui.paintThumb(canvas);
                canvas.dispose();
                int x = w / 2, y = h / 2;
                int center = image.getRGB(x, y) >>> 24;
                int near = image.getRGB(x, y + scale(timeline ? 6 : 5)) >>> 24;
                int far = image.getRGB(x, y + scale(timeline ? 9 : 8)) >>> 24;
                if (enabled) check(center > near && near > far && far > 0, "playback halo");
                else check(center == 0 && near == 0 && far == 0, "disabled playback thumb");
            }
        }
    }

    private static void controls() {
        Slider slider = new Slider();
        slider.setUI(TimeSliderUI.volume(slider));
        slider.updateUI();
        check(slider.getUI() instanceof TimeSliderUI, "lost volume thumb");
        slider.setValue(60);
        slider.key(VK_PAGE_DOWN);
        slider.key(VK_UP);
        check(slider.getValue() == 56, "volume step");
        slider.setUI(new TrackSliderUI(slider));
        slider.setMinimum(-13);
        slider.setMaximum(17);
        slider.setMinorTickSpacing(5);
        slider.setSnapToTicks(true);
        slider.setNeutral(2);
        slider.draw(400, 40);
        slider.mouse(MOUSE_PRESSED, 130, 20, 1);
        slider.mouse(MOUSE_RELEASED, 130, 20, 1);
        check(slider.getValue() == -3, "negative tick origin");
        slider.mouse(MOUSE_PRESSED, 130, 20, 2);
        check(slider.getValue() == 2 && !slider.getValueIsAdjusting(), "neutral");
        slider.setOrientation(SwingConstants.VERTICAL);
        slider.setUI(new VerticalSliderUI(slider));
        slider.draw(40, 300);
        slider.key(VK_END);
        slider.key(VK_DOWN);
        check(slider.getValue() == 12, "vertical step");
        slider.key(VK_HOME);
        check(slider.getValue() == -13, "home");
        int[] commits = {0};
        slider.addChangeListener(e -> slider.preview(50, () -> commits[0]++));
        slider.mouse(MOUSE_PRESSED, 20, 50, 1);
        slider.mouse(MOUSE_DRAGGED, 20, 100, 1);
        check(commits[0] == 0, "merged preview");
        slider.mouse(MOUSE_RELEASED, 20, 110, 1);
        check(commits[0] == 1, "final preview");
        int[] calls = {0};
        DialogButton button = new DialogButton("Save", null).role(DialogButton.Role.PRIMARY);
        button.addActionListener(e -> calls[0]++);
        button.getModel().setArmed(true);
        button.getModel().setPressed(true);
        button.setEnabled(false);
        button.doClick(0);
        check(calls[0] == 0 && !button.getModel().isPressed() && !button.getModel().isArmed(), "disabled");
        button.setEnabled(true);
        button.doClick(0);
        check(calls[0] == 1 && button.isFocusable() && button.getPreferredSize().width >= scale(76), "action");
    }

    // 在模态事件循环中自动操作确认框，检查返回值和明细展开后的固定布局。
    private static void dialogs() {
        boolean reduced = ThemeManager.reduceMotion;
        try {
            ThemeManager.reduceMotion = true;
            ConfirmDialog dialog = new ConfirmDialog(null, new ConfirmDialog.Options("Remove items?", "Remove")
                    .items(Arrays.asList("one", "two", "three", "four", "five")).deleteFiles("Delete files"));
            show(dialog, d -> {
                JButton safe = d.getRootPane().getDefaultButton();
                check(I18n.getText("action.cancel").equals(safe.getText()) && !d.isChecked(), "safe default");
                check(!find(d, DialogButton.class, "Remove").isDefaultCapable(), "unsafe Enter");
                Rectangle bounds = safe.getBounds();
                JTextArea text = find(d, JTextArea.class, null);
                check(!text.isEditable() && !text.getText().contains("four") && text.getHeight() > 0, "preview");
                find(d, DialogButton.class, String.format(I18n.getText("confirm.more"), 2)).doClick(0);
                d.validate();
                check(text.getText().contains("five") && bounds.equals(safe.getBounds()), "fixed footer");
                safe.doClick(0);
            });
            check(dialog.getResponse() == ConfirmDialogOptions.CANCEL, "cancel action");
            ConfirmDialog no = new ConfirmDialog(null, "Choose", "Yes", "No");
            show(no, d -> find(d, DialogButton.class, "No").doClick(0));
            check(no.getResponse() == ConfirmDialogOptions.NO, "explicit no");
            ConfirmDialog escape = new ConfirmDialog(null, "Choose", "Yes", "No");
            show(escape, d -> d.getRootPane().getActionForKeyStroke(KeyStroke.getKeyStroke(VK_ESCAPE, 0))
                    .actionPerformed(new ActionEvent(d, ActionEvent.ACTION_PERFORMED, "escape")));
            check(escape.getResponse() == ConfirmDialogOptions.CANCEL, "escape is not no");
            ConfirmDialog yes = new ConfirmDialog(null, "Choose", "Yes", "No");
            show(yes, d -> d.getRootPane().getDefaultButton().doClick(0));
            check(yes.getResponse() == ConfirmDialogOptions.YES, "ordinary default");
            ThemeManager.reduceMotion = false;
            ConfirmDialog close = new ConfirmDialog(null, "Choose", "Yes", "No");
            show(close, d -> d.dispatchEvent(new WindowEvent(d, WindowEvent.WINDOW_CLOSING)));
            check(close.getResponse() == ConfirmDialogOptions.CANCEL, "system close");
        } finally {
            ThemeManager.reduceMotion = reduced;
        }
    }

    private static void show(ConfirmDialog dialog, Consumer<ConfirmDialog> action) {
        Throwable[] failure = {null};
        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                try {
                    action.accept(dialog);
                } catch (Throwable t) {
                    failure[0] = t;
                    dialog.dispose();
                }
            }
        });
        dialog.showDialog();
        if (failure[0] != null) throw new AssertionError(failure[0]);
    }

    private static <T> T find(Container root, Class<T> type, String label) {
        for (Component c : root.getComponents()) {
            if (type.isInstance(c) && (label == null || label.equals(((AbstractButton) c).getText()))) return type.cast(c);
            if (c instanceof Container) {
                T result = find((Container) c, type, label);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
