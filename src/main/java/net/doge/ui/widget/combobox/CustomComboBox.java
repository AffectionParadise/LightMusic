package net.doge.ui.widget.combobox;

import lombok.Getter;
import net.doge.ui.UiAppearance;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.combobox.popup.CustomComboPopup;
import net.doge.ui.widget.combobox.renderer.StringComboBoxRenderer;
import net.doge.ui.widget.combobox.renderer.base.CustomComboBoxRenderer;
import net.doge.ui.widget.combobox.ui.base.CustomComboBoxUI;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.tooltip.CustomToolTip;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class CustomComboBox<T> extends JComboBox<T> implements ExtendedOpacitySupported {
    private final OpacityTransition hover = new OpacityTransition(this);
    @Getter
    private float extendedOpacity = 1f;

    public CustomComboBox() {
        super(new LocalizedComboBoxModel<>());
        UiAppearance.track(this);
        init();
    }

    private void init() {
        setOpaque(false);
        setFocusable(true);
        setMaximumRowCount(15);
        setFont(Fonts.NORMAL);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addPropertyChangeListener("enabled", e -> {
            if (!isEnabled()) {
                hidePopup();
                hover.jumpTo(false);
            }
            setCursor(Cursor.getPredefinedCursor(isEnabled() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        });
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
                leaveControl(e);
            }
        });
    }

    // 跨越箭头、输入区和弹层时按同一坐标系判断，避免边缘误收起。
    public void leaveControl(MouseEvent e) {
        if (!isShowing()) return;
        Point p = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), this);
        if (contains(p)) return;
        CustomComboPopup popup = getPopup();
        if (popup != null && popup.isShowing() && popup.contains(SwingUtilities.convertPoint(this, p, popup))) return;
        transitionHighlightBg(false);
        hidePopup();
    }

    public void transitionHighlightBg(boolean active) {
        if (!isEnabled()) hover.jumpTo(false);
        else hover.transitionTo(active);
    }

    public float getBgAlpha() {
        return isEnabled() ? .12f + .10f * hover.getProgress() : .065f;
    }

    // 保留已安装的主题渲染器、数据模型和弹层宿主。
    @Override
    public void updateUI() {
        if (getUI() instanceof CustomComboBoxUI) refreshItemWidths();
        else super.updateUI();
    }

    // 未指定专用渲染器的通用下拉框在挂载时也使用主题弹层。
    @Override
    public void addNotify() {
        if (!(getUI() instanceof CustomComboBoxUI)) {
            setUI(new CustomComboBoxUI(this, null));
            setRenderer(new CustomComboBoxRenderer(this) {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                              boolean selected, boolean focused) {
                    CustomLabel label = getLabel(list, index, selected);
                    label.setText(value == null ? "" : value.toString());
                    return label;
                }
            });
        }
        super.addNotify();
    }

    public void applyIndicesSupported(int[] indicesSupported) {
        ListCellRenderer<? super T> renderer = getRenderer();
        if (renderer instanceof StringComboBoxRenderer)
            ((StringComboBoxRenderer) renderer).applyIndicesSupported(indicesSupported);
    }

    public CustomButton getArrowButton() {
        return getUI() instanceof CustomComboBoxUI ? ((CustomComboBoxUI) getUI()).getArrowButton() : null;
    }

    public CustomComboPopup getPopup() {
        return getUI() instanceof CustomComboBoxUI ? ((CustomComboBoxUI) getUI()).getPopup() : null;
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
        if (!isEnabled() || !isShowing() || getItemCount() == 0 || isPopupVisible()) return;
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

    @Override
    public JToolTip createToolTip() {
        return CustomToolTip.forComponent(this);
    }
}
