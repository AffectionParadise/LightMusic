package net.doge.ui.widget;

import net.doge.ui.UIPreProcessor;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.ui.StringComboBoxUI;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.menu.CustomCheckBoxMenuItem;
import net.doge.ui.widget.menu.CustomMenuItem;
import net.doge.ui.widget.menu.CustomRadioButtonMenuItem;
import net.doge.ui.widget.menu.ui.CustomMenuItemUI;
import net.doge.ui.widget.tooltip.CustomToolTip;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

// 主题切换和 UI 重装后仍保留下拉框代理与单选菜单的稳定布局。
public final class ControlThemeChecks {
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(ControlThemeChecks::check);
    }

    private static void check() {
        CustomComboBox<String> combo = new CustomComboBox<>();
        combo.setUI(new StringComboBoxUI(combo, null, new int[]{0}));
        combo.addItem("本地");
        combo.addItem("Unavailable");
        combo.setSelectedIndex(0);
        combo.updateUI();
        if (!(combo.getUI() instanceof StringComboBoxUI) || combo.getPopup() == null) throw new AssertionError("UI");
        int shortWidth = combo.getPreferredSize().width;
        combo.addItem("A long output device name that should change the width");
        if (combo.getPreferredSize().width <= shortWidth) throw new AssertionError("model resize");
        combo.setSize(combo.getPreferredSize());
        combo.doLayout();
        combo.setEnabled(false);
        combo.showPopup();
        if (combo.isPopupVisible() || combo.getArrowButton().isEnabled()) throw new AssertionError("disabled combo");
        Graphics2D g = new BufferedImage(combo.getWidth(), combo.getHeight(), BufferedImage.TYPE_INT_ARGB).createGraphics();
        combo.paint(g);
        g.dispose();
        Component row = combo.getRenderer().getListCellRendererComponent(new JList<>(), "Unavailable", 1, false, false);
        if (!ThemeManager.colors().disabled.equals(row.getForeground())) throw new AssertionError("unavailable");
        if (((JLabel) row).getHorizontalAlignment() != SwingConstants.LEADING)
            throw new AssertionError("combo alignment");
        CustomRadioButtonMenuItem radio = new CustomRadioButtonMenuItem("Output");
        Dimension before = radio.getPreferredSize();
        radio.setSelected(true);
        if (!before.equals(radio.getPreferredSize())) throw new AssertionError("radio spacing");
        CustomMenuItem item = new CustomMenuItem("Menu");
        item.updateUI();
        if (item.getIconTextGap() != new CustomCheckBoxMenuItem().getIconTextGap())
            throw new AssertionError("menu alignment");
        if (!(item.getUI() instanceof CustomMenuItemUI) || item.isOpaque() || item.getInsets().right < 0)
            throw new AssertionError("menu");
        if (!(item.createToolTip() instanceof CustomToolTip) || !(new CustomLabel().createToolTip() instanceof CustomToolTip))
            throw new AssertionError("tooltip");
    }
}
