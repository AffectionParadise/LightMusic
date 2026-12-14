package net.doge.ui.widget.slider;

import net.doge.ui.UiAppearance;
import lombok.Getter;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.slider.ui.FocuslessSliderUI;
import net.doge.ui.widget.slider.ui.TrackSliderUI;
import net.doge.ui.widget.tooltip.CustomToolTip;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.KeyEvent;
import java.util.function.IntConsumer;

public class CustomSlider extends JSlider implements ExtendedOpacitySupported {
    private CustomToolTip toolTip;
    private final OpacityTransition hover = new OpacityTransition(this, this::repaintThumb, 100, 140);
    private Integer neutral;
    private IntConsumer timelineStep;
    private boolean cancelling;
    private int pageStep;
    private Timer previewTimer;
    private Runnable pendingPreview;
    @Getter
    private float extendedOpacity = 1f;

    // 拖动期间合并昂贵的管线更新，松手或取消时立即提交最终值。
    public void preview(int interval, Runnable action) {
        if (!getValueIsAdjusting()) {
            if (previewTimer != null) previewTimer.stop();
            pendingPreview = null;
            action.run();
            return;
        }
        if (previewTimer == null) {
            previewTimer = new Timer(interval, event -> {
                Runnable current = pendingPreview;
                pendingPreview = null;
                if (current != null) current.run();
            });
            previewTimer.setRepeats(false);
        }
        pendingPreview = action;
        if (!previewTimer.isRunning()) previewTimer.start();
    }

    public CustomSlider() {
        init();
    }

    @Override
    public void updateUI() {
        // 保留时间条、色条等专用绘制器，外观刷新时避免退回 Swing 的矩形把手。
        if (!(getUI() instanceof FocuslessSliderUI)) setUI(new TrackSliderUI(this));
    }

    private void init() {
        UiAppearance.track(this);
        setOpaque(false);
        setFocusable(true);
        refreshCursor();
        bind(KeyEvent.VK_LEFT, () -> step(-1, false));
        bind(KeyEvent.VK_DOWN, () -> step(-1, false));
        bind(KeyEvent.VK_RIGHT, () -> step(1, false));
        bind(KeyEvent.VK_UP, () -> step(1, false));
        bind(KeyEvent.VK_PAGE_UP, () -> step(1, true));
        bind(KeyEvent.VK_PAGE_DOWN, () -> step(-1, true));
        bind(KeyEvent.VK_HOME, () -> change(getMinimum()));
        bind(KeyEvent.VK_END, () -> change(getMaximum()));
        addHierarchyListener(e -> {
            if (!isShowing()) cancelDrag();
        });
    }

    private void bind(int key, Runnable action) {
        registerKeyboardAction(e -> {
            if (isEnabled() && !getValueIsAdjusting()) action.run();
        }, KeyStroke.getKeyStroke(key, 0), WHEN_FOCUSED);
    }

    // 仅在正在拖动时处理 Esc，平时仍交给所在弹窗。
    @Override
    protected boolean processKeyBinding(KeyStroke stroke, KeyEvent event, int condition, boolean pressed) {
        if (pressed && event.getKeyCode() == KeyEvent.VK_ESCAPE && getValueIsAdjusting()) {
            cancelDrag();
            return true;
        }
        return super.processKeyBinding(stroke, event, condition, pressed);
    }

    public void setTimelineStep(IntConsumer step) {
        timelineStep = step;
    }

    public void setPageStep(int step) {
        pageStep = step;
    }

    public void setNeutral(int value) {
        neutral = value;
    }

    public Integer neutral() {
        return neutral;
    }

    private void step(int direction, boolean page) {
        if (timelineStep != null) {
            timelineStep.accept(direction * (page ? 5 : 1));
            return;
        }
        int tick = getSnapToTicks() ? Math.max(1, getMinorTickSpacing()) : 1;
        int amount = page ? pageStep > 0 ? pageStep : tick * 10 : tick;
        change(getValue() + direction * amount);
    }

    // 时间轴的键盘操作与鼠标使用相同的单次提交逻辑。
    public void change(int value) {
        if (getValue() == value) return;
        if (timelineStep != null) setValueIsAdjusting(true);
        setValue(value);
        if (timelineStep != null) setValueIsAdjusting(false);
    }

    public void hover(boolean active) {
        hover.transitionTo(active && isEnabled());
    }

    public float hoverProgress() {
        return hover.getProgress();
    }

    private void repaintThumb() {
        if (getUI() instanceof FocuslessSliderUI) ((FocuslessSliderUI) getUI()).repaintThumb();
    }

    public boolean isCancelling() {
        return cancelling;
    }

    public void cancelDrag() {
        if (!(getUI() instanceof FocuslessSliderUI) || cancelling) return;
        cancelling = true;
        try {
            ((FocuslessSliderUI) getUI()).cancelDrag();
        } finally {
            cancelling = false;
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        if (enabled == isEnabled()) return;
        if (!enabled) {
            cancelDrag();
            setToolTipText(null);
        }
        super.setEnabled(enabled);
        refreshCursor();
    }

    private void refreshCursor() {
        setCursor(Cursor.getPredefinedCursor(isEnabled() && isFocusable() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    // 与按钮共用主题、字体、圆角和阴影。
    @Override
    public CustomToolTip createToolTip() {
        if (toolTip == null) {
            toolTip = new CustomToolTip();
            toolTip.setComponent(this);
            toolTip.setBorder(BorderFactory.createCompoundBorder(toolTip.getBorder(), new HDEmptyBorder(4, 7, 4, 7)));
        }
        return toolTip;
    }

    // 时间预览对准鼠标，首选滑道上方，空间不足时翻到下方。
    @Override
    public Point getToolTipLocation(MouseEvent event) {
        JRootPane root = getRootPane();
        String text = getToolTipText(event);
        if (root == null || text == null || event == null) return null;
        Rectangle anchor = SwingUtilities.convertRectangle(this, getVisibleRect(), root);
        Point pointer = SwingUtilities.convertPoint(this, event.getPoint(), root);
        anchor.x = pointer.x;
        anchor.width = 1;
        Rectangle bounds = CustomToolTip.availableBounds(this, root, anchor);
        if (bounds.isEmpty()) return null;
        CustomToolTip tip = createToolTip();
        tip.fitToWidth(bounds.width);
        tip.setTipText(text);
        Dimension size = tip.getPreferredSize();
        int gap = ScaleUtil.scale(3);
        int x = Math.max(bounds.x, Math.min(pointer.x - size.width / 2, bounds.x + bounds.width - size.width));
        int y = anchor.y - gap - size.height;
        if (y < bounds.y)
            y = Math.max(bounds.y, Math.min(anchor.y + anchor.height + gap, bounds.y + bounds.height - size.height));
        tip.setPointer(pointer.x - x, y >= anchor.y);
        if (!getComponentOrientation().isLeftToRight()) x += size.width;
        return SwingUtilities.convertPoint(root, x, y, this);
    }

    @Override
    public void setExtendedOpacity(float extendedOpacity) {
        this.extendedOpacity = extendedOpacity;
        repaint();
    }

    @Override
    public void setTreeExtendedOpacity(float extendedOpacity) {
        SwingUtil.setTreeExtendedOpacity(this, extendedOpacity);
    }
}
