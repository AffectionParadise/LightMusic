package net.doge.ui.catalog.detail;

import net.doge.i18n.I18n;
import net.doge.ui.core.layout.KeywordFlowLayout;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.toolbar.WrappingToolBar;

import javax.swing.*;
import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 分类、播放和分页共用工具栏，歌曲页右侧常驻本页查找。
final class DetailActions extends CustomPanel {
    private static final int GAP = scale(8);
    final WrappingToolBar tabs = new WrappingToolBar(this::availableWidth);
    private final KeywordFlowLayout pages = new KeywordFlowLayout();
    private JComponent pagination;
    private LayoutManager originalLayout;
    private final DialogButton play = new DialogButton().compact().role(DialogButton.Role.PRIMARY), append = new DialogButton().compact();
    final CustomButton deselect = CustomButton.icon("window.close", "list.clearSelection", 34);
    private String appendLabel;
    final CustomTextField search = new CustomTextField(12, true);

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
        search.setVisible(false);
        deselect.setFocusable(true);
        deselect.setVisible(false);
        add(deselect);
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

    void showActions(boolean music) {
        play.setVisible(music);
        append.setVisible(music);
        if (!music) deselect.setVisible(false);
        search.setVisible(music);
    }

    // 图标从外部资源包取色，保留输入值和当前光标。
    void refresh() {
        ThemeColors colors = ThemeManager.target();
        play.setIcon(ThemeIcon.load("player.play", 16).tint(colors.onAccent));
        append.setForeground(colors.text);
        append.setIcon(ThemeIcon.load("player.append", 17).tint(colors.text));
        appendLabel = I18n.getText("detail.append");
        append.setText(appendLabel);
        append.setToolTipText(null);
        append.getAccessibleContext().setAccessibleName(appendLabel);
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
        deselect.setVisible("detail.selected".equals(key));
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

    // 宽屏同排，空间不足时把分类与分页放在首行，播放和查找仍然成对排列。
    private int arrange(int width, boolean layout) {
        Dimension nav = tabs.isVisible() ? tabs.getPreferredSize() : new Dimension();
        Dimension pager = pagination == null || !pagination.isVisible() ? new Dimension()
                : pages.layoutRows(pagination, width, false);
        int left = nav.width == 0 ? 0 : nav.width + GAP;
        int right = pager.width == 0 ? 0 : pager.width + GAP;
        int minField = scale(164), maxField = scale(240);
        boolean music = play.isVisible();
        int height = 0, playWidth = 0, appendWidth = 0, actions = 0;
        if (music) {
            Dimension start = play.getPreferredSize();
            height = Math.max(start.height, append.getPreferredSize().height);
            Insets padding = append.getInsets();
            appendWidth = padding.left + padding.right + append.getIcon().getIconWidth()
                    + append.getIconTextGap() + append.getFontMetrics(append.getFont()).stringWidth(appendLabel);
            int tools = GAP + (deselect.isVisible() ? GAP + height : 0);
            int minimum = start.width + tools + height + GAP + minField;
            int available = width >= left + right + minimum ? width - left - right : width;
            boolean compact = start.width + tools + appendWidth + GAP + minField > available;
            if (layout && compact != (append.getText() == null)) {
                append.setText(compact ? null : appendLabel);
                append.setToolTipText(compact ? appendLabel : null);
            }
            if (compact) appendWidth = height;
            playWidth = Math.min(start.width, Math.max(0, width - appendWidth - tools));
            actions = playWidth + appendWidth + tools;
        }

        boolean split = music && left + right > 0 && left + right + actions + GAP + minField > width;
        boolean wrapPager = pager.width > 0 && left + pager.width > width;
        boolean wrapField = music && actions + GAP + minField > width;
        int fieldHeight = music ? search.getPreferredSize().height : 0;
        int controlsHeight = Math.max(height, wrapField ? 0 : fieldHeight);
        int topHeight = Math.max(nav.height, wrapPager ? 0 : pager.height);
        if (!split) topHeight = Math.max(topHeight, controlsHeight);
        int top = split ? topHeight + (wrapPager ? pager.height : 0) : 0;
        int rowHeight = split ? controlsHeight : topHeight;
        int x = split ? 0 : left;
        int fieldWidth = Math.min(maxField, wrapField ? width : width - x - actions - GAP - (split ? 0 : right));
        if (layout) {
            if (tabs.isVisible()) tabs.setBounds(0, (topHeight - nav.height) / 2, nav.width, nav.height);
            if (pager.width > 0) {
                int end = width - (music && !split ? fieldWidth + GAP : 0);
                int y = wrapPager ? topHeight : (topHeight - pager.height) / 2;
                pagination.setBounds(end - pager.width, y, pager.width, pager.height);
            }
            if (music) {
                int y = top + (rowHeight - height) / 2;
                play.setBounds(x, y, playWidth, height);
                append.setBounds(x + playWidth + GAP, y, appendWidth, height);
                if (deselect.isVisible()) deselect.setBounds(x + actions - height, y, height, height);
                int fieldY = top + (wrapField ? rowHeight + GAP : (rowHeight - fieldHeight) / 2);
                search.setBounds(width - fieldWidth, fieldY, fieldWidth, fieldHeight);
            }
        }
        return top + rowHeight + (wrapField ? GAP + fieldHeight : 0) + (!split && wrapPager ? pager.height : 0);
    }
}
