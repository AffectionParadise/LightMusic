package net.doge.ui.widget.dialog;

import lombok.Getter;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.base.TextSelectionTheme;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.dialog.base.AbstractShadowDialog;
import net.doge.ui.widget.dialog.base.DialogHost;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.scrollpane.CustomScrollPane;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static net.doge.i18n.I18n.getText;
import static net.doge.infra.image.ScaleUtil.scale;

// 模态确认框只收集决定，返回调用方后再执行实际操作。
public class ConfirmDialog extends AbstractShadowDialog<Window> {
    private static final int PREVIEW_COUNT = 3;

    // 选项明确区分替代操作（NO）和放弃本次操作（CANCEL）。
    public static final class Options {
        private final String title, action;
        private String body = "", alternative, cancel = getText("action.cancel"), check;
        private List<?> items = Collections.emptyList();
        private boolean preferCancel, destructiveCheck;
        private DialogButton.Role role = DialogButton.Role.PRIMARY;

        public Options(String title, String action) {
            this.title = title;
            this.action = action;
        }

        public Options message(String body) {
            this.body = body;
            return this;
        }

        public Options items(List<?> items) {
            this.items = new ArrayList<>(items);
            return this;
        }

        public Options alternative(String alternative) {
            this.alternative = alternative;
            return this;
        }

        public Options check(String label) {
            check = label;
            return this;
        }

        // 只有选中此项才会删除实际文件。
        public Options deleteFiles(String label) {
            destructiveCheck = true;
            return check(label).preferCancel();
        }

        public Options preferCancel() {
            preferCancel = true;
            return this;
        }

        public Options destructive() {
            role = DialogButton.Role.DANGER;
            return preferCancel();
        }
    }

    private final Options options;
    private final CustomCheckBox checkBox = new CustomCheckBox();
    private final JTextArea body = new JTextArea();
    private final CustomScrollPane scroll = new CustomScrollPane(body);
    private final Timer fade = new Timer(15, e -> animate());
    private boolean expanded, closing;
    private long started;
    private float startOpacity;
    @Getter
    private int response = ConfirmDialogOptions.CANCEL;

    public ConfirmDialog(Window f, String message) {
        this(f, message, null);
    }

    public ConfirmDialog(Window f, String message, String yesText) {
        this(f, message, yesText, null);
    }

    public ConfirmDialog(Window f, String message, String yesText, String noText) {
        this(f, message, yesText, noText, null);
    }

    public ConfirmDialog(Window f, String message, String yesText, String noText, String cancelText) {
        this(f, message, yesText, noText, cancelText, false, null);
    }

    public ConfirmDialog(Window f, String message, String yesText, String noText, boolean showCheck, String checkText) {
        this(f, message, yesText, noText, null, showCheck, checkText);
    }

    public ConfirmDialog(Window f, String message, String yesText, String noText, String cancelText, boolean showCheck, String checkText) {
        this(f, legacy(message, yesText, noText, cancelText, showCheck ? checkText : null));
    }

    // 旧接口保留“否”按钮的返回值，关闭窗口始终视为取消。
    private static Options legacy(String message, String yes, String no, String cancel, String check) {
        String[] parts = message.split("\\r?\\n", 2);
        Options options = new Options(parts[0], yes == null ? getText("action.ok") : yes).alternative(no).check(check);
        options.cancel = cancel;
        if (parts.length > 1) options.message(parts[1]);
        return options;
    }

    public ConfirmDialog(Window owner, Options options) {
        super(owner, backgroundOwner(owner), true);
        this.options = options;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                close();
            }

            @Override
            public void windowOpened(WindowEvent event) {
                // 用户可能在首帧之前就关闭窗口，销毁时 Swing 会清除默认按钮。
                JButton initial = getRootPane().getDefaultButton();
                if (isShowing() && !closing && initial != null) initial.requestFocusInWindow();
            }
        });
        getRootPane().registerKeyboardAction(e -> close(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    // 嵌套确认框使用调用窗口定位，背景快照沿所有者链向上查找。
    private static Window backgroundOwner(Window owner) {
        Window window = owner;
        while (window != null && !(window instanceof DialogHost)) window = window.getOwner();
        return window == null ? owner : window;
    }

    public boolean isChecked() {
        return checkBox.isSelected();
    }

    public void showDialog() {
        Window owner = getOwner();
        Rectangle bounds = SwingUtil.usableBounds(owner == null ? getGraphicsConfiguration() : owner.getGraphicsConfiguration());
        initView(bounds);
        updateBgImg();
        setLocationRelativeTo(owner);
        setLocation(Math.max(bounds.x, Math.min(getX(), bounds.x + bounds.width - getWidth())),
                Math.max(bounds.y, Math.min(getY(), bounds.y + bounds.height - getHeight())));
        trackVisibility(true);
        if (canFade()) {
            setOpacity(0f);
            beginFade();
        }
        try {
            setVisible(true);
        } finally {
            fade.stop();
        }
    }

    // 先测量标题和固定操作栏，再将剩余高度分给可选择复制的正文。
    private void initView(Rectangle screen) {
        CustomPanel footer = createFooter();
        boolean detailed = !options.items.isEmpty() || !options.body.isEmpty();
        int padding = scale(22);
        int maxWidth = (int) (screen.width * .9) - 2 * pixels;
        int width = Math.min(maxWidth, Math.max(scale(detailed ? 560 : 420), footer.getPreferredSize().width + 2 * padding));
        int inner = width - 2 * padding;
        CustomPanel content = new CustomPanel(new BorderLayout());
        content.setBorder(new HDEmptyBorder(16, 22, 18, 22));
        CustomPanel header = new CustomPanel(new BorderLayout(scale(10), 0));
        CustomLabel title = new CustomLabel();
        title.setHorizontalAlignment(SwingConstants.LEADING);
        title.setFont(Fonts.NORMAL_TITLE2);
        title.setForeground(ThemeManager.target().text);
        title.setText(SwingText.renderFontFallback(SwingText.wrapLineByWidth(options.title,
                Math.max(scale(60), inner - scale(46)), title.getFont().getSize(), title.getFont().getStyle())));
        header.add(title);
        header.add(createCloseSlot(new CustomButton()), BorderLayout.EAST);
        content.add(header, BorderLayout.NORTH);
        content.add(footer, BorderLayout.SOUTH);
        globalPanel.add(content);
        int fixed = globalPanel.getPreferredSize().height;
        int height = 0;
        if (detailed) {
            body.setEditable(false);
            body.setOpaque(false);
            body.setBorder(null);
            body.setLineWrap(true);
            body.setWrapStyleWord(true);
            body.setFont(Fonts.NORMAL);
            body.setForeground(ThemeManager.target().secondary);
            TextSelectionTheme.apply(body);
            body.setSize(Math.max(1, inner), Integer.MAX_VALUE / 16);
            scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            updateBody();
            height = Math.min(body.getPreferredSize().height + scale(2),
                    Math.min((int) (screen.height * .6), screen.height - fixed - scale(36)));
            CustomPanel message = new CustomPanel(new BorderLayout());
            message.setBorder(new HDEmptyBorder(10, 0, 0, 0));
            message.add(scroll);
            content.add(message, BorderLayout.CENTER);
            height += scale(10);
        }
        setSize(width + 2 * pixels, Math.min(screen.height, fixed + Math.max(0, height)));
    }

    private CustomPanel createFooter() {
        CustomPanel footer = new CustomPanel(new BorderLayout(0, scale(10)));
        footer.setBorder(new HDEmptyBorder(options.items.size() > PREVIEW_COUNT ? 6 : 16, 0, 0, 0));
        if (options.items.size() > PREVIEW_COUNT) {
            String more = String.format(getText("confirm.more"), options.items.size() - PREVIEW_COUNT);
            DialogButton toggle = new DialogButton(more, null).compact().role(DialogButton.Role.LIGHT);
            toggle.addActionListener(e -> {
                expanded = !expanded;
                updateBody();
                toggle.setText(expanded ? getText("list.collapse") : more);
            });
            CustomPanel row = new CustomPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
            row.add(toggle);
            footer.add(row, BorderLayout.NORTH);
        }
        CustomPanel actions = new CustomPanel();
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        actions.add(Box.createHorizontalGlue());
        DialogButton safe = addAction(actions, options.cancel, ConfirmDialogOptions.CANCEL);
        DialogButton alternative = addAction(actions, options.alternative, ConfirmDialogOptions.NO);
        DialogButton confirm = addAction(actions, options.action, ConfirmDialogOptions.YES);
        confirm.role(options.role);
        if (options.check != null) {
            checkBox.setText(options.check);
            checkBox.setSelected(false);
            checkBox.setForeground(ThemeManager.target().text);
            checkBox.updateIconTheme();
            if (options.destructiveCheck) checkBox.addItemListener(e ->
                    confirm.role(isChecked() ? DialogButton.Role.DANGER : options.role));
            footer.add(checkBox, BorderLayout.CENTER);
        }
        if (safe == null) safe = alternative;
        if (options.preferCancel && safe != null) confirm.setDefaultCapable(false);
        getRootPane().setDefaultButton(options.preferCancel && safe != null ? safe : confirm);
        footer.add(actions, BorderLayout.SOUTH);
        return footer;
    }

    private DialogButton addAction(CustomPanel row, String text, int result) {
        if (text == null || text.isEmpty()) {
            if (result != ConfirmDialogOptions.YES) return null;
            text = getText("action.ok");
        }
        if (row.getComponentCount() > 1) row.add(Box.createHorizontalStrut(scale(9)));
        DialogButton button = new DialogButton(text, null);
        button.addActionListener(e -> {
            if (closing) return;
            response = result;
            close();
        });
        row.add(button);
        return button;
    }

    // 展开时仅更新滚动区，保留窗口大小、勾选状态和操作按钮位置。
    private void updateBody() {
        StringBuilder text = new StringBuilder(options.body);
        int count = expanded ? options.items.size() : Math.min(options.items.size(), PREVIEW_COUNT);
        for (int i = 0; i < count; i++) {
            if (text.length() > 0) text.append('\n');
            text.append(options.items.get(i));
        }
        body.setText(text.toString());
        body.setCaretPosition(0);
        scroll.getViewport().setViewPosition(new Point());
    }

    private boolean canFade() {
        return !ThemeManager.reduceMotion && getGraphicsConfiguration().getDevice()
                .isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.TRANSLUCENT);
    }

    private void beginFade() {
        startOpacity = getOpacity();
        started = System.nanoTime();
        fade.restart();
    }

    private void animate() {
        float fraction = Math.min(1f, (System.nanoTime() - started) / (closing ? 100_000_000f : 140_000_000f));
        float eased = fraction * fraction * (3f - 2f * fraction);
        setOpacity(startOpacity + ((closing ? 0f : 1f) - startOpacity) * eased);
        if (fraction < 1f) return;
        fade.stop();
        if (closing) super.close();
    }

    @Override
    protected void close() {
        if (closing) return;
        closing = true;
        checkBox.setEnabled(false);
        if (isShowing() && canFade()) beginFade();
        else super.close();
    }
}
