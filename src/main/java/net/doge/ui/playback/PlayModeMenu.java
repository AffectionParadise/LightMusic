package net.doge.ui.playback;

import net.doge.i18n.I18n;
import net.doge.playback.queue.PlayMode;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.base.PopupHost;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.menu.CustomMenuItem;
import net.doge.ui.widget.menu.CustomPopupMenu;

import javax.swing.*;
import java.util.EnumMap;
import java.util.function.Consumer;

// 主播放栏和迷你播放器共享一份模式、图标和菜单选中状态。
public final class PlayModeMenu extends CustomPopupMenu {
    private final EnumMap<PlayMode, CustomMenuItem> items = new EnumMap<>(PlayMode.class);
    private final EnumMap<PlayMode, ImageIcon> icons = new EnumMap<>(PlayMode.class);
    private final CustomButton button;
    private PlayMode current = PlayMode.LIST_CYCLE;

    public PlayModeMenu(PopupHost host, CustomButton button, Consumer<String> changed) {
        super(host);
        this.button = button;
        for (PlayMode mode : PlayMode.values()) {
            String key = key(mode);
            CustomMenuItem item = new CustomMenuItem(I18n.getText("player.mode." + key));
            items.put(mode, item);
            icons.put(mode, ThemeIcon.load(icon(mode)));
            item.addActionListener(event -> {
                if (current == mode) return;
                select(mode);
                changed.accept(I18n.getText("player.mode.changed." + key));
            });
            add(item);
        }
        bindToButton(button);
        refreshIcons();
    }

    public PlayMode current() {
        return current;
    }

    // 配置恢复和主题刷新只同步显示，不发送切换通知。
    public void select(PlayMode mode) {
        current = mode;
        items.forEach((value, item) -> item.setSelected(value == mode));
        button.setIcon(ThemeIcon.dye(icons.get(mode), ThemeManager.target().icon));
        button.setToolTipText(I18n.getText("player." + key(mode)));
    }

    public void refreshIcons() {
        items.forEach((mode, item) -> item.setIcon(icons.get(mode)));
        select(current);
    }

    private static String key(PlayMode mode) {
        switch (mode) {
            case DISABLED: return "pauseAfterTrack";
            case SINGLE: return "repeatOne";
            case SEQUENCE: return "inOrder";
            case LIST_CYCLE: return "repeatAll";
            case SHUFFLE: return "shuffle";
            default: throw new AssertionError(mode);
        }
    }

    private static String icon(PlayMode mode) {
        switch (mode) {
            case DISABLED: return "mode.stopAfter";
            case SEQUENCE: return "mode.sequence";
            case LIST_CYCLE: return "mode.repeat";
            default: return "mode." + key(mode);
        }
    }
}
