package net.doge.ui.widget.dialog.base;

import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.theme.Theme;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.text.HtmlUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;

/**
 * @author Doge
 * @description 抽象含标题对话框
 * @date 2021/1/5
 */
public abstract class AbstractTitledDialog<W extends Window> extends AbstractShadowDialog<W> {
    protected final CustomPanel topPanel = new CustomPanel();
    protected final CustomLabel titleLabel = new CustomLabel();
    private final CustomPanel windowCtrlPanel = new CustomPanel();
    protected final CustomButton closeButton = new CustomButton();
    private final String title;
    private static final int TITLE_MAX_LENGTH = 60;

    public AbstractTitledDialog(W f, String title) {
        this(f, f, title);
    }

    // 子对话框使用实际父窗口定位，并从主窗口获取主题背景。
    protected AbstractTitledDialog(Window owner, W context, String title) {
        super(owner, context, true);
        this.title = title;
    }

    // 初始化标题栏
    // 连续观看时复用标题栏，不重复注册拖动或关闭事件。
    protected final void updateDialogTitle(String title) {
        titleLabel.setToolTipText(null);
        int textWidth = getWidth() > 0 ? Math.max(1, Math.min(ScaleUtil.scale(560), getWidth() - ScaleUtil.scale(90)))
                : ScaleUtil.scale(560);
        String plainTitle = title != null && title.startsWith("<html>") ? HtmlUtil.strip(title) : title;
        String shortened = StringUtil.shorten(plainTitle, TITLE_MAX_LENGTH);
        titleLabel.setText(SwingText.renderFontFallback(SwingText.wrapLineByWidth(shortened, textWidth, titleLabel.getFont().getSize())));
        if (plainTitle != null && !plainTitle.equals(shortened))
            titleLabel.setToolTipText(SwingText.renderFontFallback(plainTitle));
        setTitle(HtmlUtil.strip(title));
    }

    protected void initTitleBar() {
        // 解决 setUndecorated(true) 后窗口不能拖动的问题
        Point origin = new Point();
        topPanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                origin.x = e.getX();
                origin.y = e.getY();
            }
        });
        topPanel.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                // mouseDragged 不能正确返回 button 值，需要借助此方法
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                Point p = getLocation();
                setLocation(p.x + e.getX() - origin.x, p.y + e.getY() - origin.y);
            }
        });

        titleLabel.setFont(Fonts.NORMAL_TITLE2);
        updateDialogTitle(title);

        Theme theme = ThemeManager.displayed();
        Color textColor = theme.getTextColor();

        titleLabel.setForeground(textColor);
        titleLabel.setHorizontalAlignment(SwingConstants.LEFT);
        titleLabel.setPreferredSize(new Dimension(ScaleUtil.scale(600),
                Math.max(ScaleUtil.scale(30), titleLabel.getPreferredSize().height)));
        HDFlowLayout fl = new HDFlowLayout(HDFlowLayout.RIGHT);
        windowCtrlPanel.setLayout(fl);
        windowCtrlPanel.setMinimumSize(new HDDimension(40, 30));
        windowCtrlPanel.add(createCloseSlot(closeButton));
        topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.X_AXIS));
        topPanel.add(titleLabel);
        topPanel.add(CustomBox.createHorizontalGlue());
        topPanel.add(windowCtrlPanel);
        topPanel.setBorder(new HDEmptyBorder(5, 15, 0, 15));
        globalPanel.add(topPanel, BorderLayout.NORTH);
    }
}
