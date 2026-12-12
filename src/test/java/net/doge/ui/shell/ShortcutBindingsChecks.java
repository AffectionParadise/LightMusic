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
        if (keys.press(VK_CONTROL, false) != null) throw new AssertionError("repeat");
        keys.release(VK_CONTROL);
        keys.release(VK_F5);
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
        restored.setEnabled(false);
        if (restored.press(VK_SPACE, false) != null || restored.handlesSpace()) throw new AssertionError("disabled");
    }
}
