package net.doge.ui.widget.dialog;

import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.ui.widget.textfield.CustomTextField;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.function.Predicate;

import static net.doge.i18n.I18n.getText;
import static net.doge.infra.image.ScaleUtil.scale;

// 背景与音效预设共用的命名和删除确认窗口。
public final class PresetDialog extends AbstractTitledDialog<Window> {
    private final CustomTextField input;
    private final CustomLabel feedback = new CustomLabel(" ");
    private String result;

    // 输入框只用于新建，删除时展示将要移除的名称。
    private PresetDialog(Window owner, Window frame, String title, String name, Predicate<String> exists) {
        super(owner, frame, title);
        boolean create = name == null;
        input = create ? new CustomTextField(20) : null;
        initTitleBar();
        CustomPanel body = new CustomPanel(new BorderLayout());
        body.setBorder(new HDEmptyBorder(8, 16, 0, 16));
        RoundedCard card = new RoundedCard(.075f, false, new BorderLayout(0, scale(7)), 14);
        card.setBorder(new HDEmptyBorder(12, 14, 10, 14));
        CustomLabel caption = new CustomLabel(getText(create ? "preset.name" : "preset.confirmDelete"));
        caption.setHorizontalAlignment(SwingConstants.LEADING);
        card.add(caption, BorderLayout.NORTH);
        feedback.setFont(Fonts.NORMAL_TINY);
        feedback.setForeground(ThemeManager.target().error);
        feedback.setHorizontalAlignment(SwingConstants.LEADING);
        if (create) {
            caption.setLabelFor(input);
            input.setHorizontalAlignment(SwingConstants.LEADING);
            input.getAccessibleContext().setAccessibleName(caption.getText());
            card.add(input, BorderLayout.CENTER);
            card.add(feedback, BorderLayout.SOUTH);
        } else {
            CustomLabel selected = new CustomLabel();
            selected.putClientProperty("html.disable", true);
            selected.setText(name);
            selected.setHorizontalAlignment(SwingConstants.LEADING);
            selected.setForeground(ThemeManager.target().accent);
            card.add(selected, BorderLayout.CENTER);
        }
        body.add(card);
        globalPanel.add(body, BorderLayout.CENTER);
        CustomPanel footer = new CustomPanel(new FlowLayout(FlowLayout.TRAILING, scale(8), scale(10)));
        footer.setBorder(new HDEmptyBorder(0, 8, 0, 8));
        DialogButton cancel = new DialogButton(getText("action.cancel"), ThemeManager.target().text);
        DialogButton confirm = new DialogButton(getText(create ? "action.save" : "preset.delete"),
                null).role(create ? DialogButton.Role.PRIMARY : DialogButton.Role.DANGER);
        cancel.addActionListener(e -> close());
        confirm.addActionListener(e -> {
            if (create) accept(exists);
            else {
                result = name;
                close();
            }
        });
        footer.add(cancel);
        footer.add(confirm);
        globalPanel.add(footer, BorderLayout.SOUTH);
        setSize(scale(464), getPreferredSize().height);
        getRootPane().setDefaultButton(create ? confirm : cancel);
        getRootPane().registerKeyboardAction(e -> close(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        if (create) input.addActionListener(e -> confirm.doClick(0));
    }

    // 在卡片内提示空名和重名，保留已输入的内容。
    private void accept(Predicate<String> exists) {
        String name = input.getText().trim();
        if (name.isEmpty() || exists.test(name)) {
            feedback.setText(getText(name.isEmpty() ? "preset.nameRequired" : "preset.duplicateName"));
            input.requestFocus();
            input.selectAll();
            return;
        }
        result = name;
        close();
    }

    // 关闭和取消均返回空值，只有确定后才修改调用方的草稿。
    private String showDialog() {
        setLocationRelativeTo(getOwner());
        updateBgImg();
        trackVisibility(true);
        if (input != null) SwingUtilities.invokeLater(input::requestFocus);
        setVisible(true);
        return result;
    }

    // 校验名称后返回新预设名。
    public static String create(Window owner, Window frame, String title, Predicate<String> exists) {
        return new PresetDialog(owner, frame, title, null, exists).showDialog();
    }

    // 只有明确点击删除才允许移除预设。
    public static boolean confirmDelete(Window owner, Window frame, String title, String name) {
        return name != null && new PresetDialog(owner, frame, title, name, null).showDialog() != null;
    }
}
