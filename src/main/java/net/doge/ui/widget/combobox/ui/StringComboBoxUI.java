package net.doge.ui.widget.combobox.ui;

import net.doge.ui.widget.base.PopupHost;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.renderer.StringComboBoxRenderer;
import net.doge.ui.widget.combobox.ui.base.CustomComboBoxUI;

/**
 * @author Doge
 * @description 下拉框元素标签自定义 UI
 * @date 2020/12/13
 */
public class StringComboBoxUI extends CustomComboBoxUI {
    public StringComboBoxUI(CustomComboBox<String> comboBox, PopupHost host) {
        this(comboBox, host, null);
    }

    public StringComboBoxUI(CustomComboBox<String> comboBox, PopupHost host, int width) {
        this(comboBox, host, width, null);
    }

    public StringComboBoxUI(CustomComboBox<String> comboBox, PopupHost host, int[] indicesSupported) {
        this(comboBox, host, 170, indicesSupported);
    }

    public StringComboBoxUI(CustomComboBox<String> comboBox, PopupHost host, int width, int[] indicesSupported) {
        super(comboBox, host, width);
        // 下拉列表渲染
        comboBox.setRenderer(new StringComboBoxRenderer(comboBox, indicesSupported));
    }
}
