package net.doge.ui.catalog.detail;

import net.doge.i18n.I18n;
import net.doge.ui.core.layout.KeywordFlowLayout;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.toolbar.WrappingToolBar;

import javax.swing.*;
import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 分类、播放和分页共用一行，按需展开本页查找。
final class DetailActions extends CustomPanel {
    private static final int GAP = scale(8);
    final WrappingToolBar tabs = new WrappingToolBar(this::availableWidth);
    private final KeywordFlowLayout pages = new KeywordFlowLayout();
    private JComponent pagination;
    private LayoutManager originalLayout;
    private final DialogButton play = new DialogButton(), append = new DialogButton();
    private ImageIcon findIcon;
    private String appendLabel;
    final CustomTextField search = new CustomTextField(12, true) {
        @Override
        public void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (findIcon != null) findIcon.paintIcon(this, g, scale(10), (getHeight() - findIcon.getIconHeight()) / 2);
        }
    };

    DetailActions(Runnable playAction, Runnable appendAction) {
        super(null);
        for (DialogButton button : new DialogButton[]{play, append}) {
            button.setBorder(new HDEmptyBorder(4, 11, 4, 11));
            button.setIconTextGap(scale(6));
            button.setFocusable(true);
            add(button);
        }
        play.addActionListener(e -> playAction.run());
        append.addActionListener(e -> appendAction.run());
        search.setBorder(new HDEmptyBorder(4, 32, 4, 8));
        search.setVisible(false);
        add(search);
        add(tabs);
        pages.setHgap(scale(3));
        pages.setVgap(scale(1));
        refresh();
    }

    // 分页组件也供外层搜索结果使用，退出详情时还原原来的布局。
    void install(JComponent controls) {
        pagination = controls;
        originalLayout = controls.getLayout();
        controls.setLayout(pages);
        add(controls);
    }

    void release() {
        if (pagination == null) return;
        remove(pagination);
        pagination.setLayout(originalLayout);
        pagination = null;
    }

    void showActions(boolean music, boolean filtering) {
        play.setVisible(music);
        append.setVisible(music);
        search.setVisible(music && filtering);
    }

    // 图标从外部资源包取色，保留输入值和当前光标。
    void refresh() {
        ThemeColors colors = ThemeManager.target();
        play.setForeground(colors.accent);
        play.setIcon(ThemeIcon.load("player.play", 16).tint(colors.accent));
        append.setForeground(colors.text);
        append.setIcon(ThemeIcon.load("player.append", 17).tint(colors.text));
        appendLabel = I18n.getText("detail.append");
        append.setText(appendLabel);
        append.setToolTipText(null);
        append.getAccessibleContext().setAccessibleName(appendLabel);
        findIcon = ThemeIcon.load("action.search", 15).tint(colors.secondary);
        search.setHintText(I18n.getText("detail.find"));
        search.getAccessibleContext().setAccessibleName(I18n.getText("detail.find"));
        search.updateTheme();
        revalidate();
        repaint();
    }

    // 多选、筛选和整页播放使用同一份数量，空结果不可操作。
    void update(String key, int count) {
        String text = I18n.getText(key) + (count > 0 ? "  " + count : "");
        if (!text.equals(play.getText())) play.setText(text);
        play.setEnabled(count > 0);
        append.setEnabled(count > 0);
    }

    private int availableWidth() {
        return Math.max(1, getParent() == null ? getWidth() : getParent().getWidth());
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(1, arrange(availableWidth(), false));
    }

    @Override
    public void doLayout() {
        arrange(getWidth(), true);
    }

    // 优先保留一行分类和操作，空间不足时将追加缩为图标，再让分页整体换行。
    private int arrange(int width, boolean layout) {
        Dimension nav = tabs.isVisible() ? tabs.getPreferredSize() : new Dimension();
        Dimension pager = pagination == null || !pagination.isVisible() ? new Dimension()
                : pages.layoutRows(pagination, width, false);
        int gap = nav.width == 0 ? 0 : GAP;
        int actions = 0, actionHeight = 0, playWidth = 0, appendWidth = 0;
        boolean stacked = false;
        if (play.isVisible()) {
            Dimension start = play.getPreferredSize();
            actionHeight = Math.max(start.height, append.getPreferredSize().height);
            Insets padding = append.getInsets();
            appendWidth = padding.left + padding.right + append.getIcon().getIconWidth()
                    + append.getIconTextGap() + append.getFontMetrics(append.getFont()).stringWidth(appendLabel);
            int left = nav.width + gap + start.width + GAP;
            boolean compact = left + appendWidth > width
                    || left + appendWidth + GAP + pager.width > width && left + actionHeight + GAP + pager.width <= width;
            if (layout && compact != (append.getText() == null)) {
                append.setText(compact ? null : appendLabel);
                append.setToolTipText(compact ? appendLabel : null);
            }
            if (compact) appendWidth = actionHeight;
            playWidth = Math.min(start.width, Math.max(0, width - appendWidth - GAP));
            actions = playWidth + GAP + appendWidth;
            stacked = nav.width + gap + actions > width;
        }
        // 分类独占首行时，分页只与下一行的播放操作对齐。
        int top = stacked ? nav.height : 0;
        int x = stacked ? 0 : nav.width + gap;
        boolean wrap = pager.width > 0 && x + actions + GAP + pager.width > width;
        int rowHeight = Math.max(actionHeight, stacked ? 0 : nav.height);
        if (!wrap) rowHeight = Math.max(rowHeight, pager.height);
        int row = top + rowHeight;
        if (layout) {
            if (tabs.isVisible())
                tabs.setBounds(0, stacked ? 0 : (rowHeight - nav.height) / 2, nav.width, nav.height);
            if (play.isVisible()) {
                int y = top + (rowHeight - actionHeight) / 2;
                play.setBounds(x, y, playWidth, actionHeight);
                append.setBounds(x + playWidth + GAP, y, appendWidth, actionHeight);
            }
            if (pager.width > 0) {
                int y = wrap ? row : top + (rowHeight - pager.height) / 2;
                pagination.setBounds(width - pager.width, y, pager.width, pager.height);
            }
        }
        if (wrap) row += pager.height;
        if (search.isVisible()) {
            int height = search.getPreferredSize().height;
            if (layout) search.setBounds(0, row + GAP, Math.min(width, scale(340)), height);
            row += GAP + height;
        }
        return row;
    }
}
