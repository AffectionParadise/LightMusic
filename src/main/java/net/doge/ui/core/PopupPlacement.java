package net.doge.ui.core;

import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import java.awt.*;

/**
 * 根据触发位置和屏幕工作区计算弹出位置。
 */
public final class PopupPlacement {
    // 让菜单阴影部分重叠，避免指针跨过父子菜单间隙时关闭。
    public static Point submenu(Rectangle anchor, Dimension size, Rectangle area, Insets shadow) {
        int right = anchor.x + anchor.width - shadow.left;
        int left = anchor.x - size.width + shadow.right;
        int overflowRight = Math.max(0, right + size.width - area.x - area.width);
        int overflowLeft = Math.max(0, area.x - left);
        int x = overflowRight <= overflowLeft ? right : left;
        return new Point(clamp(x, area.x, area.width, size.width),
                clamp(anchor.y - shadow.top, area.y, area.height, size.height));
    }

    // 按钮菜单优先留在所属窗口内，空间不足时使用所在屏幕的工作区
    public static Point forButton(Component button, Dimension size) {
        Rectangle anchor = new Rectangle(button.getLocationOnScreen(), button.getSize());
        Rectangle screen = screenArea(button, center(anchor));
        int gap = ScaleUtil.scale(2);
        Point location = aroundButton(anchor, size, ownerArea(button, screen), gap);
        if (location == null) location = aroundButton(anchor, size, screen, gap);
        if (location != null) return location;
        return atPoint(center(anchor), size, screen, anchor.getCenterY() > screen.getCenterY());
    }

    // 优先向窗口内部展开，垂直方向空间不足时尝试从按钮侧面展开
    static Point aroundButton(Rectangle anchor, Dimension size, Rectangle area, int gap) {
        if (!area.contains(center(anchor)) || size.width > area.width || size.height > area.height) return null;
        int above = anchor.y - gap - area.y;
        int below = area.y + area.height - (anchor.y + anchor.height + gap);
        if (Math.max(above, below) >= size.height) {
            int x = anchor.getCenterX() <= area.getCenterX() ? anchor.x : anchor.x + anchor.width - size.width;
            int y = below >= above ? anchor.y + anchor.height + gap : anchor.y - size.height - gap;
            return new Point(clamp(x, area.x, area.width, size.width), y);
        }
        int left = anchor.x - gap - area.x;
        int right = area.x + area.width - (anchor.x + anchor.width + gap);
        if (Math.max(left, right) < size.width) return null;
        int x = right >= left ? anchor.x + anchor.width + gap : anchor.x - size.width - gap;
        int y = (int) anchor.getCenterY() - size.height / 2;
        return new Point(x, clamp(y, area.y, area.height, size.height));
    }

    // 托盘菜单以指针为中心贴近任务栏，溢出面板内的图标则优先向空间充足的一侧展开。
    public static Point forTray(Point anchor, Dimension size, Rectangle area) {
        int gap = ScaleUtil.scale(5);
        int x = anchor.x - size.width / 2, y = anchor.y - size.height / 2;
        if (anchor.x < area.x) x = area.x + gap;
        else if (anchor.x >= area.x + area.width) x = area.x + area.width - gap - size.width;
        else {
            int edge = Math.clamp(anchor.y, area.y, area.y + area.height);
            y = edge > area.getCenterY() ? edge - gap - size.height : edge + gap;
        }
        int horizontal = Math.min(gap, Math.max(0, (area.width - size.width) / 2));
        int vertical = Math.min(gap, Math.max(0, (area.height - size.height) / 2));
        return new Point(clamp(x, area.x + horizontal, area.width - 2 * horizontal, size.width),
                clamp(y, area.y + vertical, area.height - 2 * vertical, size.height));
    }

    // 右键菜单以指针为起点，靠近屏幕边缘时反向展开
    public static Point atPoint(Point anchor, Dimension size, Rectangle area, boolean preferAbove) {
        int above = anchor.y - area.y;
        int below = area.y + area.height - anchor.y;
        boolean openAbove = preferAbove ? above >= size.height || above >= below : below < size.height && above > below;
        int right = area.x + area.width - anchor.x;
        int x = right >= size.width || right >= anchor.x - area.x ? anchor.x : anchor.x - size.width;
        int y = openAbove ? anchor.y - size.height : anchor.y;
        return new Point(clamp(x, area.x, area.width, size.width), clamp(y, area.y, area.height, size.height));
    }

    // 下拉框优先向下，空间不足时翻到上方并缩短可滚动列表
    public static Rectangle forDropdown(Component combo, Dimension size) {
        Rectangle anchor = new Rectangle(combo.getLocationOnScreen(), combo.getSize());
        Rectangle screen = screenArea(combo, center(anchor));
        Rectangle owner = ownerArea(combo, screen);
        boolean fitsOwner = owner.contains(center(anchor)) && size.width <= owner.width
                && Math.max(anchor.y - owner.y, owner.y + owner.height - anchor.y - anchor.height) >= size.height;
        return dropdownBounds(anchor, size, fitsOwner ? owner : screen);
    }

    static Rectangle dropdownBounds(Rectangle anchor, Dimension size, Rectangle area) {
        int above = Math.max(0, anchor.y - area.y);
        int below = Math.max(0, area.y + area.height - anchor.y - anchor.height);
        boolean openAbove = below < size.height && above > below;
        int width = Math.min(size.width, area.width);
        int height = Math.max(1, Math.min(size.height, Math.min(area.height, openAbove ? above : below)));
        int y = openAbove ? anchor.y - height : anchor.y + anchor.height;
        return new Rectangle(clamp(anchor.x, area.x, area.width, width), clamp(y, area.y, area.height, height), width, height);
    }

    // 使用触发点所在显示器的工作区，排除任务栏，并支持负坐标的副屏
    public static Rectangle screenArea(Component invoker, Point anchor) {
        GraphicsConfiguration screen = invoker == null ? null : invoker.getGraphicsConfiguration();
        GraphicsEnvironment environment = GraphicsEnvironment.getLocalGraphicsEnvironment();
        if (screen == null || !screen.getBounds().contains(anchor)) {
            for (GraphicsDevice device : environment.getScreenDevices()) {
                GraphicsConfiguration candidate = device.getDefaultConfiguration();
                if (!candidate.getBounds().contains(anchor)) continue;
                screen = candidate;
                break;
            }
        }
        if (screen == null) screen = environment.getDefaultScreenDevice().getDefaultConfiguration();
        return SwingUtil.usableBounds(screen);
    }

    private static Rectangle ownerArea(Component invoker, Rectangle screen) {
        Window owner = SwingUtilities.getWindowAncestor(invoker);
        return owner == null ? screen : screen.intersection(owner.getBounds());
    }

    private static Point center(Rectangle bounds) {
        return new Point((int) bounds.getCenterX(), (int) bounds.getCenterY());
    }

    private static int clamp(int position, int origin, int space, int size) {
        return Math.max(origin, Math.min(position, origin + space - size));
    }
}
