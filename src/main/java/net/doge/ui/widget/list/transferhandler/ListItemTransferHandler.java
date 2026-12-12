package net.doge.ui.widget.list.transferhandler;

import javax.swing.*;
import java.awt.datatransfer.*;
import java.util.BitSet;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;

// 同一可编辑列表内按原始索引稳定重排，重复曲目也能追踪到准确位置
public final class ListItemTransferHandler<T> extends TransferHandler {
    private static final DataFlavor FLAVOR = new DataFlavor(
            DataFlavor.javaJVMLocalObjectMimeType + ";class=" + ListItemTransferHandler.class.getName(), "LightMusic list");
    private final JList<T> list;
    private final BooleanSupplier allowed;
    private final Consumer<IntUnaryOperator> remap;
    private Transferable active;
    private int[] indices, undoOrder, undoSelection;
    private Object[] before, after;

    public ListItemTransferHandler(JList<T> list, BooleanSupplier allowed, Consumer<IntUnaryOperator> remap) {
        this.list = list;
        this.allowed = allowed;
        this.remap = remap;
    }

    public boolean enabled() {
        return allowed.getAsBoolean() && list.getModel() instanceof DefaultListModel;
    }

    @Override
    protected Transferable createTransferable(JComponent component) {
        if (!enabled() || list.isSelectionEmpty()) return null;
        indices = list.getSelectedIndices();
        before = ((DefaultListModel<?>) list.getModel()).toArray();
        return active = new Transferable() {
            public DataFlavor[] getTransferDataFlavors() {
                return new DataFlavor[]{FLAVOR};
            }

            public boolean isDataFlavorSupported(DataFlavor flavor) {
                return FLAVOR.equals(flavor);
            }
            public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
                if (!isDataFlavorSupported(flavor)) throw new UnsupportedFlavorException(flavor);
                return ListItemTransferHandler.this;
            }
        };
    }

    @Override
    public boolean canImport(TransferSupport support) {
        return support.isDrop() && support.getComponent() == list && active != null && enabled()
                && support.isDataFlavorSupported(FLAVOR) && ((JList.DropLocation) support.getDropLocation()).getIndex() >= 0;
    }

    @Override
    public boolean importData(TransferSupport support) {
        if (!canImport(support)) return false;
        try {
            if (support.getTransferable().getTransferData(FLAVOR) != this) return false;
        } catch (UnsupportedFlavorException | java.io.IOException ex) {
            return false;
        }
        return move(((JList.DropLocation) support.getDropLocation()).getIndex());
    }

    // 播放队列的“下一首”也按原始位置移动，以免按相等性误删另一条记录
    public boolean moveSelectionTo(int drop) {
        if (createTransferable(list) == null) return false;
        try {
            return move(drop);
        } finally {
            exportDone(list, active, MOVE);
        }
    }

    // drop 是移动前的插入间隙，先生成新位置到旧位置的映射
    boolean move(int drop) {
        if (!matches(before) || drop < 0 || drop > before.length) return false;
        BitSet moving = new BitSet();
        for (int index : indices) moving.set(index);
        int[] order = new int[before.length], selection = new int[indices.length];
        int next = 0;
        for (int i = 0; i <= order.length; i++) {
            if (i == drop) {
                for (int k = 0; k < indices.length; k++) {
                    selection[k] = next;
                    order[next++] = indices[k];
                }
            }
            if (i < order.length && !moving.get(i)) order[next++] = i;
        }
        if (java.util.Arrays.equals(selection, indices)) return false;
        undoOrder = apply(before, order, selection);
        undoSelection = indices;
        after = ((DefaultListModel<?>) list.getModel()).toArray();
        return true;
    }

    // 校验对象身份，异步刷新、删除或切换模型后禁止用旧快照覆盖当前内容
    private boolean matches(Object[] snapshot) {
        if (snapshot == null || !enabled() || list.getModel().getSize() != snapshot.length) return false;
        for (int i = 0; i < snapshot.length; i++)
            if (list.getModel().getElementAt(i) != snapshot[i]) return false;
        return true;
    }

    @SuppressWarnings("unchecked")
    private int[] apply(Object[] snapshot, int[] order, int[] selection) {
        DefaultListModel<T> model = (DefaultListModel<T>) list.getModel();
        int[] inverse = new int[order.length];
        list.setValueIsAdjusting(true);
        try {
            for (int i = 0; i < order.length; i++) {
                inverse[order[i]] = i;
                if (order[i] != i) model.set(i, (T) snapshot[order[i]]);
            }
            remap.accept(i -> i >= 0 && i < inverse.length ? inverse[i] : i);
            list.setSelectedIndices(selection);
            list.ensureIndexIsVisible(selection[0]);
        } finally {
            list.setValueIsAdjusting(false);
        }
        return inverse;
    }

    public boolean undo() {
        if (!matches(after)) return false;
        apply(after, undoOrder, undoSelection);
        reset();
        return true;
    }

    public void reset() {
        before = after = null;
        indices = undoOrder = undoSelection = null;
        active = null;
    }

    @Override
    protected void exportDone(JComponent source, Transferable data, int action) {
        active = null;
        before = null;
        indices = null;
    }

    @Override
    public int getSourceActions(JComponent component) {
        return enabled() ? MOVE : NONE;
    }
}
