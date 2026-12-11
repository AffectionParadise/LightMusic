package net.doge.ui.widget.list;

import net.doge.constant.core.ui.list.RendererConstants;
import net.doge.ui.widget.list.transferhandler.ListItemTransferHandler;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;

public class CustomList<E> extends JList<E> {
    private int bottomClearance;
    private CompoundBorder clearanceBorder;

    public CustomList() {
        init();
    }

    public CustomList(ListModel<E> model) {
        super(model);
        init();
    }

    private void init() {
        setOpaque(false);
        // 元素横向排布时自适应宽度
        setVisibleRowCount(0);
        // 拖放支持
        setDragEnabled(true);
        setDropMode(DropMode.INSERT);
        setTransferHandler(new ListItemTransferHandler<>());
    }

    // 横向卡片按列表可用宽度换行，每张卡片使用统一的列宽
    public void setHorizontalCardLayout() {
        setLayoutOrientation(HORIZONTAL_WRAP);
        setFixedCellWidth(RendererConstants.CELL_WIDTH);
    }

    // 在最后一项后留出可滚过浮层的空间
    public void setBottomClearance(int clearance) {
        if (bottomClearance == clearance) return;
        bottomClearance = clearance;
        Border border = getBorder();
        if (border != null && border == clearanceBorder) border = clearanceBorder.getOutsideBorder();
        clearanceBorder = new CompoundBorder(border, new EmptyBorder(0, 0, clearance, 0));
        setBorder(clearanceBorder);
    }

    @Override
    public boolean contains(int x, int y) {
        return y < getHeight() - bottomClearance && super.contains(x, y);
    }

    @Override
    public void setModel(ListModel<E> model) {
        if (getModel() == model) return;
        super.setModel(model);
    }

    @Override
    public void setFixedCellWidth(int width) {
        if (getFixedCellWidth() == width) return;
        super.setFixedCellWidth(width);
    }
}
