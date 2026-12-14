package net.doge.library;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.infra.io.FileUtil;
import net.doge.library.model.AudioFile;
import net.doge.util.core.text.LangUtil;

import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

// 后台对歌曲快照排序，不持有 Swing 模型。每个本地文件只读取一次排序所需属性。
public final class TrackSorter {
    public static void sort(List<MusicResource> tracks, SortMethod method, SortOrder order, boolean local) {
        if (method == null) return;
        Comparator<MusicResource> comparator;
        switch (method) {
            case BY_ARTIST_NAME, BY_FILE_NAME, BY_ALBUM_NAME, BY_SONG_NAME, BY_SONG_AND_FILE_NAME ->
                    comparator = Comparator.comparing(track -> text(track, method), LangUtil::compareName);
            default -> {
                if (!local) return;
                Map<MusicResource, Double> keys = new IdentityHashMap<>();
                for (MusicResource track : tracks) {
                    if (Thread.currentThread().isInterrupted()) return;
                    if (!(track instanceof AudioFile file)) continue;
                    double value = switch (method) {
                        case BY_DURATION -> file.getDuration();
                        case BY_LAST_MODIFIED_TIME -> file.lastModified();
                        case BY_CREATION_TIME -> FileUtil.getCreationTime(file);
                        case BY_LAST_ACCESS_TIME -> FileUtil.getAccessTime(file);
                        case BY_SIZE -> file.length();
                        default -> throw new IllegalArgumentException(method.name());
                    };
                    keys.put(track, value);
                }
                comparator = Comparator.comparingDouble(track -> keys.getOrDefault(track, 0D));
            }
        }
        tracks.sort(order == SortOrder.ASCENDING ? comparator : comparator.reversed());
    }

    // 网络歌曲没有本地文件名，保留原有展示名作为对应的排序键。
    private static String text(MusicResource track, SortMethod method) {
        return switch (track) {
            case AudioFile file -> switch (method) {
                case BY_ARTIST_NAME -> file.getArtist();
                case BY_ALBUM_NAME -> file.getAlbum();
                case BY_SONG_NAME -> file.getSongName();
                case BY_FILE_NAME -> file.getName();
                default -> file.toString();
            };
            case NetMusicInfo info -> switch (method) {
                case BY_ARTIST_NAME -> info.getArtist();
                case BY_ALBUM_NAME -> info.getAlbumName();
                case BY_FILE_NAME -> info.toString();
                default -> info.getName();
            };
            case null, default -> method == SortMethod.BY_FILE_NAME ? "" : null;
        };
    }
}
