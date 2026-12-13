package net.doge.ui.shell;

import net.doge.config.WindowConfig;

import java.awt.event.KeyEvent;
import java.util.*;

// 主窗口与视频窗口共用一套快捷键。配置和按键状态均只在 Swing 事件线程修改。
public final class ShortcutBindings {
    public enum Action {
        PLAY_PAUSE("shortcut.playOrPause"), PREVIOUS("shortcut.playLast"), NEXT("shortcut.playNext"),
        BACKWARD("shortcut.backward"), FORWARD("shortcut.forward"), VIDEO_FULLSCREEN("shortcut.videoFullScreen");

        public final String labelKey;

        Action(String labelKey) {
            this.labelKey = labelKey;
        }
    }

    private final Map<Action, List<Integer>> bindings = new EnumMap<>(Action.class);
    private final Set<Integer> pressed = new HashSet<>();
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
    }

    void save(WindowConfig window) {
        window.keyEnabled = enabled;
        window.playOrPauseKeys = keys(Action.PLAY_PAUSE);
        window.playLastKeys = keys(Action.PREVIOUS);
        window.playNextKeys = keys(Action.NEXT);
        window.backwardKeys = keys(Action.BACKWARD);
        window.forwardKeys = keys(Action.FORWARD);
        window.videoFullScreenKeys = keys(Action.VIDEO_FULLSCREEN);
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
            if (video && (action == Action.PREVIOUS || action == Action.NEXT)) continue;
            if (!video && action == Action.VIDEO_FULLSCREEN) continue;
            List<Integer> keys = binding.getValue();
            if (keys.size() == pressed.size() && pressed.containsAll(keys)) return action;
        }
        return null;
    }

    void release(int code) {
        pressed.remove(code);
    }

    void clearPressed() {
        pressed.clear();
    }

    // 歌词面板已有空格键操作，防止与自定义快捷键重复响应。
    boolean handlesSpace() {
        return enabled && keys(Action.PLAY_PAUSE).equals(Collections.singletonList(KeyEvent.VK_SPACE));
    }
}
