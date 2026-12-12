package net.doge.ui.widget.combobox.ui.base;

import net.doge.ui.theme.ThemeIcon;

import lombok.Getter;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.Theme;
import net.doge.ui.widget.base.PopupHost;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.popup.CustomComboPopup;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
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
        Graphics2D g2d = GraphicsUtil.setup(g);
        g2d.setColor(ThemeManager.target().text);
        float extendedOpacity = comboBox.getExtendedOpacity(), bgAlpha = comboBox.getBgAlpha();
        GraphicsUtil.srcOver(g2d, extendedOpacity * bgAlpha);
        int arc = ScaleUtil.scale(10);
        g2d.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, arc, arc);
        GraphicsUtil.srcOver(g2d, extendedOpacity);
    }

    @Override
    protected JButton createArrowButton() {
        arrowButton = new CustomButton(arrowIcon);
        arrowButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                comboBox.transitionHighlightBg(true);
                comboBox.showPopup();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                // 将侧边箭头按钮的相对坐标转为 Combobox 整体坐标
                Point p = SwingUtilities.convertPoint((Component) e.getSource(), e.getPoint(), comboBox);
                if (comboBox.contains(p)) return;
                comboBox.transitionHighlightBg(false);
            }
        });
        return arrowButton;
    }

    @Override
    protected ComboPopup createPopup() {
        popup = new CustomComboPopup(comboBox, host);
        popup.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                validateHiding(e);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                validateHiding(e);
            }

            private void validateHiding(MouseEvent e) {
                if (popup.contains(e.getPoint())) return;
                comboBox.hidePopup();
            }
        });
        return popup;
    }
}
