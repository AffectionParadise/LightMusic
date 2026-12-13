package net.doge.ui;

import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.color.ColorSelection;
import net.doge.ui.widget.scrollpane.CustomScrollPane;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;

import static net.doge.infra.image.ScaleUtil.scale;

// 离屏验证选色精度、连续滚动、触控板反向、翻页及减少动画模式。
public final class ColorScrollChecks {
    private static CustomScrollPane pane;

    public static void main(String[] args) throws Exception {
        checkColors();
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(() -> {
            JPanel view = new JPanel();
            view.setPreferredSize(new Dimension(scale(320), scale(3000)));
            pane = new CustomScrollPane(view);
            pane.setSize(scale(340), scale(400));
            pane.doLayout();
            pane.getViewport().doLayout();
            ThemeManager.reduceMotion = false;
            wheel(1);
            wheel(1);
        });
        settle();
        int step = scale(200);
        SwingUtilities.invokeAndWait(() -> {
            require(pane.getVBarValue() == step * 2, "consecutive wheel input");
            wheel(1);
            wheel(-0.5);
        });
        settle();
        SwingUtilities.invokeAndWait(() -> {
            require(pane.getVBarValue() == Math.round(step * 1.5), "reverse from visible position");
            wheel(1);
            pane.scrollToTop();
        });
        settle();
        SwingUtilities.invokeAndWait(() -> {
            require(pane.getVBarValue() == 0, "cancel on page change");
            pane.getViewport().getView().setPreferredSize(new Dimension(scale(3000), scale(3000)));
            pane.doLayout();
            pane.getViewport().doLayout();
            for (int i = 0; i < 10; i++) wheel(.025, MouseEvent.SHIFT_DOWN_MASK);
            wheel(1);
            pane.getVBar().setValueIsAdjusting(true);
            pane.getVBar().setValue(50);
            pane.getVBar().setValueIsAdjusting(false);
        });
        settle();
        SwingUtilities.invokeAndWait(() -> {
            require(pane.getHorizontalScrollBar().getValue() == Math.round(step * .25), "precise horizontal wheel");
            require(pane.getVBarValue() == 50, "thumb drag interrupted inertia");
            pane.scrollToTop();
            JScrollBar bar = pane.getVBar();
            bar.doLayout();
            for (int event : new int[]{MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED})
                bar.dispatchEvent(new MouseEvent(bar, event, System.currentTimeMillis(), 0, 3, bar.getHeight() - 4,
                        1, false, MouseEvent.BUTTON1));
            require(bar.getValue() == 0, "track click jumped");
        });
        settle();
        SwingUtilities.invokeAndWait(() -> {
            require(pane.getVBarValue() == pane.getVBar().getBlockIncrement(1), "track click did not settle");
            pane.scrollToTop();
            ThemeManager.reduceMotion = true;
            wheel(1);
            require(pane.getVBarValue() == step, "instant scroll");
            wheel(100);
            require(pane.getVBarValue() == pane.getVBarMax() - pane.getVBar().getVisibleAmount(), "bottom");
        });
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    // 允许事件线程在两次断言间运行完整的滚动动画。
    private static void settle() throws InterruptedException {
        Thread.sleep(400);
    }

    private static void wheel(double rotation) {
        wheel(rotation, 0);
    }

    private static void wheel(double rotation, int modifiers) {
        pane.dispatchEvent(new MouseWheelEvent(pane, MouseEvent.MOUSE_WHEEL, System.currentTimeMillis(), modifiers,
                10, 10, 10, 10, 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 3, (int) Math.signum(rotation), rotation));
    }

    private static void checkColors() {
        Color original = new Color(0x3e91f2);
        ColorSelection selection = new ColorSelection(original);
        for (ColorSelection.Mode mode : ColorSelection.Mode.values()) {
            selection.setMode(mode);
            for (int i = 0; i < 3; i++) selection.sample(i, selection.maximum(i));
            require(selection.color().equals(original), "mode switch and track sampling");
        }
        selection.setHsv(240, 100, 0);
        selection.setMode(ColorSelection.Mode.HSV);
        selection.setChannel(2, 100);
        require(selection.color().equals(Color.BLUE), "restore saturation from black");
        selection.setColor(Color.GRAY);
        require(selection.channel(0) == 240, "neutral hue");
        selection.setMode(ColorSelection.Mode.HSL);
        selection.setChannel(0, 120);
        selection.setChannel(1, 100);
        selection.setChannel(2, 50);
        require(selection.color().equals(Color.GREEN), "HSL conversion");
        selection.setMode(ColorSelection.Mode.RGB);
        selection.setChannel(0, 255);
        require(selection.color().equals(Color.YELLOW), "RGB edit");
    }
}
