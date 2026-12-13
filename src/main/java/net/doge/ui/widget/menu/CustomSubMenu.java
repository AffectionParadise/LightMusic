package net.doge.ui.widget.menu;

import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.UiAppearance;
import net.doge.ui.core.PopupPlacement;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.menu.ui.CustomPopupMenuUI;

import javax.swing.*;
import javax.swing.plaf.basic.BasicMenuUI;
import java.awt.*;
import java.awt.event.MouseEvent;

// 保留 Swing 菜单的悬停计时、键盘导航和父子选择路径，统一外观。
public class CustomSubMenu extends JMenu implements ExtendedOpacitySupported {
    private final OpacityTransition hover = new OpacityTransition(this);
    private float extendedOpacity = 1f;

    public CustomSubMenu(String text, String icon) {
        super(text);
        UiAppearance.track(this);
        setIcon(ThemeIcon.load(icon, 17).tint(ThemeManager.target().icon));
        setFont(Fonts.NORMAL);
        setForeground(ThemeManager.target().text);
        setIconTextGap(ScaleUtil.scale(10));
        addChangeListener(e -> {
            if (!CustomPopupMenuUI.animated(this)) hover.transitionTo(isEnabled() && isSelected());
        });
    }

    // 原生菜单创建并维护自己的 JPopupMenu，子层沿用项目的轻量弹窗和透明边缘。
    @Override
    public void updateUI() {
        setUI(new BasicMenuUI() {
            @Override
            protected void installDefaults() {
                super.installDefaults();
                arrowIcon = ThemeIcon.load("page.next", 14).tint(ThemeManager.target().icon);
            }

            @Override
            protected void paintBackground(Graphics g, JMenuItem item, Color color) {
                if (!CustomPopupMenuUI.animated(item))
                    CustomMenuItem.paintHighlight(g, item, extendedOpacity * hover.getProgress());
            }

            @Override
            protected void paintText(Graphics g, JMenuItem item, Rectangle bounds, String text) {
                selectionForeground = item.getForeground();
                disabledForeground = ThemeManager.colors().disabled;
                super.paintText(g, item, bounds, text);
            }
        });
        setDelay(160);
        setOpaque(false);
        setBorder(CustomMenuItem.BORDER);
        JPopupMenu popup = getPopupMenu();
        popup.setUI(new CustomPopupMenuUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                CustomPopupMenu.paintSurface(g, c, 1f);
            }
        });
        CustomPopupMenu.style(popup, true);
    }

    @Override
    public Dimension getPreferredSize() {
        return CustomMenuItem.rowSize(super.getPreferredSize());
    }

    @Override
    protected void processMouseEvent(MouseEvent event) {
        if (MenuCoordinator.defer(this, event)) return;
        if (event.getID() == MouseEvent.MOUSE_ENTERED) {
            MenuElement[] path = MenuSelectionManager.defaultManager().getSelectedPath();
            setDelay(path.length > 2 && path[path.length - 1] instanceof JPopupMenu ? 90 : 160);
        }
        super.processMouseEvent(event);
    }

    // 将子菜单首行对齐父项，屏幕边缘允许向左展开。
    @Override
    protected Point getPopupMenuOrigin() {
        Point origin = getLocationOnScreen();
        JPopupMenu popup = getPopupMenu();
        Point point = PopupPlacement.submenu(new Rectangle(origin, getSize()), CustomPopupMenuUI.sizeAt(popup, origin),
                PopupPlacement.screenArea(this, origin), popup.getInsets());
        point.translate(-origin.x, -origin.y);
        return point;
    }

    @Override
    protected void paintComponent(Graphics g) {
        GraphicsUtil.srcOver(g, extendedOpacity);
        super.paintComponent(GraphicsUtil.text(g));
    }

    @Override
    public void setExtendedOpacity(float value) {
        extendedOpacity = value;
        repaint();
    }

    @Override
    public float getExtendedOpacity() {
        return extendedOpacity;
    }
}
