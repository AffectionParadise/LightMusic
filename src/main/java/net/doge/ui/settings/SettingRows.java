package net.doge.ui.settings;

import net.doge.i18n.I18n;
import net.doge.infra.image.ScaleUtil;
import net.doge.platform.DesktopUtil;
import net.doge.platform.chooser.PathChooser;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.widget.base.TextSelectionTheme;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.combobox.ComboPopupTrigger;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.ui.StringComboBoxUI;
import net.doge.ui.widget.dialog.TipDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.spinner.CustomSpinner;
import net.doge.ui.widget.textfield.CustomTextField;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.Arrays;
import java.util.function.IntSupplier;

// 单个设置窗口的控件列宽、说明动画和行布局，随窗口一起释放。
final class SettingRows {
    private final SettingDialog dialog;
    private final MainFrame f;
    private final IntSupplier width;
    private Color textColor;
    private final SettingControlColumn comboColumn = new SettingControlColumn();
    private final SettingControlColumn fieldColumn = new SettingControlColumn();
    private final SettingControlColumn spinnerColumn = new SettingControlColumn();

    SettingRows(SettingDialog dialog, MainFrame frame, IntSupplier width, Color textColor) {
        this.dialog = dialog;
        this.f = frame;
        this.width = width;
        this.textColor = textColor;
    }

    void setTextColor(Color textColor) {
        this.textColor = textColor;
    }

    // 添加一行设置项
    void addSettingRow(CustomBox contentBox, CustomPanel panel, JComponent... components) {
        panel.setBorder(new HDEmptyBorder(5, 0, 5, 0));
        if (components.length > 1 && components[0] instanceof JLabel) {
            JLabel title = (JLabel) components[0];
            title.setForeground(textColor);
            title.setHorizontalAlignment(SwingConstants.LEADING);
            layoutLabeledSettingRow(panel, title, Arrays.copyOfRange(components, 1, components.length));
        } else if (components.length == 1 && components[0] instanceof JLabel) {
            panel.setLayout(new BorderLayout());
            addSettingComponents(panel, components);
        } else {
            panel.setLayout(new HDFlowLayout(FlowLayout.LEADING, components.length > 1 ? 8 : 0, 0));
            addSettingComponents(panel, components);
        }
        if (!(panel.getLayout() instanceof SettingRowLayout))
            panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height));
        contentBox.add(panel);
    }

    // 胶囊开关使用同一条右边线，标题保留在左侧并可点击
    void addSettingRow(CustomBox content, CustomPanel row, CustomCheckBox checkBox) {
        row.setBorder(new HDEmptyBorder(5, 0, 5, 0));
        layoutLabeledSettingRow(row, new SettingHeading(checkBox.getText(), checkBox, textColor), checkBox);
        content.add(row);
    }

    // 设置标题和右侧控件沿用同一套行布局
    private void layoutLabeledSettingRow(CustomPanel panel, JComponent heading, JComponent... components) {
        panel.setLayout(new SettingRowLayout(width, heading instanceof SettingHeading));
        panel.add(heading, BorderLayout.LINE_START);
        SettingControlColumn column = null;
        if (components.length == 1) {
            JComponent input = components[0];
            if (input instanceof CustomComboBox) column = comboColumn;
            else if (input instanceof CustomTextField) column = fieldColumn;
            else if (input instanceof CustomSpinner) column = spinnerColumn;
        }
        CustomPanel controls;
        if (components.length == 1 && components[0] instanceof SegmentedControl) {
            controls = SettingControlColumn.fitSegmented((SegmentedControl) components[0], width);
        } else if (column == null) {
            controls = new CustomPanel(new HDFlowLayout(FlowLayout.TRAILING, 8, 0));
            addSettingComponents(controls, components);
        } else {
            applySettingComponentTheme(components[0]);
            controls = column.add(components[0], width);
        }
        panel.add(controls, BorderLayout.CENTER);
    }

    // 在标题旁放置说明入口，说明内容在当前设置项下方展开
    void addDescribedSettingRow(CustomBox content, CustomPanel row, String descriptionKey,
                                        JLabel title, JComponent control) {
        SettingExplanation explanation = new SettingExplanation(title.getText(), I18n.getText(descriptionKey), textColor, width);
        title.setForeground(textColor);
        title.setHorizontalAlignment(SwingConstants.LEADING);
        title.setLabelFor(control);
        CustomPanel heading = new CustomPanel(new BorderLayout(ScaleUtil.scale(4), 0));
        heading.add(title, BorderLayout.CENTER);
        heading.add(explanation.getButton(), BorderLayout.LINE_END);
        addExplainedSettingRow(content, row, heading, control, explanation);
    }

    // 说明内容独立于控件行，占用当前卡片的整行宽度
    private void addExplainedSettingRow(CustomBox content, CustomPanel row, JComponent heading,
                                        JComponent control, SettingExplanation explanation) {
        row.setBorder(new HDEmptyBorder(5, 0, 5, 0));
        layoutLabeledSettingRow(row, heading, control);

        CustomPanel setting = new CustomPanel(new BorderLayout()) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        setting.add(row, BorderLayout.NORTH);
        setting.add(explanation, BorderLayout.CENTER);
        content.add(setting);
    }

    // 说明按钮紧贴开关名称，点击名称仍可切换原来的复选框
    void addDescribedSettingRow(CustomBox content, CustomPanel row, String descriptionKey, CustomCheckBox checkBox) {
        SettingHeading heading = new SettingHeading(checkBox.getText(), checkBox, textColor);
        SettingExplanation explanation = new SettingExplanation(heading.getTitle(), I18n.getText(descriptionKey), textColor, width);
        heading.add(explanation.getButton(), BorderLayout.LINE_END);
        addExplainedSettingRow(content, row, heading, checkBox, explanation);
    }

    // 在设置项 Panel 中添加组件
    private void addSettingComponents(CustomPanel panel, JComponent... components) {
        for (JComponent component : components) {
            applySettingComponentTheme(component);
            panel.add(component);
        }
    }

    // 列式输入框和其他设置控件共用主题样式
    private void applySettingComponentTheme(JComponent component) {
        component.setForeground(textColor);
        if (component instanceof CustomCheckBox) ((CustomCheckBox) component).updateIconTheme();
        else if (component instanceof CustomTextField) applyTextFieldTheme((CustomTextField) component);
    }

    // 搜索和输入框共用主题文字、光标和选区颜色
    void applyTextFieldTheme(JTextField field) {
        field.setForeground(textColor);
        field.setCaretColor(textColor);
        TextSelectionTheme.apply(field);
    }

    // 添加一行下拉框设置项
    void addComboRow(CustomBox contentBox, CustomPanel panel, CustomLabel label,
                             CustomComboBox<String> comboBox, String... choices) {
        prepareComboBox(comboBox, choices);
        addSettingRow(contentBox, panel, label, comboBox);
    }

    // 为带说明的下拉设置沿用通用下拉框样式和候选项
    void addDescribedComboRow(CustomBox content, CustomPanel panel, String descriptionKey, CustomLabel label,
                                      CustomComboBox<String> comboBox, String... choices) {
        prepareComboBox(comboBox, choices);
        addDescribedSettingRow(content, panel, descriptionKey, label, comboBox);
    }

    // 应用设置页使用的下拉框样式并填充选项
    private void prepareComboBox(CustomComboBox<String> comboBox, String... choices) {
        comboBox.setPopupTrigger(ComboPopupTrigger.CLICK_ONLY);
        comboBox.setUI(new StringComboBoxUI(comboBox, f));
        for (String choice : choices) comboBox.addItem(choice);
    }

    // 添加一行文件夹设置项
    void addDirectoryRow(CustomBox contentBox, CustomPanel panel, CustomLabel label, CustomTextField field) {
        DialogButton changeButton = new DialogButton(I18n.getText("settings.change"), textColor);
        changeButton.setThemedIcon(ThemeIcon.load("action.folder", 15));
        changeButton.addActionListener(e -> {
            File dir = PathChooser.openDirectory(dialog, I18n.getText("settings.chooseFolder"), new File(field.getText()));
            if (dir != null) field.setText(dir.getAbsolutePath());
        });

        DialogButton openButton = new DialogButton(I18n.getText("action.open"), textColor);
        openButton.setThemedIcon(ThemeIcon.load("action.open", 15));
        openButton.addActionListener(e -> {
            File dir = new File(field.getText());
            if (dir.exists()) DesktopUtil.open(dir);
            else new TipDialog(f, I18n.getText("library.folder.notFound"), true).showDialog();
        });

        panel.setLayout(new BorderLayout(0, ScaleUtil.scale(5)));
        panel.setBorder(new HDEmptyBorder(5, 0, 5, 0));
        label.setForeground(textColor);
        label.setHorizontalAlignment(SwingConstants.LEADING);
        panel.add(label, BorderLayout.NORTH);
        CustomPanel path = new CustomPanel(new BorderLayout(ScaleUtil.scale(8), 0));
        addSettingComponents(path, field);
        field.setHorizontalAlignment(SwingConstants.LEADING);
        CustomPanel actions = new CustomPanel(new HDFlowLayout(FlowLayout.TRAILING, 8, 0));
        addSettingComponents(actions, changeButton, openButton);
        path.add(actions, BorderLayout.LINE_END);
        panel.add(path, BorderLayout.CENTER);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, panel.getPreferredSize().height));
        contentBox.add(panel);
    }
}
