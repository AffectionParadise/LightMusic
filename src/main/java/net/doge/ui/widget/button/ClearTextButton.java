package net.doge.ui.widget.button;

import net.doge.ui.theme.ThemeIcon;
import net.doge.i18n.I18n;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;

import javax.swing.ImageIcon;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.Document;
import javax.swing.text.JTextComponent;
import java.awt.*;

/**
 * 有内容可清除时才显示的输入框按钮。
 */
public final class ClearTextButton extends CustomButton {
    private final JTextComponent field;
    private Runnable afterClear;
    private ImageIcon clearIcon;
    private Color iconColor;
    private final DocumentListener edits = new DocumentListener() {
        @Override
        public void insertUpdate(DocumentEvent e) {
            refresh();
        }

        @Override
        public void removeUpdate(DocumentEvent e) {
            refresh();
        }

        @Override
        public void changedUpdate(DocumentEvent e) {
            refresh();
        }
    };

    public ClearTextButton(JTextComponent field) {
        this.field = field;
        setPreferredSize(new HDDimension(22, 22));
        setFocusable(false);
        setRequestFocusEnabled(false);
        setToolTipText(I18n.getText("clearInputTip"));
        getAccessibleContext().setAccessibleName(getToolTipText());
        addActionListener(e -> {
            if (!isVisible()) return;
            field.requestFocus();
            field.setText("");
            if (afterClear != null) afterClear.run();
        });
        field.getDocument().addDocumentListener(edits);
        field.addPropertyChangeListener("document", e -> {
            if (e.getOldValue() instanceof Document) ((Document) e.getOldValue()).removeDocumentListener(edits);
            field.getDocument().addDocumentListener(edits);
            refresh();
        });
        field.addPropertyChangeListener("editable", e -> refresh());
        field.addPropertyChangeListener("enabled", e -> refresh());
        refresh();
    }

    // 捕获快捷键等禁止直接编辑的输入框可以同时清除关联值
    public void setAfterClear(Runnable afterClear) {
        this.afterClear = afterClear;
        refresh();
    }

    // 占位文字、空文本和只读内容没有清除入口
    public void refresh() {
        boolean hint = field instanceof CustomTextField && ((CustomTextField) field).isHintHolding();
        setVisible((field.isEditable() || afterClear != null) && field.isEnabled() && !hint
                && field.getDocument() != null && field.getDocument().getLength() > 0);
    }

    // 输入框末尾固定留出按钮位置，显隐时不会推动文字
    public Insets reserveSpace(Insets insets) {
        if (field.getComponentOrientation().isLeftToRight()) insets.right += getPreferredSize().width;
        else insets.left += getPreferredSize().width;
        return insets;
    }

    // 单行输入时垂直居中，多行输入时跟随可视区域的右上角
    public void positionInside(Rectangle bounds, boolean centerVertically) {
        Dimension size = getPreferredSize();
        int gap = ScaleUtil.scale(3);
        int x = bounds.x + (field.getComponentOrientation().isLeftToRight() ? bounds.width - size.width - gap : gap);
        int y = bounds.y + (centerVertically ? Math.max(0, (bounds.height - size.height) / 2) : gap);
        setBounds(Math.max(bounds.x, x), y, size.width, size.height);
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D canvas = GraphicsUtil.setup(g.create());
        GraphicsUtil.srcOver(canvas, getExtendedOpacity() * (getModel().isRollover() ? 1f : 0.7f));
        Color text = ThemeManager.target().text;
        if (!text.equals(iconColor)) {
            iconColor = text;
            clearIcon = ThemeIcon.dye(ThemeIcon.load("window.close", 14), text);
        }
        clearIcon.paintIcon(this, canvas, (getWidth() - clearIcon.getIconWidth()) / 2,
                (getHeight() - clearIcon.getIconHeight()) / 2);
        canvas.dispose();
    }
}
