package net.doge.ui.widget.label;

import net.doge.ui.theme.ThemeIcon;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import java.awt.*;

public class SplitLabel extends CustomLabel {
    // 分割线图标
    private final ImageIcon splitIcon = ThemeIcon.load("window.separator");

    public SplitLabel() {
        init();
    }

    private void init() {
        setIcon(splitIcon);
        // 最佳大小
        Dimension d = new Dimension(splitIcon.getIconWidth() + ScaleUtil.scale(10), splitIcon.getIconHeight() + ScaleUtil.scale(10));
        setPreferredSize(d);
    }
}
