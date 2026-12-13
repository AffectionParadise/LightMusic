package net.doge.ui.widget.combobox;

import lombok.Getter;
import net.doge.ui.UiAppearance;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.theme.ThemeManager;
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
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;

public class CustomComboBox<T> extends JComboBox<T> implements ExtendedOpacitySupported {
    private final OpacityTransition hover = new OpacityTransition(this);
    private ComboPopupTrigger trigger = ComboPopupTrigger.HOVER_AND_CLICK;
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
            if (!isEnabled()) cancelPopup();
            setCursor(Cursor.getPredefinedCursor(isEnabled() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        });
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (getUI() instanceof CustomComboBoxUI) getPopup().scheduleResize();
            }
        });

        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing()) cancelPopup();
        });
    }

    // 编辑框保留文本输入和选区，鼠标经过时不自动打开。
    public ComboPopupTrigger getPopupTrigger() {
        return isEditable() ? ComboPopupTrigger.CLICK_ONLY : trigger;
    }

    public void setPopupTrigger(ComboPopupTrigger trigger) {
        this.trigger = trigger;
        if (trigger == ComboPopupTrigger.CLICK_ONLY) cancelPopup();
    }

    // 同时结束尚未触发展开的悬停等待。
    private void cancelPopup() {
        CustomComboPopup popup = getPopup();
        if (popup != null) popup.getController().cancel();
        hover.jumpTo(false);
    }

    // 不支持的音源在鼠标和键盘选择中使用同一判断，不干涉业务代码设置模型。
    public boolean isItemEnabled(int index) {
        ListCellRenderer<?> renderer = getRenderer();
        return index >= 0 && index < getItemCount() && (!(renderer instanceof StringComboBoxRenderer)
                || ((StringComboBoxRenderer) renderer).isSupported(index));
    }

    // 不同平台默认方向键行为不一致，统一先打开预览，避免快速滚动选项时触发搜索。
    @Override
    public void processKeyEvent(KeyEvent event) {
        if (event.getID() == KeyEvent.KEY_PRESSED && !event.isConsumed() && isEnabled() && !isEditable()
                && isShowing() && !isPopupVisible() && getPopup() != null && !event.isControlDown() && !event.isMetaDown()) {
            int key = event.getKeyCode();
            if (key == KeyEvent.VK_DOWN || key == KeyEvent.VK_UP || key == KeyEvent.VK_F4 || key == KeyEvent.VK_SPACE
                    || key == KeyEvent.VK_HOME || key == KeyEvent.VK_END || key == KeyEvent.VK_PAGE_UP || key == KeyEvent.VK_PAGE_DOWN) {
                getPopup().getController().openPinned();
                if (isPopupVisible() && (key == KeyEvent.VK_HOME || key == KeyEvent.VK_END
                        || key == KeyEvent.VK_PAGE_UP || key == KeyEvent.VK_PAGE_DOWN))
                    getPopup().getController().dispatchKeyEvent(event);
                event.consume();
                return;
            }
        }
        super.processKeyEvent(event);
    }

    // Swing 的首字母检索也只移动预览，不绕过不可用项或提前提交模型。
    @Override
    public boolean selectWithKeyChar(char key) {
        if (isEditable() || getPopup() == null || getKeySelectionManager() == null) return super.selectWithKeyChar(key);
        int index = getKeySelectionManager().selectionForKey(key, getModel());
        if (!isItemEnabled(index)) return false;
        if (isPopupVisible()) getPopup().getController().navigate(index);
        else setSelectedIndex(index);
        return true;
    }

    public void transitionHighlightBg(boolean active) {
        if (!isEnabled() || ThemeManager.reduceMotion) hover.jumpTo(isEnabled() && active);
        else hover.transitionTo(active);
    }

    public float getBgAlpha() {
        return isEnabled() ? .1f + .06f * hover.getProgress() + .04f * getPopupProgress() : .065f;
    }

    public float getPopupProgress() {
        CustomComboPopup popup = getPopup();
        return popup == null ? 0 : popup.getProgress();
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
        if (renderer instanceof StringComboBoxRenderer) {
            ((StringComboBoxRenderer) renderer).applyIndicesSupported(indicesSupported);
            if (getPopup() != null) getPopup().scheduleResize();
        }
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
