package net.doge.catalog.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.StringJoiner;
import java.util.regex.Pattern;

// 保持署名顺序和 ID 的位置对应，兼容收藏中已有的字符串字段。
public final class ArtistCredits {
    private static final Pattern IDS = Pattern.compile("[、,，;；|/&]");
    private static final Pattern LABELS = Pattern.compile("[、|]");
    public final String names;
    public final String ids;

    public ArtistCredits(String names, String ids) {
        this.names = clean(names);
        this.ids = clean(ids);
    }

    // 数组内缺少 ID 的歌手也保留位置，防止后续歌手与名字错配。
    public static ArtistCredits join(List<ArtistCredits> artists) {
        StringJoiner names = new StringJoiner("、"), ids = new StringJoiner("、");
        boolean hasName = false, hasId = false;
        for (ArtistCredits artist : artists) {
            if (artist.names.isEmpty() && artist.ids.isEmpty()) continue;
            names.add(artist.names);
            ids.add(artist.ids);
            hasName |= !artist.names.isEmpty();
            hasId |= !artist.ids.isEmpty();
        }
        return new ArtistCredits(hasName ? names.toString() : "", hasId ? ids.toString() : "");
    }

    // 仅在数量吻合时拆分易出现在组合名中的分隔符，例如 AC/DC。
    public List<ArtistCredits> entries() {
        if (names.isEmpty() && ids.isEmpty()) return Collections.emptyList();
        String[] keys = IDS.split(ids, -1);
        String[] labels = LABELS.split(names, -1);
        if (labels.length == 1 && keys.length > 1) {
            for (String delimiter : new String[]{"&", "[,，]", "[;；]", "/"}) {
                String[] parts = names.split(delimiter, -1);
                if (parts.length == keys.length) {
                    labels = parts;
                    break;
                }
            }
        }
        if (keys.length == 1 && labels.length == 1) return Collections.singletonList(this);
        List<ArtistCredits> result = new ArrayList<>();
        for (int i = 0; i < Math.max(keys.length, labels.length); i++) {
            String name = i < labels.length ? labels[i] : "";
            String id = i < keys.length ? keys[i] : "";
            if (!name.isEmpty() || !id.isEmpty()) result.add(new ArtistCredits(name, id));
        }
        return result;
    }

    // 优先保留更完整的署名，简略记录只能按唯一同名歌手补全空 ID。
    public ArtistCredits supplement(ArtistCredits other) {
        if (other.names.isEmpty() && other.ids.isEmpty()) return this;
        if (names.isEmpty() && ids.isEmpty()) return other;
        List<ArtistCredits> current = entries(), incoming = other.entries();
        boolean preferOther = incoming.size() > current.size()
                || incoming.size() == current.size() && other.idCount() > idCount();
        List<ArtistCredits> primary = preferOther ? incoming : current;
        List<ArtistCredits> secondary = preferOther ? current : incoming;
        List<ArtistCredits> result = new ArrayList<>(primary.size());
        for (int i = 0; i < primary.size(); i++) {
            ArtistCredits entry = primary.get(i);
            if (primary.size() == secondary.size() && (names.isEmpty() || other.names.isEmpty())) {
                ArtistCredits pair = secondary.get(i);
                entry = new ArtistCredits(entry.names.isEmpty() ? pair.names : entry.names,
                        validId(entry.ids) ? entry.ids : pair.ids);
            } else if (!validId(entry.ids) && !entry.names.isEmpty() && uniqueName(primary, entry.names)) {
                String id = "";
                for (ArtistCredits candidate : secondary) {
                    if (!candidate.names.equalsIgnoreCase(entry.names) || !validId(candidate.ids)) continue;
                    if (!id.isEmpty() && !id.equals(candidate.ids)) {
                        id = "";
                        break;
                    }
                    id = candidate.ids;
                }
                if (!id.isEmpty()) entry = new ArtistCredits(entry.names, id);
            }
            result.add(entry);
        }
        return join(result);
    }

    // 同名不同人的记录不能仅凭名字分配 ID。
    private static boolean uniqueName(List<ArtistCredits> artists, String name) {
        boolean found = false;
        for (ArtistCredits artist : artists) {
            if (!name.equalsIgnoreCase(artist.names)) continue;
            if (found) return false;
            found = true;
        }
        return found;
    }

    // 详情补全时只比较可跳转的 ID，空占位不计入歌手数量。
    public int idCount() {
        int count = 0;
        for (String id : IDS.split(ids)) if (validId(id)) count++;
        return count;
    }

    // 封面等只接受单个 ID 的接口使用首个有效值。
    public String firstId() {
        for (String id : IDS.split(ids)) if (validId(id)) return id.trim();
        return "";
    }

    public static boolean validId(String id) {
        String value = clean(id);
        return !value.isEmpty() && !"0".equals(value) && !"-1".equals(value);
    }

    private static String clean(String value) {
        if (value == null) return "";
        value = value.trim();
        return "null".equalsIgnoreCase(value) ? "" : value;
    }
}
