package net.doge.ui.catalog.detail;

import net.doge.catalog.model.ArtworkQueue;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.NetResource;
import net.doge.util.core.text.StringUtil;

import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.Queue;
import javax.swing.*;

// 各入口独立保留浏览记录。历史只保存资源、结果快照和定位数据，不持有窗口或 Swing 模型。
final class ResourceHistory {
    enum Section {
        SONGS("detail.songs", "media.track"), ALBUMS("navigation.album", "media.album"), VIDEOS("navigation.mv", "media.video"), PLAYLISTS("navigation.playlist", "media.playlist"), RADIOS("navigation.radio", "media.radio");

        final String title, icon;

        Section(String title, String icon) {
            this.icon = icon;
            this.title = title;
        }
    }

    static final class State {
        int number = 1, pages, offset, first = -1;
        int[] selection = {};
        int[] unfilteredSelection = {};
        int unfilteredFirst = -1, unfilteredOffset;
        String filter = "";
        final Map<Integer, String> cursors = new HashMap<>();
        List<? extends NetResource> data;
        ArtworkQueue.Batch artwork;
        boolean complete;

        void save(JList<?> list) {
            selection = list.getSelectedIndices();
            JViewport viewport = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, list);
            int position = viewport == null ? 0 : viewport.getViewPosition().y;
            if (position < list.getY() || list.getModel().getSize() == 0) {
                first = -1;
                offset = position;
                return;
            }
            Rectangle area = list.getVisibleRect();
            int index = list.locationToIndex(area.getLocation());
            Rectangle cell = index < 0 ? null : list.getCellBounds(index, index);
            if (cell != null) {
                first = index;
                offset = area.y - cell.y;
            }
        }

        // 刷新同一页时按平台、资源和重复出现次序重定位，不能把旧下标套到新结果上。
        void replace(List<? extends NetResource> next, boolean samePage) {
            if (!samePage) reset();
            else if (data != null) {
                if (!filter.isEmpty()) {
                    int[] all = indices(data, next);
                    unfilteredFirst = anchor(all, unfilteredFirst);
                    unfilteredSelection = remap(all, unfilteredSelection);
                }
                int[] shown = indices(filtered(data), filtered(next));
                first = anchor(shown, first);
                selection = remap(shown, selection);
            }
            data = next;
        }

        // 过滤只作用于当前页歌曲，卡片与原始分页集合不变。
        List<? extends NetResource> filtered(List<? extends NetResource> input) {
            if (filter.isEmpty()) return input;
            List<NetResource> result = new ArrayList<>();
            for (NetResource row : input) if (matches(row)) result.add(row);
            return result;
        }

        boolean matches(NetResource row) {
            if (filter.isEmpty()) return true;
            if (!(row instanceof NetMusicInfo)) return false;
            NetMusicInfo song = (NetMusicInfo) row;
            String fields = Objects.toString(song.getName(), "") + " " + Objects.toString(song.getArtist(), "")
                    + " " + Objects.toString(song.getAlbumName(), "");
            return fields.toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT));
        }

        // 资源 ID 缺失时只能用同一实例恢复，避免把无关项目配对。
        private static Object key(NetResource item, Map<NetResource, Object> anonymous) {
            String id = item.getId();
            return StringUtil.isEmpty(id) ? anonymous.computeIfAbsent(item, k -> new Object()) : Arrays.asList(item.getClass(), item.getSource(), id);
        }

        private static int[] indices(List<? extends NetResource> before, List<? extends NetResource> after) {
            Map<NetResource, Object> anonymous = new IdentityHashMap<>();
            Map<Object, Queue<Integer>> rows = new HashMap<>();
            for (int i = 0; i < after.size(); i++)
                rows.computeIfAbsent(key(after.get(i), anonymous), k -> new ArrayDeque<>()).add(i);
            int[] map = new int[before.size()];
            for (int i = 0; i < before.size(); i++) {
                Queue<Integer> matches = rows.get(key(before.get(i), anonymous));
                map[i] = matches == null || matches.isEmpty() ? -1 : matches.remove();
            }
            return map;
        }

        private static int anchor(int[] map, int index) {
            if (index < 0) return -1;
            return index < map.length && map[index] >= 0 ? map[index] : 0;
        }

        private static int[] remap(int[] map, int[] selection) {
            return Arrays.stream(selection).filter(i -> i >= 0 && i < map.length)
                    .map(i -> map[i]).filter(i -> i >= 0).sorted().toArray();
        }

        void reset() {
            first = unfilteredFirst = -1;
            offset = unfilteredOffset = 0;
            selection = unfilteredSelection = new int[0];
            filter = "";
        }

        void filter(String next) {
            if (filter.isEmpty() && !next.isEmpty()) {
                unfilteredFirst = first;
                unfilteredOffset = offset;
                unfilteredSelection = selection;
            }
            first = next.isEmpty() ? unfilteredFirst : -1;
            offset = next.isEmpty() ? unfilteredOffset : 0;
            selection = next.isEmpty() ? unfilteredSelection : new int[0];
            filter = next;
        }
    }

    static final class Entry {
        final NetResource item;
        final EnumMap<Section, State> sections = new EnumMap<>(Section.class);
        Section section = Section.SONGS;
        int order;
        boolean expanded, fromCard;
        volatile boolean metadataLoaded;

        Entry(NetResource item, int order) {
            this.item = item;
            this.order = order;
        }

        State state() {
            return sections.computeIfAbsent(section, k -> new State());
        }
    }

    private final Deque<Entry> stack = new ArrayDeque<>();

    boolean push(NetResource item, int order) {
        if (current() != null && same(current().item, item)) return false;
        stack.push(new Entry(item, order));
        if (stack.size() > 24) stack.removeLast();
        return true;
    }

    static boolean same(NetResource a, NetResource b) {
        return a == b || a.getClass() == b.getClass() && a.getSource() == b.getSource()
                && a.getId() != null && !a.getId().isEmpty() && a.getId().equals(b.getId());
    }

    Entry current() {
        return stack.peek();
    }

    boolean nested() {
        return stack.size() > 1;
    }

    boolean back() {
        if (!nested()) return false;
        stack.pop();
        return true;
    }
}
