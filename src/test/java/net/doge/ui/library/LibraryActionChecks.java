package net.doge.ui.library;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.library.model.AudioFile;
import net.doge.library.SortMethod;
import net.doge.library.SortOrder;
import net.doge.ui.widget.panel.SegmentedControl;

import javax.swing.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// 验证配置同步不会触发排序，且整表操作不替换原模型。
public final class LibraryActionChecks {
    public static void main(String[] args) throws Exception {
        var file = java.nio.file.Files.createTempFile("library-path", ".wav");
        try {
            var missing = new AudioFile(file + ".missing");
            var invalid = LibraryPathCheck.unavailable(List.of(new AudioFile(file.toFile()), new NetMusicInfo(), missing));
            if (!invalid.equals(List.of(2))) throw new AssertionError(invalid);
        } finally {
            java.nio.file.Files.deleteIfExists(file);
        }
        var model = new DefaultListModel<String>();
        model.addAll(List.of("a", "b", "a", "a", "c", "b"));
        LibraryBulkAction.DEDUPLICATE.apply(model);
        if (!Collections.list(model.elements()).equals(List.of("a", "b", "c"))) throw new AssertionError(model);
        LibraryBulkAction.REVERSE.apply(model);
        if (!Collections.list(model.elements()).equals(List.of("c", "b", "a"))) throw new AssertionError(model);
        LibraryBulkAction.CLEAR.apply(model);
        if (!model.isEmpty()) throw new AssertionError(model);

        SwingUtilities.invokeAndWait(() -> {
            var events = new ArrayList<String>();
            var menu = new LibrarySortMenu(null, (field, order) -> events.add(field + "/" + order));
            menu.sync(SortMethod.BY_DURATION, SortOrder.DESCENDING);
            if (!events.isEmpty()) throw new AssertionError(events);
            ((SegmentedControl) menu.getComponent(0)).setSelectedIndex(SortOrder.ASCENDING.getIndex());
            if (!events.equals(List.of(SortMethod.BY_DURATION + "/" + SortOrder.ASCENDING))) throw new AssertionError(events);
        });
    }
}
