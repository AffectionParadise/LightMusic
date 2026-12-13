package net.doge.ui.shell;

import net.doge.config.WindowConfig;

import java.awt.event.KeyEvent;
import java.util.*;

// 主窗口与视频窗口共用一套快捷键。配置和按键状态均只在 Swing 事件线程修改。
public final class ShortcutBindings {
    public enum Action {
        PLAY_PAUSE("shortcut.playOrPause"), PREVIOUS("shortcut.playLast"), NEXT("shortcut.playNext"),
        BACKWARD("shortcut.backward"), FORWARD("shortcut.forward"), VIDEO_FULLSCREEN("shortcut.videoFullScreen"),
        VOLUME_DOWN("shortcut.volumeDown"), VOLUME_UP("shortcut.volumeUp"), MUTE("shortcut.mute"),
        DESKTOP_LYRICS("shortcut.desktopLyrics"), MINI_PLAYER("shortcut.miniPlayer"), MAIN_WINDOW("shortcut.mainWindow");

        public final String labelKey;

        Action(String labelKey) {
            this.labelKey = labelKey;
        }
    }

    private final Map<Action, List<Integer>> bindings = new EnumMap<>(Action.class);
    private final Set<Integer> pressed = new HashSet<>();
    private final Set<Integer> handled = new HashSet<>();
    private boolean enabled;

    // 保留原有配置键和用户自定义顺序。
    void load(WindowConfig window) {
        setEnabled(window.keyEnabled);
        assign(Action.PLAY_PAUSE, window.playOrPauseKeys);
        assign(Action.PREVIOUS, window.playLastKeys);
        assign(Action.NEXT, window.playNextKeys);
        assign(Action.BACKWARD, window.backwardKeys);
        assign(Action.FORWARD, window.forwardKeys);
        assign(Action.VIDEO_FULLSCREEN, window.videoFullScreenKeys);
        assign(Action.VOLUME_DOWN, window.volumeDownKeys);
        assign(Action.VOLUME_UP, window.volumeUpKeys);
        assign(Action.MUTE, window.muteKeys);
        assign(Action.DESKTOP_LYRICS, window.desktopLyricsKeys);
        assign(Action.MINI_PLAYER, window.miniPlayerKeys);
        assign(Action.MAIN_WINDOW, window.mainWindowKeys);
    }

    void save(WindowConfig window) {
        window.keyEnabled = enabled;
        window.playOrPauseKeys = keys(Action.PLAY_PAUSE);
        window.playLastKeys = keys(Action.PREVIOUS);
        window.playNextKeys = keys(Action.NEXT);
        window.backwardKeys = keys(Action.BACKWARD);
        window.forwardKeys = keys(Action.FORWARD);
        window.videoFullScreenKeys = keys(Action.VIDEO_FULLSCREEN);
        window.volumeDownKeys = keys(Action.VOLUME_DOWN);
        window.volumeUpKeys = keys(Action.VOLUME_UP);
        window.muteKeys = keys(Action.MUTE);
        window.desktopLyricsKeys = keys(Action.DESKTOP_LYRICS);
        window.miniPlayerKeys = keys(Action.MINI_PLAYER);
        window.mainWindowKeys = keys(Action.MAIN_WINDOW);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        clearPressed();
    }

    public List<Integer> keys(Action action) {
        return bindings.getOrDefault(action, Collections.emptyList());
    }

    // 不持有设置窗口中的可变草稿，空组合表示解除绑定。
    public void assign(Action action, List<Integer> keys) {
        bindings.put(action, Collections.unmodifiableList(new ArrayList<>(keys)));
    }

    // 只在新按键加入时触发一次。松开组合键不会再次触发剩余的前缀。
    Action press(int code, boolean video) {
        if (!enabled || !pressed.add(code)) return null;
        for (Map.Entry<Action, List<Integer>> binding : bindings.entrySet()) {
            Action action = binding.getKey();
            if (video && (action == Action.PREVIOUS || action == Action.NEXT
                    || action == Action.MINI_PLAYER || action == Action.MAIN_WINDOW)) continue;
            if (!video && action == Action.VIDEO_FULLSCREEN) continue;
            List<Integer> keys = binding.getValue();
            if (keys.size() == pressed.size() && pressed.containsAll(keys)) {
                handled.add(code);
                return action;
            }
        }
        return null;
    }

    // 已执行自定义动作的按键在松开前继续拦截，避免长按再次触发视频内置操作。
    boolean handled(int code) {
        return handled.contains(code);
    }

    void release(int code) {
        pressed.remove(code);
        handled.remove(code);
    }

    void clearPressed() {
        pressed.clear();
        handled.clear();
    }

    // 歌词面板已有空格键操作，防止与自定义快捷键重复响应。
    boolean handlesSpace() {
        if (!enabled) return false;
        for (Action action : bindings.keySet()) {
            if (action != Action.VIDEO_FULLSCREEN && keys(action).equals(Collections.singletonList(KeyEvent.VK_SPACE)))
                return true;
        }
        return false;
    }
}
