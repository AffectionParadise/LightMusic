package net.doge.ui.catalog;

import net.doge.i18n.I18n;
import net.doge.ui.widget.base.PopupHost;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.menu.CustomMenuItem;
import net.doge.ui.widget.menu.CustomPopupMenu;
import net.doge.ui.widget.dialog.TipDialog;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.textfield.filter.LimitedDocumentFilter;

import java.awt.*;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

// 收藏、音乐馆和推荐共用的分页控件。每次操作按当前页面选择列表或详情的分页状态。
public final class PageControls {
    private final CustomButton first = button("page.first", "toolbar.firstPage");
    private final CustomButton previous = button("page.previous", "toolbar.previousPage");
    private final CustomButton next = button("page.next", "toolbar.nextPage");
    private final CustomButton last = button("page.last", "toolbar.lastPage");
    private final CustomButton more = button("player.more", "menu.more");
    private final CustomButton jump = button("page.jump", "toolbar.goToPage");
    private final CustomTextField number = new CustomTextField(3);

    // 只在创建控件时读取图标，沿用公共主题和语言刷新机制。
    private static CustomButton button(String icon, String tip) {
        return CustomButton.icon(icon, tip, 30);
    }

    // 按原顺序放入外层流式布局，保留现有的刷新动作与页数文本。
    public void install(Window owner, Container row, Component count, Component refresh, Supplier<Page> active) {
        number.setDocumentFilter(new LimitedDocumentFilter(0, Integer.MAX_VALUE));
        first.addActionListener(e -> navigate(owner, active.get(), Move.FIRST));
        previous.addActionListener(e -> navigate(owner, active.get(), Move.PREVIOUS));
        next.addActionListener(e -> navigate(owner, active.get(), Move.NEXT));
        last.addActionListener(e -> navigate(owner, active.get(), Move.LAST));
        jump.addActionListener(e -> navigate(owner, active.get(), Move.JUMP));
        row.add(first);
        row.add(previous);
        row.add(count);
        row.add(next);
        row.add(last);
        row.add(more);
        CustomPopupMenu menu = new CustomPopupMenu(owner instanceof PopupHost host ? host : null);
        for (CustomButton target : new CustomButton[]{first, last}) {
            CustomMenuItem item = new CustomMenuItem(target.getToolTipText());
            item.setIcon(target.getIcon());
            item.setEnabled(target.isEnabled());
            target.addPropertyChangeListener("enabled", e -> item.setEnabled(target.isEnabled()));
            target.addPropertyChangeListener("icon", e -> item.setIcon(target.getIcon()));
            target.addPropertyChangeListener("ToolTipText", e -> item.setText(target.getToolTipText()));
            item.addActionListener(e -> {
                if (target.isEnabled()) target.doClick(0);
            });
            menu.add(item);
        }
        menu.bindToButton(more);
        row.add(refresh);
        row.add(number);
        row.add(jump);
        number.getAccessibleContext().setAccessibleName(I18n.getText("toolbar.goToPage"));
        Runnable sync = () -> update(row, count, active.get());
        count.addPropertyChangeListener("text", e -> javax.swing.SwingUtilities.invokeLater(sync));
        row.addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentShown(java.awt.event.ComponentEvent e) { sync.run(); }
            public void componentResized(java.awt.event.ComponentEvent e) { sync.run(); }
        });
        javax.swing.SwingUtilities.invokeLater(sync);
    }

    // 保留刷新和来源选择器，单页收起翻页区域，未知总量只开放可判定的方向。
    private void update(Container row, Component count, Page page) {
        if (page == null) return;
        boolean many = page.maximum != 1;
        int width = row.getParent() == null ? 0 : row.getParent().getWidth();
        boolean compact = width > 0 && width < net.doge.infra.image.ScaleUtil.scale(680);
        boolean jumpable = many && (page.maximum > 5 || page.maximum <= 0);
        previous.setVisible(many);
        next.setVisible(many);
        count.setVisible(many);
        first.setVisible(many && !compact);
        last.setVisible(many && !compact);
        more.setVisible(compact && (page.maximum > 2 || page.maximum <= 0 && page.current > 1));
        previous.setEnabled(page.current > 1);
        first.setEnabled(page.current > 1);
        next.setEnabled(page.maximum <= 0 || page.current < page.maximum);
        last.setEnabled(page.maximum > 0 && page.current < page.maximum);
        number.setVisible(jumpable);
        jump.setVisible(jumpable);
        if (!jumpable && !number.getText().isEmpty()) number.setText("");
    }

    public boolean editing() {
        return number.hasFocus();
    }

    public void jump() {
        jump.doClick();
    }

    // 跳页后清空输入，翻页时保留尚未提交的文本。
    private void navigate(Window owner, Page page, Move move) {
        String input = number.getText();
        if (move == Move.JUMP) number.setText("");
        String problem = page.move(move, input);
        if (problem != null) new TipDialog(owner, I18n.getText(problem)).showDialog();
    }

    enum Move {FIRST, PREVIOUS, NEXT, LAST, JUMP}

    // 一次点击只读取一份页码快照，页数未知时仍允许下一页，但不能跳到负数页。
    public static final class Page {
        private final int current;
        private final int maximum;
        private final IntConsumer load;

        public Page(int current, int maximum, IntConsumer load) {
            this.current = current;
            this.maximum = maximum;
            this.load = load;
        }

        // 统一处理边界、空输入和整数溢出，合法请求只提交一次。
        String move(Move move, String input) {
            int target;
            switch (move) {
                case FIRST:
                case PREVIOUS:
                    if (current <= 1) return "page.first";
                    target = move == Move.FIRST ? 1 : current - 1;
                    break;
                case LAST:
                case NEXT:
                    if (maximum > 0 && current >= maximum || current == Integer.MAX_VALUE) return "page.last";
                    if (move == Move.LAST && maximum <= 0) return "page.unknownTotal";
                    target = move == Move.LAST ? maximum : current + 1;
                    break;
                case JUMP:
                    if (input.isEmpty()) return null;
                    try {
                        target = Integer.parseInt(input);
                    } catch (NumberFormatException invalid) {
                        return "page.invalid";
                    }
                    break;
                default:
                    throw new AssertionError(move);
            }
            if (target < 1 || maximum > 0 && target > maximum) return "page.invalid";
            if (target != current) load.accept(target);
            return null;
        }
    }
}
