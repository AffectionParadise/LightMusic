package net.doge.ui.widget.slider.ui;

import javax.swing.*;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.*;

/**
 * 统一滑块的焦点外观，同时保留键盘操作。
 */
public class FocuslessSliderUI extends BasicSliderUI {
    public FocuslessSliderUI(JSlider slider) {
        super(slider);
    }

    @Override
    public final void paintFocus(Graphics g) {
        // 轨道和滑块已经提供状态反馈，无须额外绘制焦点框。
    }
}
