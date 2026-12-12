package net.doge.ui.widget.list.transferhandler;

import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListLayoutMetrics;
import net.doge.ui.widget.list.MusicColumnLayout;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Arrays;
import java.util.function.IntUnaryOperator;

// 可直接运行的 Swing 回归检查，只使用内存模型，不需要音频设备或网络
public final class ListInteractionChecks {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            checkWidths();
            checkBlankSpace();
            checkMoves();
            checkStaleUndo();
        });
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void checkWidths() {
        for (int w = 280; w <= 2048; w++) {
            int width = ScaleUtil.scale(w);
            for (boolean compact : new boolean[]{false, true}) {
                Dimension row = ListLayoutMetrics.MUSIC.measure(width, compact);
                MusicColumnLayout c = new MusicColumnLayout(width, row.height);
                require(c.title.width > 0 && c.title.x + c.title.width <= c.duration.x, "title " + w);
                require(c.album.width == 0 || c.album.x + c.album.width <= c.duration.x, "album " + w);
                require(c.button(c.slots - 1).getMaxX() <= width, "actions " + w);
                require((c.artist.width == 0) == (w < 620), "artist visibility " + w);
                require((c.album.width == 0) == (w < 800), "album visibility " + w);
            }
            for (ListLayoutMetrics layout : new ListLayoutMetrics[]{ListLayoutMetrics.COVER,
                    ListLayoutMetrics.VIDEO, ListLayoutMetrics.SHEET, ListLayoutMetrics.RANK}) {
                Dimension cell = layout.measure(width, false);
                require(cell.width > 0 && cell.width <= width && cell.height > 0, "grid " + w);
            }
        }
    }

    private static void checkBlankSpace() {
        DefaultListModel<String> model = new DefaultListModel<>();
        for (int i = 0; i < 4; i++) model.addElement("row " + i);
        CustomList<String> list = new CustomList<>(model);
        list.setSize(300, 240);
        list.setFixedCellWidth(100);
        list.setFixedCellHeight(80);
        list.setLayoutOrientation(JList.HORIZONTAL_WRAP);
        require(list.indexAt(new Point(11, 95)) == 3, "last cell");
        require(list.indexAt(new Point(150, 95)) == -1, "last row gap");
        require(list.indexAt(new Point(10, 210)) == -1, "bottom gap");
    }

    // 穷举非连续选择、同名不同实例、同一实例重复入队和首尾插入
    private static void checkMoves() {
        int cases = 0;
        for (int size = 1; size <= 7; size++) {
            DefaultListModel<String> model = new DefaultListModel<>();
            String duplicate = new String("A");
            for (int i = 0; i < size; i++) model.addElement(i % 2 == 0 ? duplicate : new String("A"));
            JList<String> list = new JList<>(model);
            list.setFixedCellHeight(40);
            list.setFixedCellWidth(200);
            final IntUnaryOperator[] remap = new IntUnaryOperator[1];
            ListItemTransferHandler<String> handler = new ListItemTransferHandler<>(list, () -> true, map -> remap[0] = map);
            Object[] original = model.toArray();
            for (int mask = 1; mask < 1 << size; mask++) {
                List<Integer> picked = new ArrayList<>();
                for (int i = 0; i < size; i++) if ((mask & (1 << i)) != 0) picked.add(i);
                int[] indices = picked.stream().mapToInt(Integer::intValue).toArray();
                for (int drop = 0; drop <= size; drop++) {
                    List<Integer> expected = new ArrayList<>();
                    for (int i = 0; i < size; i++) if (i < drop && !picked.contains(i)) expected.add(i);
                    expected.addAll(picked);
                    for (int i = drop; i < size; i++) if (!picked.contains(i)) expected.add(i);
                    list.setSelectedIndices(indices);
                    handler.createTransferable(list);
                    boolean moved = handler.move(drop);
                    for (int i = 0; i < size; i++) {
                        int oldIndex = expected.get(i);
                        require(model.get(i) == original[oldIndex], "stable order");
                        require((moved ? remap[0].applyAsInt(oldIndex) : oldIndex) == i, "playing index");
                    }
                    if (moved) {
                        require(handler.undo(), "undo");
                        for (int i = 0; i < size; i++) require(model.get(i) == original[i], "restored order");
                        require(Arrays.equals(list.getSelectedIndices(), indices), "restored selection");
                    }
                    cases++;
                }
            }
        }
        System.out.println("List reorder cases: " + cases);
    }

    private static void checkStaleUndo() {
        DefaultListModel<String> model = new DefaultListModel<>();
        model.addElement("A");
        model.addElement("B");
        JList<String> list = new JList<>(model);
        list.setSelectedIndex(0);
        ListItemTransferHandler<String> handler = new ListItemTransferHandler<>(list, () -> true, map -> {
        });
        handler.createTransferable(list);
        require(handler.move(2), "move to end");
        model.set(0, new String("B"));
        require(!handler.undo(), "do not overwrite refreshed data");
    }
}
