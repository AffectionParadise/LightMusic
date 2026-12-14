package net.doge.ui.widget.textarea;

import net.doge.ui.UiAppearance;
import lombok.Setter;
import lombok.Getter;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.theme.Colors;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.base.ExtendedOpacitySupported;
import net.doge.ui.widget.base.TextSelectionTheme;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.border.InputFocusOutline;
import net.doge.ui.widget.button.ClearTextButton;
import net.doge.ui.widget.scrollpane.viewport.CustomViewport;
import net.doge.util.core.text.StringUtil;

import javax.swing.*;
import javax.swing.event.ChangeListener;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

@Getter
@Setter
public class CustomTextArea extends JTextArea implements ExtendedOpacitySupported {
    private static final HDEmptyBorder BORDER = new HDEmptyBorder(5, 10, 5, 10);
    private final ClearTextButton clearButton;
    private final InputFocusOutline focusOutline;
    private final ChangeListener viewportChanged = e -> positionClearButton();

    @Getter
    private float extendedOpacity = 1f;

    public CustomTextArea(int rows, int columns) {
        super(rows, columns);
        focusOutline = new InputFocusOutline(this, this::repaintFocusOutline);
        clearButton = new ClearTextButton(this);
        init();
    }

    // 解决设置文本后不刷新的问题
    private void init() {
        UiAppearance.track(this);
        setOpaque(false);
        setBackground(Colors.TRANSPARENT);
        setFocusable(false);
        setLineWrap(true);
        setWrapStyleWord(true);
        setFont(Fonts.NORMAL);
        setForeground(ThemeManager.target().text);
        setCaretColor(ThemeManager.target().text);
        setDisabledTextColor(ThemeManager.target().disabled);
        TextSelectionTheme.apply(this);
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

    @Override
    public void addNotify() {
        super.addNotify();
        if (getParent() instanceof JViewport) ((JViewport) getParent()).addChangeListener(viewportChanged);
        positionClearButton();
    }

    @Override
    public void removeNotify() {
        if (getParent() instanceof JViewport) ((JViewport) getParent()).removeChangeListener(viewportChanged);
        super.removeNotify();
    }

    @Override
    public void doLayout() {
        super.doLayout();
        positionClearButton();
    }

    // 滚动时始终让清除按钮留在当前可视区域
    private void positionClearButton() {
        Rectangle bounds = getParent() instanceof JViewport
                ? ((JViewport) getParent()).getViewRect() : new Rectangle(getSize());
        clearButton.positionInside(bounds, false);
    }

    // 多行输入框滚动时由视口重绘固定在边缘的焦点边框
    private void repaintFocusOutline() {
        if (getParent() instanceof CustomViewport) getParent().repaint();
        else repaint();
    }

    // 视口在文字边缘渐隐之后绘制边框
    public void paintFocusOutline(Graphics g, int width, int height) {
        focusOutline.paint(g, width, height, extendedOpacity);
    }

    @Override
    public Insets getInsets(Insets insets) {
        Insets result = super.getInsets(insets);
        return clearButton == null ? result : clearButton.reserveSpace(result);
    }

    @Override
    public Insets getInsets() {
        return getInsets(new Insets(0, 0, 0, 0));
    }

    // 需要焦点时，先设置可聚焦的
    @Override
    public void requestFocus() {
        setFocusable(true);
        super.requestFocus();
    }

    @Override
    public void setText(String t) {
        super.setText(t);
        // 解决设置文本后不刷新的问题
        revalidate();
    }

    // 是否为空文本
    public boolean isTextEmpty() {
        return StringUtil.isEmpty(getText());
    }

    public void setCaretVisible(boolean visible) {
        getCaret().setVisible(visible);
    }

    @Override
    public void setExtendedOpacity(float extendedOpacity) {
        this.extendedOpacity = extendedOpacity;
        clearButton.setExtendedOpacity(extendedOpacity);
        repaintFocusOutline();
    }

    @Override
    public void setTreeExtendedOpacity(float extendedOpacity) {
        SwingUtil.setTreeExtendedOpacity(this, extendedOpacity);
    }

    @Override
    public void paintComponent(Graphics g) {
        Graphics2D g2d = GraphicsUtil.setup(g.create());
        int w = getWidth(), h = getHeight();
        // 画背景
        Color foreColor = getForeground();
        g2d.setColor(foreColor);
        GraphicsUtil.srcOver(g2d, extendedOpacity * 0.2f);
        int arc = ScaleUtil.scale(10);
        g2d.fillRoundRect(0, 0, w, h, arc, arc);
        if (!(getParent() instanceof CustomViewport)) paintFocusOutline(g2d, w, h);
        GraphicsUtil.srcOver(g2d, extendedOpacity);
        super.paintComponent(g2d);
        g2d.dispose();
    }
}
