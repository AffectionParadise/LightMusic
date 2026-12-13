package net.doge.ui.settings;

import net.doge.i18n.I18n;
import net.doge.platform.KeyUtil;
import net.doge.ui.shell.ShortcutBindings;
import net.doge.ui.shell.ShortcutBindings.Action;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.util.core.collection.ListUtil;

import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

// 每个输入框保存独立草稿。关闭时丢弃修改，应用时一次写回快捷键配置。
final class ShortcutSettings {
    private final CustomCheckBox enabled = new CustomCheckBox(I18n.getText("shortcut.title"));
    private final List<Binding> bindings = new ArrayList<>();
    private final List<Integer> pressed = new ArrayList<>();

    void build(SettingDialog form, SettingsPage page, ShortcutBindings shortcuts) {
        enabled.setSelected(shortcuts.isEnabled());
        form.addSettingRow(form.addCard(page, "settings.shortcutGeneral").rows, new CustomPanel(), enabled);
        CustomBox playback = form.addCard(page, "settings.playbackControls").rows;
        CustomBox video = form.addCard(page, "settings.videoShortcuts").rows;
        CustomBox windows = form.addCard(page, "settings.windowShortcuts").rows;
        for (Action action : Action.values()) {
            Binding binding = new Binding(action, shortcuts.keys(action));
            boolean window = action == Action.DESKTOP_LYRICS || action == Action.MINI_PLAYER || action == Action.MAIN_WINDOW;
            bind(form, window ? windows : action == Action.VIDEO_FULLSCREEN ? video : playback, binding);
        }
    }

    // 只在完整组合确定后清理冲突，按下 Ctrl 前缀不会清空其他快捷键。
    private void bind(SettingDialog form, CustomBox box, Binding binding) {
        bindings.add(binding);
        binding.field.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent event) {
                int code = event.getKeyCode();
                if (pressed.contains(code)) return;
                pressed.add(code);
                binding.replace(pressed);
            }

            @Override
            public void keyReleased(KeyEvent event) {
                if (pressed.remove(Integer.valueOf(event.getKeyCode())) && pressed.isEmpty()) resolve(binding);
            }
        });
        binding.field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent event) {
                if (!pressed.isEmpty()) resolve(binding);
            }
        });
        form.addSettingRow(box, new CustomPanel(), new CustomLabel(I18n.getText(binding.action.labelKey)), binding.field);
    }

    private void resolve(Binding current) {
        pressed.clear();
        if (current.draft.isEmpty()) return;
        for (Binding other : bindings)
            if (current != other && ListUtil.equalsIgnoreOrder(current.draft, other.draft)) other.clear();
    }

    void apply(ShortcutBindings shortcuts) {
        shortcuts.setEnabled(enabled.isSelected());
        for (Binding binding : bindings) shortcuts.assign(binding.action, binding.draft);
    }

    private static final class Binding {
        final CustomTextField field = new CustomTextField(10);
        final Action action;
        final List<Integer> draft = new ArrayList<>();

        Binding(Action action, List<Integer> keys) {
            this.action = action;
            field.setEditable(false);
            field.setAfterClear(draft::clear);
            replace(keys);
        }

        void replace(List<Integer> chord) {
            draft.clear();
            draft.addAll(chord);
            field.setText(KeyUtil.toStr(draft));
        }

        void clear() {
            draft.clear();
            field.setText("");
        }
    }
}
