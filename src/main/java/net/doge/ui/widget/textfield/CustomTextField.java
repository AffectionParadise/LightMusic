package net.doge.ui.widget.textfield;

import net.doge.ui.UiAppearance;
import lombok.Getter;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.theme.Colors;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.TextSelectionTheme;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.border.InputFocusOutline;
import net.doge.ui.widget.button.ClearTextButton;
import net.doge.ui.widget.textfield.listener.TextFieldHintListener;
import net.doge.util.core.text.StringUtil;

import javax.swing.*;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.DocumentFilter;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class CustomTextField extends JTextField implements ExtendedOpacitySupported {
    private static final HDEmptyBorder BORDER = new HDEmptyBorder(5, 10, 5, 10);

    // 是否在占位状态
    @Getter
    private boolean hintHolding;
    private TextFieldHintListener hintListener;
    private final InputFocusOutline focusOutline;
    private final ClearTextButton clearButton;
    @Getter
    private float extendedOpacity = 1f;

    public CustomTextField(int length) {
        this(length, false);
    }

    // 工具栏搜索框使用左对齐和紧凑尺寸
    public CustomTextField(int length, boolean search) {
        this(length, search, true);
    }

    // 复合输入框可由外层容器绘制背景和焦点边框
    protected CustomTextField(int length, boolean search, boolean paintInputSurface) {
        super(length);
        focusOutline = paintInputSurface ? new InputFocusOutline(this, this::repaint) : null;
        clearButton = new ClearTextButton(this);
        init(search);
    }

    // 解决设置文本后不刷新的问题
    private void init(boolean search) {
        UiAppearance.track(this);
        setOpaque(false);
        setBackground(Colors.TRANSPARENT);
        setFocusable(false);
        setHorizontalAlignment(search ? LEADING : CENTER);
        setFont(Fonts.NORMAL);
        setForeground(ThemeManager.target().text);
        setCaretColor(ThemeManager.target().text);
        setDisabledTextColor(ThemeManager.target().disabled);
        TextSelectionTheme.apply(this);
        if (search)
            setMaximumSize(new Dimension(ScaleUtil.scale(260), HDDimension.inputHeight(getFontMetrics(getFont()))));
        setBorder(BORDER);
        add(clearButton);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocus();
                setCaretVisible(true);
            }
        });
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                setFocusable(false);
                setCaretVisible(false);
                repaint();
            }
        });
    }

    // 保留页面明确指定的尺寸，普通单行输入框与下拉框和微调器使用统一高度
    @Override
    public Dimension getPreferredSize() {
        Dimension size = super.getPreferredSize();
        if (!isPreferredSizeSet())
            size.height = Math.max(size.height, HDDimension.inputHeight(getFontMetrics(getFont())));
        return size;
    }

    // 普通输入框按列数限制宽度，工具栏搜索框使用统一的宽度上限
    @Override
    public Dimension getMaximumSize() {
        return isMaximumSizeSet() ? super.getMaximumSize() : getPreferredSize();
    }

    // 固定预留清除按钮空间，按钮出现时文本位置不会跳动
    @Override
    public Insets getInsets(Insets insets) {
        Insets result = super.getInsets(insets);
        return clearButton == null ? result : clearButton.reserveSpace(result);
    }

    @Override
    public Insets getInsets() {
        return getInsets(new Insets(0, 0, 0, 0));
    }

    @Override
    public void doLayout() {
        super.doLayout();
        clearButton.positionInside(new Rectangle(getSize()), true);
    }

    public void updateTheme() {
        updateTheme(ThemeManager.target());
    }

    // 保留提示文字与已输入文本的层次。
    public void updateTheme(ThemeColors colors) {
        setForeground(hintHolding ? colors.tertiary : colors.text);
    }

    // 需要焦点时，先设置可聚焦的
    @Override
    public void requestFocus() {
        setFocusable(true);
        super.requestFocus();
    }

    // 更换占位文本时保留已输入的内容，也不打断正在编辑的空输入框
    public void setHintText(String hintText) {
        boolean showHint = hintHolding || !hasFocus() && isTextEmpty();
        removeFocusListener(hintListener);
        if (StringUtil.notEmpty(hintText)) {
            addFocusListener(hintListener = new TextFieldHintListener(this, hintText));
            if (showHint) hintListener.toHintHoldingStatus();
        } else {
            hintListener = null;
            if (hintHolding) setText("");
        }
    }

    // 仅替换占位提示，保留用户已经输入的内容和光标
    public void refreshHint() {
        if (hintHolding && hintListener != null) hintListener.toHintHoldingStatus();
    }

    public void setHintHolding(boolean hintHolding) {
        this.hintHolding = hintHolding;
        updateTheme();
        if (clearButton != null) clearButton.refresh();
    }

    // 清除文本后同步由输入框管理的关联值
    public void setAfterClear(Runnable afterClear) {
        clearButton.setAfterClear(afterClear);
    }

    @Override
    public void setText(String t) {
        setText(t, true);
    }

    // 设置文本后决定是否中断占位属性
    public void setText(String t, boolean breakHint) {
        if (breakHint && hintHolding) setHintHolding(false);
        super.setText(t);
        // 解决设置文本后不刷新的问题
        if (hintListener != null) return;
        revalidate();
    }

    // 是否为空文本
    public boolean isTextEmpty() {
        return StringUtil.isEmpty(getText());
    }

    public void setCaretVisible(boolean visible) {
        getCaret().setVisible(visible);
    }

    // 设置文本筛选器
    public void setDocumentFilter(DocumentFilter documentFilter) {
        ((AbstractDocument) getDocument()).setDocumentFilter(documentFilter);
    }

    public void addDocumentListener(DocumentListener documentListener) {
        getDocument().addDocumentListener(documentListener);
    }

    @Override
    public void setExtendedOpacity(float extendedOpacity) {
        this.extendedOpacity = extendedOpacity;
        if (clearButton != null) clearButton.setExtendedOpacity(extendedOpacity);
        repaint();
    }

    @Override
    public void setTreeExtendedOpacity(float extendedOpacity) {
        SwingUtil.setTreeExtendedOpacity(this, extendedOpacity);
    }

    @Override
    public void paintComponent(Graphics g) {
        Graphics2D g2d = GraphicsUtil.setup(g.create());
        if (focusOutline != null) paintInputBackground(g2d);
        GraphicsUtil.srcOver(g2d, extendedOpacity);
        super.paintComponent(g2d);
        g2d.dispose();
    }

    // 绘制输入框底色，聚焦时叠加强调边框
    private void paintInputBackground(Graphics2D g2d) {
        int w = getWidth(), h = getHeight();
        int arc = ScaleUtil.scale(10);
        g2d.setColor(getForeground());
        GraphicsUtil.srcOver(g2d, extendedOpacity * 0.2f);
        g2d.fillRoundRect(0, 0, w, h, arc, arc);
        focusOutline.paint(g2d, w, h, extendedOpacity);
    }
}
