package net.doge.ui.library;

import net.doge.library.model.LocalPlaylist;
import net.doge.ui.widget.base.PopupHost;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.renderer.LocalPlaylistComboBoxRenderer;
import net.doge.ui.widget.combobox.ui.base.CustomComboBoxUI;

/**
 * @author Doge
 * @description 下拉框元素标签自定义 UI
 * @date 2020/12/13
 */
public class LocalPlaylistComboBoxUI extends CustomComboBoxUI {
    public LocalPlaylistComboBoxUI(CustomComboBox<LocalPlaylist> comboBox, PopupHost host) {
        this(comboBox, host, 170);
    }

    public LocalPlaylistComboBoxUI(CustomComboBox<LocalPlaylist> comboBox, PopupHost host, int width) {
        super(comboBox, host, width);
        // 下拉列表渲染
        comboBox.setRenderer(new LocalPlaylistComboBoxRenderer(comboBox));
    }
}
