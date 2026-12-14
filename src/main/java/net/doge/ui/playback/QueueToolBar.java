package net.doge.ui.playback;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.i18n.I18n;
import net.doge.library.model.AudioFile;
import net.doge.ui.widget.base.PopupHost;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.toolbar.ResponsiveToolBar;

import javax.swing.*;
import java.util.Locale;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

// 队列搜索只定位，始终保留真实索引，避免影响拖放、随机播放和正在播放的歌曲。
public final class QueueToolBar extends ResponsiveToolBar {
    private final CustomList<MusicResource> list;
    private final IntSupplier current;
    private final CustomButton locate, remove, save, deduplicate, reverse, clear, undo;
    private List<MusicResource> previous;
    private final CustomTextField search = new CustomTextField(12, true);

    public QueueToolBar(PopupHost host, CustomList<MusicResource> list, CustomLabel count, IntSupplier current,
                        CustomButton remove, Runnable saveAction, Runnable unique, Runnable reverseAction, Runnable clearAction,
                        Consumer<List<MusicResource>> restore) {
        super(host);
        this.list = list;
        this.current = current;
        this.remove = remove;
        locate = action("action.findTrack", "list.current", () -> select(current.getAsInt()));
        save = action("view.save", "queue.save", saveAction);
        remove.setToolTipText(I18n.getText("toolbar.removeFromPlayQueue"));
        remove.putClientProperty("dangerous", true);
        add(remove);
        deduplicate = action("action.deduplicate", "toolbar.removeDuplicates", unique);
        reverse = action("action.reverse", "toolbar.reverse", reverseAction);
        clear = action("action.clear", "toolbar.clearPlayQueue", clearAction);
        clear.putClientProperty("dangerous", true);
        undo = action("page.back", "queue.undo", () -> {
            if (previous != null) restore.accept(previous);
            forget();
        });
        undo.setVisible(false);
        secondary(deduplicate, reverse, clear);
        search.setHintText(I18n.getText("queue.find"));
        search.getAccessibleContext().setAccessibleName(I18n.getText("queue.find"));
        search.addActionListener(e -> findNext());
        count.setOpacity(.55f);
        summary(search, count, list);
    }

    private void select(int index) {
        if (index < 0 || index >= list.getModel().getSize()) return;
        list.setSelectedIndex(index);
        list.ensureIndexIsVisible(index);
    }

    // 连续按回车查找下一个匹配项，末尾从头继续。
    private void findNext() {
        String text = search.getText().strip().toLowerCase(Locale.ROOT);
        if (text.isEmpty() || search.isHintHolding()) return;
        ListModel<MusicResource> tracks = list.getModel();
        int size = tracks.getSize(), from = list.getSelectedIndex();
        for (int i = 1; i <= size; i++) {
            int index = (from + i) % size;
            MusicResource track = tracks.getElementAt(index);
            String value = track instanceof NetMusicInfo net ? net.getName() + " " + net.getArtist()
                    : track instanceof AudioFile file ? file + " " + file.getArtist() : track.toString();
            if (value.toLowerCase(Locale.ROOT).contains(text)) {
                select(index);
                return;
            }
        }
        search.selectAll();
        UIManager.getLookAndFeel().provideErrorFeedback(search);
    }

    // 队列一旦再次被修改便废弃快照，避免撤销覆盖之后加入的歌曲。
    public void forget() {
        previous = null;
        undo.setVisible(false);
    }

    public void remember(List<MusicResource> tracks) {
        previous = tracks;
        undo.setVisible(!tracks.isEmpty());
    }

    public void refreshCurrent() {
        int index = current.getAsInt();
        locate.setEnabled(index >= 0 && index < list.getModel().getSize());
    }

    @Override
    protected void updateActions() {
        int size = list.getModel().getSize();
        int index = current.getAsInt();
        locate.setEnabled(index >= 0 && index < size);
        search.setEnabled(size > 0);
        remove.setEnabled(!list.isSelectionEmpty());
        save.setEnabled(size > 0);
        deduplicate.setEnabled(size > 1);
        reverse.setEnabled(size > 1);
        clear.setEnabled(size > 0);
    }
}
