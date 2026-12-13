package net.doge.ui.shell;

import net.doge.i18n.I18n;
import net.doge.infra.image.ScaleUtil;
import net.doge.platform.DesktopUtil;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.theme.ThemeIcon;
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
        Rectangle bounds = SwingUtil.usableBounds(owner.getGraphicsConfiguration());
        setSize(Math.min(ScaleUtil.scale(704), bounds.width), Math.min(ScaleUtil.scale(638), bounds.height));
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

    // 指南的按钮、快捷键和顶部导航共用同一个选中页。
    final void enablePageNavigation() {
        CustomPanel footer = new CustomPanel(new BorderLayout());
        footer.setBorder(new HDEmptyBorder(0, 20, 16, 20));
        DialogButton previous = pageButton("toolbar.previousPage", "page.previous", SwingConstants.RIGHT);
        DialogButton next = pageButton("toolbar.nextPage", "page.next", SwingConstants.LEFT);
        CustomLabel count = new CustomLabel();
        count.setHorizontalAlignment(SwingConstants.CENTER);
        count.setForeground(textColor);
        count.setFont(Fonts.NORMAL_TINY);
        previous.addActionListener(e -> tabs.setSelectedIndex(tabs.getSelectedIndex() - 1));
        next.addActionListener(e -> {
            int index = tabs.getSelectedIndex();
            if (index == pages.length - 1) close();
            else tabs.setSelectedIndex(index + 1);
        });
        getRootPane().registerKeyboardAction(e -> previous.doClick(0), KeyStroke.getKeyStroke("alt LEFT"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> {
                    if (tabs.getSelectedIndex() < pages.length - 1) next.doClick(0);
                }, KeyStroke.getKeyStroke("alt RIGHT"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        Runnable update = () -> {
            int index = tabs.getSelectedIndex();
            previous.setEnabled(index > 0);
            boolean last = index == pages.length - 1;
            next.setText(I18n.getText(last ? "guide.acknowledge" : "toolbar.nextPage"));
            next.setThemedIcon(ThemeIcon.load(last ? "window.close" : "page.next", 17));
            count.setText(String.format(I18n.getText("page.summary"), index + 1, pages.length));
        };
        tabs.addChangeListener(e -> update.run());
        update.run();
        CustomBox actions = CustomBox.createHorizontalBox();
        actions.add(previous);
        actions.add(Box.createHorizontalStrut(ScaleUtil.scale(10)));
        actions.add(next);
        footer.add(Box.createHorizontalStrut(actions.getPreferredSize().width), BorderLayout.WEST);
        footer.add(count, BorderLayout.CENTER);
        footer.add(actions, BorderLayout.EAST);
        globalPanel.add(footer, BorderLayout.SOUTH);
    }

    // 按文字实际宽度扩展点击区域，箭头分别朝向页面外侧。
    private DialogButton pageButton(String key, String icon, int textPosition) {
        DialogButton button = new DialogButton(I18n.getText(key), textColor);
        button.setFont(Fonts.NORMAL_TINY);
        button.setThemedIcon(ThemeIcon.load(icon, 17));
        button.setBorder(new HDEmptyBorder(5, 9, 5, 9));
        button.setIconTextGap(ScaleUtil.scale(6));
        button.setHorizontalTextPosition(textPosition);
        Dimension size = button.getPreferredSize();
        if ("toolbar.nextPage".equals(key)) {
            FontMetrics metrics = button.getFontMetrics(button.getFont());
            size.width += Math.max(0, metrics.stringWidth(I18n.getText("guide.acknowledge")) - metrics.stringWidth(button.getText()));
        }
        size.width = Math.max(size.width, ScaleUtil.scale(102));
        size.height = Math.max(size.height, ScaleUtil.scale(40));
        button.setPreferredSize(size);
        button.setMaximumSize(size);
        return button;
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
