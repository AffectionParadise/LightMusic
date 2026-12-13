package net.doge.ui.widget.toolbar;

import net.doge.ui.UiAppearance;
import javax.swing.*;

public class CustomToolBar extends JToolBar {
    public CustomToolBar() {
        init();
    }

    private void init() {
        UiAppearance.track(this);
        setOpaque(false);
        setFloatable(false);
        setBorder(null);
    }
}
