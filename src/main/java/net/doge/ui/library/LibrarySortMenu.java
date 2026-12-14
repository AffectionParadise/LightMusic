package net.doge.ui.library;

import net.doge.i18n.I18n;
import net.doge.library.SortMethod;
import net.doge.library.SortOrder;
import net.doge.ui.widget.base.PopupHost;
import net.doge.ui.widget.menu.CustomPopupMenu;
import net.doge.ui.widget.menu.CustomRadioButtonMenuItem;
import net.doge.ui.widget.panel.SegmentedControl;

import java.util.EnumMap;
import java.util.function.BiConsumer;

import static net.doge.library.SortMethod.*;

// 使用枚举关联排序项，菜单分组和字段顺序可以独立调整。
public final class LibrarySortMenu extends CustomPopupMenu {
    private final SegmentedControl direction = new SegmentedControl(
            I18n.getText("library.sort.ascending"), I18n.getText("library.sort.descending"));
    private final EnumMap<SortMethod, CustomRadioButtonMenuItem> items = new EnumMap<>(SortMethod.class);
    private final BiConsumer<SortMethod, SortOrder> sort;
    private SortMethod selected;
    private boolean syncing;

    public LibrarySortMenu(PopupHost owner, BiConsumer<SortMethod, SortOrder> sort) {
        super(owner);
        this.sort = sort;
        add(direction);
        addSeparator();
        add(item(BY_SONG_AND_FILE_NAME, "library.sort.songNameAndFileName"));
        add(item(BY_SONG_NAME, "library.sort.songName"));
        add(item(BY_ARTIST_NAME, "library.sort.artist"));
        add(item(BY_ALBUM_NAME, "library.sort.albumName"));
        add(item(BY_FILE_NAME, "library.sort.fileName"));
        add(item(BY_DURATION, "library.sort.time"));
        add(item(BY_SIZE, "library.sort.size"));
        group("menu.fileTimes", "action.file", item(BY_CREATION_TIME, "library.sort.creationTime"),
                item(BY_LAST_MODIFIED_TIME, "library.sort.lastModifiedTime"), item(BY_LAST_ACCESS_TIME, "library.sort.lastAccessTime"));
        direction.addChangeListener(e -> {
            if (!syncing) sort.accept(selected, SortOrder.fromIndex(direction.getSelectedIndex()));
        });
    }

    private CustomRadioButtonMenuItem item(SortMethod method, String field) {
        var item = new CustomRadioButtonMenuItem(I18n.getText(field));
        item.addActionListener(e -> sort.accept(method, SortOrder.fromIndex(direction.getSelectedIndex())));
        items.put(method, item);
        return item;
    }

    // 恢复配置或设置导入规则时只同步控件，不触发新的排序任务。
    public void sync(SortMethod method, SortOrder order) {
        syncing = true;
        try {
            selected = method;
            items.forEach((field, item) -> item.setSelected(field == method));
            direction.setSelectedIndex(order.getIndex());
        } finally {
            syncing = false;
        }
    }
}
