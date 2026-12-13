package net.doge.ui.shell;

import net.doge.config.WindowConfig;
import net.doge.ui.shell.ShortcutBindings.Action;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static java.awt.event.KeyEvent.*;

// 按键释放、重复按下、撤销绑定和视频专属操作都不可误触发。
public final class ShortcutBindingsChecks {
    public static void main(String[] args) {
        ShortcutBindings keys = new ShortcutBindings();
        keys.setEnabled(true);
        List<Integer> draft = new ArrayList<>(Arrays.asList(VK_CONTROL, VK_F5));
        keys.assign(Action.PLAY_PAUSE, draft);
        draft.clear();
        if (keys.press(VK_F5, false) != null) throw new AssertionError("prefix");
        if (keys.press(VK_CONTROL, false) != Action.PLAY_PAUSE) throw new AssertionError("chord");
        if (keys.press(VK_CONTROL, false) != null || !keys.handled(VK_CONTROL)) throw new AssertionError("repeat");
        keys.release(VK_CONTROL);
        keys.release(VK_F5);
        if (keys.handled(VK_CONTROL)) throw new AssertionError("release");
        keys.assign(Action.PLAY_PAUSE, Collections.emptyList());
        if (keys.press(VK_F5, false) != null) throw new AssertionError("unbound");
        keys.release(VK_F5);
        keys.assign(Action.VIDEO_FULLSCREEN, Collections.singletonList(VK_F5));
        if (keys.press(VK_F5, false) != null) throw new AssertionError("music");
        keys.clearPressed();
        if (keys.press(VK_F5, true) != Action.VIDEO_FULLSCREEN) throw new AssertionError("video");
        keys.assign(Action.PLAY_PAUSE, Collections.singletonList(VK_SPACE));
        WindowConfig saved = new WindowConfig();
        keys.save(saved);
        ShortcutBindings restored = new ShortcutBindings();
        restored.load(saved);
        if (!restored.handlesSpace()) throw new AssertionError("round trip");
        for (Action action : Arrays.asList(Action.MUTE, Action.VOLUME_UP, Action.VOLUME_DOWN, Action.DESKTOP_LYRICS,
                Action.MINI_PLAYER, Action.MAIN_WINDOW)) {
            if (!restored.keys(action).isEmpty()) throw new AssertionError("new bindings must be opt-in");
            restored.assign(action, Arrays.asList(VK_CONTROL, VK_A + action.ordinal()));
        }
        restored.save(saved);
        com.alibaba.fastjson2.JSONObject data = new com.alibaba.fastjson2.JSONObject();
        saved.write(data);
        restored.load(WindowConfig.read(data, 0, 7, 0, 3));
        restored.press(VK_CONTROL, true);
        if (restored.press(VK_A + Action.MUTE.ordinal(), true) != Action.MUTE) throw new AssertionError("video mute");
        restored.clearPressed();
        restored.press(VK_CONTROL, false);
        if (restored.press(VK_A + Action.MINI_PLAYER.ordinal(), false) != Action.MINI_PLAYER)
            throw new AssertionError("mini");
        restored.assign(Action.PLAY_PAUSE, Collections.emptyList());
        restored.assign(Action.MUTE, Collections.singletonList(VK_SPACE));
        if (!restored.handlesSpace()) throw new AssertionError("space conflicts with lyric controls");
        restored.clearPressed();
        if (restored.press(VK_SPACE, true) != Action.MUTE || restored.press(VK_SPACE, true) != null
                || !restored.handled(VK_SPACE)) throw new AssertionError("video repeated key");
        restored.setEnabled(false);
        if (restored.handled(VK_SPACE)) throw new AssertionError("disabled with keys down");
        if (restored.press(VK_SPACE, false) != null || restored.handlesSpace()) throw new AssertionError("disabled");
    }
}
