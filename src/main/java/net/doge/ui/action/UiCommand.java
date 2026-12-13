package net.doge.ui.action;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

// 菜单、列表快捷键和工具栏共用执行入口，不通过模拟按键触发业务。
public final class UiCommand extends AbstractAction implements Runnable {
    private final AbstractButton owner;
    private final ActionListener handler;

    private UiCommand(AbstractButton owner, ActionListener handler) {
        this.owner = owner;
        this.handler = handler;
    }

    // 保留控件自己的主题图标与本地化文字，执行时再次检查可用性。
    public static UiCommand bind(AbstractButton button, ActionListener handler) {
        UiCommand command = new UiCommand(button, handler);
        button.putClientProperty(UiCommand.class, command);
        button.addActionListener(command);
        return command;
    }

    public static UiCommand of(AbstractButton button) {
        return (UiCommand) button.getClientProperty(UiCommand.class);
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        if (owner.isEnabled()) handler.actionPerformed(event);
    }

    @Override
    public void run() {
        actionPerformed(new ActionEvent(owner, ActionEvent.ACTION_PERFORMED, owner.getActionCommand()));
    }
}
