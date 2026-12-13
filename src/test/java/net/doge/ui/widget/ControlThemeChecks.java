package net.doge.ui.widget;

import net.doge.ui.UIPreProcessor;
import net.doge.ui.core.PopupPlacement;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.ui.StringComboBoxUI;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.menu.CustomCheckBoxMenuItem;
import net.doge.ui.widget.menu.CustomMenuItem;
import net.doge.ui.widget.menu.CustomRadioButtonMenuItem;
import net.doge.ui.widget.menu.CustomPopupMenu;
import net.doge.ui.widget.menu.CustomSubMenu;
import net.doge.ui.widget.menu.ui.CustomMenuItemUI;
import net.doge.ui.widget.tooltip.CustomToolTip;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// 主题切换和 UI 重装后仍保留下拉框代理与单选菜单的稳定布局。
public final class ControlThemeChecks {
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(ControlThemeChecks::check);
        checkSubMenu();
    }

    // 快速划过第一项并停在第二项，等待 Swing 将正确的子菜单接入选择路径。
    private static void checkSubMenu() throws Exception {
        CountDownLatch opened = new CountDownLatch(1);
        MenuSelectionManager manager = MenuSelectionManager.defaultManager();
        javax.swing.event.ChangeListener listener = e -> {
            MenuElement[] path = manager.getSelectedPath();
            if (path.length == 3 && path[1] instanceof CustomSubMenu
                    && "字幕".equals(((JMenu) path[1]).getText()) && path[2] == ((JMenu) path[1]).getPopupMenu())
                opened.countDown();
        };
        try {
            SwingUtilities.invokeAndWait(() -> {
                checkSubMenuBounds();
                CustomPopupMenu root = new CustomPopupMenu(null);
                root.setInvoker(new JPanel());
                CustomSubMenu quality = new CustomSubMenu("画质", "video.quality");
                CustomSubMenu subtitles = new CustomSubMenu("字幕", "video.subtitles");
                quality.add(new CustomMenuItem("1080p"));
                subtitles.add(new CustomMenuItem("关闭字幕"));
                root.add(quality);
                root.add(subtitles);
                manager.addChangeListener(listener);
                manager.setSelectedPath(new MenuElement[]{root});
                for (JMenu group : new JMenu[]{quality, subtitles}) {
                    group.dispatchEvent(new MouseEvent(group, MouseEvent.MOUSE_ENTERED, System.currentTimeMillis(),
                            0, 6, 6, 0, false));
                }
                if (opened.getCount() == 0) throw new AssertionError("Hover delay missing");
            });
            if (!opened.await(3, TimeUnit.SECONDS)) throw new AssertionError("Submenu did not open on hover");
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                manager.removeChangeListener(listener);
                manager.clearSelectedPath();
            });
        }
    }

    // 左侧副屏的右下角必须向左弹出，普通位置的首行与父项对齐。
    private static void checkSubMenuBounds() {
        Rectangle area = new Rectangle(-1920, 48, 1920, 1000);
        Dimension size = new Dimension(260, 300);
        Insets shadow = new Insets(10, 10, 10, 10);
        Point normal = PopupPlacement.submenu(new Rectangle(-1500, 190, 200, 36), size, area, shadow);
        if (!normal.equals(new Point(-1310, 180))) throw new AssertionError("Submenu alignment");
        Point edge = PopupPlacement.submenu(new Rectangle(-224, 998, 200, 36), size, area, shadow);
        if (edge.x != -474 || !area.contains(new Rectangle(edge, size))) throw new AssertionError("Submenu clipping");
    }

    // 检查等边按钮的圆形切角和拉伸按钮的圆角矩形切角。
    private static void checkButtonMask(int width, int height, boolean circle) {
        DialogButton button = new DialogButton();
        button.setSize(width, height);
        BufferedImage mask = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D canvas = mask.createGraphics();
        button.paint(canvas);
        canvas.dispose();
        if ((mask.getRGB(width / 2, height / 2) >>> 24) == 0
                || ((mask.getRGB(5, 4) >>> 24) == 0) != circle)
            throw new AssertionError("Button mask " + width + " x " + height);
    }

    private static void check() {
        checkButtonMask(48, 48, true);
        checkButtonMask(48, 47, true);
        checkButtonMask(96, 48, false);
        checkButtonMask(48, 96, false);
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
