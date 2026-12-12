package net.doge.ui.widget.dialog.base;

import java.awt.image.BufferedImage;

// 通用对话框只读取宿主提供的背景快照并登记自身的显示生命周期。
public interface DialogHost {
    BufferedImage dialogBackground();

    void dialogVisibilityChanged(AbstractShadowDialog<?> dialog, boolean visible);
}
