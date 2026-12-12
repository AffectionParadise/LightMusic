package net.doge.ui.widget.combobox;

import lombok.Getter;
import net.doge.ui.typography.Fonts;
import net.doge.ui.UiAppearance;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.combobox.popup.CustomComboPopup;
import net.doge.ui.widget.combobox.renderer.StringComboBoxRenderer;
import net.doge.ui.widget.combobox.ui.base.CustomComboBoxUI;
import net.doge.ui.core.SwingUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class CustomComboBox<T> extends JComboBox<T> implements ExtendedOpacitySupported {
    private boolean highlightBgIncreasing;
    protected Timer highlightBgTimer;
    protected final float startBgAlpha = 0.15f;
    protected final float destBgAlpha = 0.3f;
    @Getter
    protected float bgAlpha = startBgAlpha;
    @Getter
    private float extendedOpacity = 1f;

    public CustomComboBox() {
        super(new LocalizedComboBoxModel<>());
        UiAppearance.track(this);
        init();
    }

    private void init() {
        setOpaque(false);
        setFocusable(false);
        setMaximumRowCount(15);
        setFont(Fonts.NORMAL);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (getUI() instanceof CustomComboBoxUI) getPopup().scheduleResize();
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                transitionHighlightBg(true);
                showPopup();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                transitionHighlightBg(false);
                Point p = e.getPoint();
                if (contains(p) || getPopup().contains(p) || getArrowButton().contains(p))
                    return;
                hidePopup();
            }
        });

        highlightBgTimer = new Timer(2, e -> {
            if (highlightBgIncreasing) bgAlpha = Math.min(destBgAlpha, bgAlpha + 0.005f);
            else bgAlpha = Math.max(startBgAlpha, bgAlpha - 0.005f);
            if (bgAlpha <= startBgAlpha || bgAlpha >= destBgAlpha) highlightBgTimer.stop();
            repaint();
        });
    }

    public void transitionHighlightBg(boolean drawBgIncreasing) {
        this.highlightBgIncreasing = drawBgIncreasing;
        if (highlightBgTimer.isRunning()) return;
        highlightBgTimer.start();
    }

    // 应用支持的 index
    public void applyIndicesSupported(int[] indicesSupported) {
        ListCellRenderer<? super T> renderer = getRenderer();
        if (renderer instanceof StringComboBoxRenderer)
            ((StringComboBoxRenderer) renderer).applyIndicesSupported(indicesSupported);
    }

    public CustomButton getArrowButton() {
        return ((CustomComboBoxUI) getUI()).getArrowButton();
    }

    public CustomComboPopup getPopup() {
        return ((CustomComboBoxUI) getUI()).getPopup();
    }

    // 刷新显示值和测量缓存，不触发选中项变化或自动搜索
    public void refreshAppearance() {
        selectedItemReminder = getSelectedItem();
        refreshItemWidths();
    }

    public void refreshItemWidths() {
        if (getUI() instanceof CustomComboBoxUI) ((CustomComboBoxUI) getUI()).refreshItemWidths();
    }

    @Override
    public void showPopup() {
        if (isPopupVisible()) return;
        super.showPopup();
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
