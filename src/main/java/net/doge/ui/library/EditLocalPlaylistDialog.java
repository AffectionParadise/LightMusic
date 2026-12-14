package net.doge.ui.library;

import net.doge.i18n.I18n;
import net.doge.infra.image.ScaleUtil;
import net.doge.library.model.LocalPlaylist;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.base.TextSelectionTheme;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.dialog.TipDialog;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.textfield.CustomTextField;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

/**
 * @author Doge
 * @description 编辑收藏夹的对话框
 * @date 2020/12/15
 */
public class EditLocalPlaylistDialog extends AbstractTitledDialog<MainFrame> {
    private final int WIDTH = ScaleUtil.scale(560);
    private final int HEIGHT = ScaleUtil.scale(180);
    private final String NAME_NOT_NULL_MSG = I18n.getText("favorites.nameRequired");

    private final CustomPanel centerPanel = new CustomPanel();
    private final CustomPanel buttonPanel = new CustomPanel();

    private final CustomLabel label = new CustomLabel(I18n.getText("favorites.name"));
    private final CustomTextField textField = new CustomTextField(20);

    private final DialogButton okButton;
    private final DialogButton cancelButton;

    private final LocalPlaylist playlist;

    // 父窗口
    public EditLocalPlaylistDialog(MainFrame f, LocalPlaylist playlist) {
        super(f, I18n.getText("favorites.edit"));
        this.playlist = playlist;

        Color textColor = ThemeManager.target().text;
        okButton = new DialogButton(I18n.getText("action.save"), textColor).role(DialogButton.Role.PRIMARY);
        cancelButton = new DialogButton(I18n.getText("action.cancel"), textColor);
    }

    public void showDialog() {
        setSize(WIDTH, HEIGHT);

        initTitleBar();
        initView();

        setLocationRelativeTo(null);
        updateBgImg();

        trackVisibility(true);
        setVisible(true);
    }

    private void initView() {
        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));

        CustomPanel panel = new CustomPanel();

        Color textColor = ThemeManager.target().text;

        label.setForeground(textColor);
        panel.add(label);

        textField.setForeground(textColor);
        textField.setCaretColor(textColor);
        TextSelectionTheme.apply(textField);
        textField.setText(playlist.getName());
        textField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    okButton.doClick();
                }
            }
        });
        panel.add(textField);

        panel.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        centerPanel.add(CustomBox.createVerticalGlue());
        centerPanel.add(panel);
        centerPanel.add(CustomBox.createVerticalGlue());

        globalPanel.add(centerPanel, BorderLayout.CENTER);
        okButton.addActionListener(e -> {
            String name = textField.getText();
            if (name.trim().isEmpty()) {
                new TipDialog(f, NAME_NOT_NULL_MSG, true).showDialog();
                return;
            }
            playlist.setName(name);
            close();
        });
        cancelButton.addActionListener(e -> close());
        buttonPanel.add(cancelButton);
        buttonPanel.add(okButton);
        buttonPanel.setBorder(new HDEmptyBorder(10, 0, 10, 0));
        globalPanel.add(buttonPanel, BorderLayout.SOUTH);
    }
}
