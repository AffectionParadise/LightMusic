package net.doge.ui.shell;

import net.doge.i18n.I18n;
import net.doge.infra.image.ScaleUtil;
import net.doge.platform.DesktopUtil;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.scrollpane.CustomScrollPane;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.Arrays;

// 指南与关于共用的分栏阅读窗口，按当前屏幕、字体和主题排版。
abstract class InformationDialog extends AbstractTitledDialog<Window> {
    private final Color textColor = ThemeManager.target().text;
    private final CustomScrollPane scroll = new CustomScrollPane();
    private final SegmentedControl tabs;
    private final CustomPanel[] pages;
    private final int lineWidth;

    InformationDialog(Window owner, String title, String... topics) {
        super(owner, I18n.getText(title));
        GraphicsConfiguration screen = owner.getGraphicsConfiguration();
        Rectangle bounds = screen.getBounds();
        Insets edges = Toolkit.getDefaultToolkit().getScreenInsets(screen);
        setSize(Math.min(ScaleUtil.scale(704), bounds.width - edges.left - edges.right),
                Math.min(ScaleUtil.scale(638), bounds.height - edges.top - edges.bottom));
        lineWidth = Math.max(1, getWidth() - pixels * 2 - ScaleUtil.scale(118));
        initTitleBar();
        getRootPane().registerKeyboardAction(e -> close(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        titleLabel.setPreferredSize(null);
        pages = new CustomPanel[topics.length];
        tabs = new SegmentedControl(Arrays.stream(topics).map(I18n::getText).toArray(String[]::new));
        tabs.addChangeListener(e -> displayTopic());
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        CustomPanel body = new CustomPanel(new BorderLayout(0, ScaleUtil.scale(14)));
        body.setBorder(new HDEmptyBorder(10, 20, 18, 20));
        body.add(tabs, BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);
        globalPanel.add(body, BorderLayout.CENTER);
    }

    // 显示时只组装当前主题，切换后再读取对应文案。
    public final void showDialog() {
        displayTopic();
        updateBgImg();
        setLocationRelativeTo(f);
        trackVisibility(true);
        setVisible(true);
    }

    // 每次切换从首条开始，短页面贴顶，长页面仅纵向滚动。
    private void displayTopic() {
        int index = tabs.getSelectedIndex();
        if (pages[index] == null) {
            CustomBox articles = CustomBox.createVerticalBox();
            populate(articles, index);
            CustomPanel page = new CustomPanel(new BorderLayout());
            page.add(articles, BorderLayout.NORTH);
            pages[index] = page;
        }
        scroll.setViewportView(pages[index]);
        scroll.scrollToTop();
    }

    // 按主题顺序添加说明卡片。
    abstract void populate(CustomBox articles, int topic);

    // 分别排版小标题和正文，正文按字形宽度换行并保留显式分行。
    final RoundedCard article(CustomBox articles, String key, Object... args) {
        if (articles.getComponentCount() > 0) articles.add(Box.createVerticalStrut(ScaleUtil.scale(12)));
        RoundedCard card = new RoundedCard(.08f, false, new BorderLayout(0, ScaleUtil.scale(8)));
        card.setBorder(new HDEmptyBorder(15, 18, 15, 18));
        CustomLabel heading = new CustomLabel(I18n.getText(key));
        heading.setFont(Fonts.NORMAL.deriveFont(Font.BOLD, (float) Fonts.NORMAL.getSize() + ScaleUtil.scale(2)));
        heading.setForeground(textColor);
        heading.setHorizontalAlignment(SwingConstants.LEADING);
        card.add(heading, BorderLayout.NORTH);
        String text = I18n.getText(key + ".body");
        if (args.length > 0) text = String.format(text, args);
        CustomBox paragraphs = CustomBox.createVerticalBox();
        for (String line : text.split("\\n")) {
            if (paragraphs.getComponentCount() > 0) paragraphs.add(Box.createVerticalStrut(ScaleUtil.scale(6)));
            CustomLabel paragraph = new CustomLabel(SwingText.renderFontFallback(
                    SwingText.wrapLineByWidth(line, lineWidth, Fonts.NORMAL.getSize())));
            paragraph.setAlignmentX(LEFT_ALIGNMENT);
            paragraph.setHorizontalAlignment(SwingConstants.LEADING);
            paragraph.setMaximumSize(new Dimension(Integer.MAX_VALUE, paragraph.getPreferredSize().height));
            paragraph.setForeground(textColor);
            paragraph.setOpacity(.88f);
            paragraphs.add(paragraph);
        }
        card.add(paragraphs, BorderLayout.CENTER);
        articles.add(card);
        return card;
    }

    // 使用项目统一按钮样式打开明确指定的外部链接。
    final DialogButton link(String key, String url) {
        DialogButton button = new DialogButton(I18n.getText(key), textColor);
        button.addActionListener(e -> DesktopUtil.browse(url));
        return button;
    }

    // 链接紧随对应的说明文字，便于区分不同项目的来源。
    final void links(RoundedCard card, DialogButton... buttons) {
        CustomBox actions = CustomBox.createHorizontalBox();
        for (DialogButton button : buttons) {
            if (actions.getComponentCount() > 0) actions.add(Box.createHorizontalStrut(ScaleUtil.scale(10)));
            actions.add(button);
        }
        actions.add(Box.createHorizontalGlue());
        card.add(actions, BorderLayout.SOUTH);
    }
}
