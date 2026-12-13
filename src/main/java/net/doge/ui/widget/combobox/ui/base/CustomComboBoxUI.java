package net.doge.ui.widget.combobox.ui.base;

import lombok.Getter;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.theme.Theme;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.base.PopupHost;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.popup.CustomComboPopup;

import javax.swing.*;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.*;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.beans.PropertyChangeListener;

/**
 * @author Doge
 * @description 下拉框元素标签自定义 UI
 * @date 2020/12/13
 */
public class CustomComboBoxUI extends BasicComboBoxUI {
    // 此处不要用父类的变量，因为需要初始化，避免 null 异常
    protected final CustomComboBox<?> comboBox;
    @Getter
    protected CustomComboPopup popup;
    @Getter
    protected CustomButton arrowButton;
    protected final PopupHost host;
    private final int minimumWidth;
    protected ImageIcon arrowIcon = ThemeIcon.load("form.down");

    public CustomComboBoxUI(CustomComboBox<?> comboBox, PopupHost host) {
        this(comboBox, host, 170);
    }

    public CustomComboBoxUI(CustomComboBox<?> comboBox, PopupHost host, int width) {
        this.comboBox = comboBox;
        this.host = host;
        minimumWidth = ScaleUtil.scale(width);

        Theme theme = ThemeManager.displayed();
        Color textColor = theme.getTextColor();
        Color iconColor = theme.getIconColor();

        comboBox.setForeground(textColor);
        arrowIcon = ThemeIcon.dye(arrowIcon, iconColor);
    }

    // 通过 Swing 的渲染器测量实际项目，窗口布局仍可将下拉框缩到设计最小宽度
    @Override
    public Dimension getPreferredSize(JComponent component) {
        int itemWidth = super.getMinimumSize(component).width;
        return new Dimension(Math.max(minimumWidth, itemWidth), HDDimension.inputHeight(component.getFontMetrics(component.getFont())));
    }

    @Override
    public Dimension getMinimumSize(JComponent component) {
        return new Dimension(minimumWidth, HDDimension.inputHeight(component.getFontMetrics(component.getFont())));
    }

    @Override
    public Dimension getMaximumSize(JComponent component) {
        return getPreferredSize(component);
    }

    // 连续点击相邻框时，旧的焦点丢失事件可能晚于再次展开。等本轮焦点转移结束后再确认。
    @Override
    protected FocusListener createFocusListener() {
        FocusListener defaults = super.createFocusListener();
        return new FocusListener() {
            @Override
            public void focusGained(FocusEvent e) {
                defaults.focusGained(e);
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (e.isTemporary() || comboBox.isEditable() || !comboBox.isPopupVisible()) {
                    defaults.focusLost(e);
                    return;
                }
                hasFocus = false;
                comboBox.repaint();
                SwingUtilities.invokeLater(() -> {
                    if (comboBox.getUI() == CustomComboBoxUI.this && !comboBox.isFocusOwner() && comboBox.isPopupVisible())
                        comboBox.hidePopup();
                });
            }
        };
    }

    @Override
    protected ListDataListener createListDataListener() {
        return new ListDataHandler() {
            @Override
            public void contentsChanged(ListDataEvent event) {
                super.contentsChanged(event);
                if (popup != null && event.getIndex0() >= 0) popup.scheduleResize();
            }

            @Override
            public void intervalAdded(ListDataEvent event) {
                contentsChanged(event);
            }

            @Override
            public void intervalRemoved(ListDataEvent event) {
                contentsChanged(event);
            }
        };
    }

    @Override
    protected PropertyChangeListener createPropertyChangeListener() {
        PropertyChangeListener defaults = super.createPropertyChangeListener();
        return event -> {
            defaults.propertyChange(event);
            String property = event.getPropertyName();
            if (popup != null && ("model".equals(property) || "font".equals(property) || "renderer".equals(property)))
                popup.scheduleResize();
        };
    }

    // 歌单等对象原地改名时，主动让 UI 重新测量该模型
    public void refreshItemWidths() {
        ComboBoxModel<?> model = comboBox.getModel();
        if (model.getSize() > 0)
            listDataListener.contentsChanged(new ListDataEvent(model, ListDataEvent.CONTENTS_CHANGED, 0, model.getSize() - 1));
    }

    @Override
    public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
        // 画背景
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        try {
            int arc = ScaleUtil.scale(10);
            int width = comboBox.getWidth(), height = comboBox.getHeight();
            float alpha = comboBox.getExtendedOpacity();
            canvas.setColor(ThemeManager.colors().text);
            GraphicsUtil.srcOver(canvas, alpha * comboBox.getBgAlpha());
            canvas.fillRoundRect(0, 0, width, height, arc, arc);
            float outline = hasFocus ? 1 : comboBox.getPopupProgress();
            if (comboBox.isEnabled() && outline > 0) {
                GraphicsUtil.srcOver(canvas, alpha * outline);
                canvas.setColor(ThemeManager.colors().focus);
                canvas.drawRoundRect(0, 0, width - 1, height - 1, arc, arc);
            }
        } finally {
            canvas.dispose();
        }
    }

    // 避免 BasicComboBoxUI 在禁用和键盘焦点状态覆盖主题色。
    @Override
    public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
        Component label = listBox.getCellRenderer().getListCellRendererComponent(
                listBox, comboBox.getSelectedItem(), -1, false, false);
        label.setForeground(comboBox.isEnabled() ? ThemeManager.colors().text : ThemeManager.colors().disabled);
        currentValuePane.paintComponent(g, label, comboBox, bounds.x, bounds.y, bounds.width, bounds.height, true);
    }

    @Override
    protected JButton createArrowButton() {
        arrowButton = new CustomButton(arrowIcon) {
            // 复用主题矢量图标，箭头角度与弹层透明度同步。
            @Override
            public void paintComponent(Graphics g) {
                Graphics2D canvas = (Graphics2D) g.create();
                try {
                    canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    canvas.rotate(Math.PI * comboBox.getPopupProgress(), getWidth() / 2d, getHeight() / 2d);
                    super.paintComponent(canvas);
                } finally {
                    canvas.dispose();
                }
            }
        };
        arrowButton.setDisabledIcon(ThemeIcon.dye(arrowIcon, ThemeManager.target().disabled));
        return arrowButton;
    }

    @Override
    protected ComboPopup createPopup() {
        popup = new CustomComboPopup(comboBox, host);
        return popup;
    }
}
