package net.doge.sdk.service.music.info.entity;

import net.doge.entity.service.NetMusicInfo;
import net.doge.util.core.text.LangUtil;

import java.util.*;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MusicSourceMatcher {
    private static final double MIN_TITLE_SIMILARITY = 0.85;
    private static final double MAX_DURATION_DIFFERENCE = 3;
    private static final double CLOSE_DURATION_DIFFERENCE = 2;
    private static final int MAX_DURATION_LOOKUPS = 3;
    private static final double NO_MATCH = -1;
    private static final Comparator<MusicCandidate> BEST_FIRST =
            Comparator.comparingDouble((MusicCandidate candidate) -> candidate.weight).reversed();
    private static final Pattern ARTIST_SEPARATOR =
            Pattern.compile("[、,;]|\\s+[/&+]\\s+|\\s+(?:feat\\.?|ft\\.?)\\s+");
    private static final Pattern NON_DIGITS = Pattern.compile("[^\\p{Nd}]+");
    private static final Pattern BRACKETED_LABEL =
            Pattern.compile("\\([^()]+\\)|\\[[^\\[\\]]+\\]|【[^【】]+】");
    private static final Pattern SEPARATED_LABEL = Pattern.compile("(?:\\s+[-–—]\\s*|\\s*[-–—:]\\s+|:)([^-–—:]+)$");
    private static final Pattern BARE_LABEL = Pattern.compile(
            "\\s+((?:\\d{4}\\s+)?(?:live|cover|instrumental|karaoke|acoustic|remix|remaster(?:ed)?|re[- ]?record(?:ed|ing)|demo)(?:\\s+(?:version|ver\\.?))?)$"
                    + "|(现场版|現場版|伴奏版|纯伴奏|純伴奏|翻唱版|重制版|重製版|重录版|重錄版|混音版|ライブ版|カバー版)$");
    private static final Pattern LABEL_DECORATION = Pattern.compile("\\b(?:version|ver\\.?|at|in|from)\\b|版本?");

    private final NetMusicInfo original;
    private final RecordingTitle title;
    private final Set<String> artists;
    private final String album;

    public MusicSourceMatcher(NetMusicInfo original) {
        this.original = original;
        title = new RecordingTitle(original.getName());
        artists = artistNames(original.getArtist());
        album = LangUtil.filterForComparing(LangUtil.normalize(original.getAlbumName()));
    }

    public List<MusicCandidate> findCandidates(List<NetMusicInfo> tracks, Predicate<NetMusicInfo> tryLoadDuration) {
        List<MusicCandidate> candidates = new ArrayList<>();
        for (NetMusicInfo track : tracks) {
            if (track.getSource() == original.getSource() && Objects.equals(track.getId(), original.getId())) continue;
            double weight = score(track, true);
            if (weight != NO_MATCH) candidates.add(new MusicCandidate(track, weight));
        }

        // 只对通过元数据筛选的高分候选补查时长，再用补全结果重新排序
        candidates.sort(BEST_FIRST);
        if (!original.hasDuration()) return candidates;

        int lookups = 0;
        for (Iterator<MusicCandidate> iterator = candidates.iterator(); iterator.hasNext(); ) {
            MusicCandidate candidate = iterator.next();
            NetMusicInfo track = candidate.musicInfo;
            if (track.hasDuration()) continue;
            if (lookups < MAX_DURATION_LOOKUPS && tryLoadDuration.test(track)) lookups++;
            candidate.weight = score(track, false);
            if (candidate.weight == NO_MATCH) iterator.remove();
        }
        candidates.sort(BEST_FIRST);
        return candidates;
    }

    private double score(NetMusicInfo track, boolean allowPendingDuration) {
        RecordingTitle other = new RecordingTitle(track.getName());
        if (title.name.isEmpty() || other.name.isEmpty() || !title.sameVersion(other)) return NO_MATCH;

        Set<String> otherArtists = artistNames(track.getArtist());
        boolean exactTitle = title.name.equals(other.name);
        boolean missingArtist = artists.isEmpty() || otherArtists.isEmpty();
        boolean exactArtists = !missingArtist && artists.equals(otherArtists);
        boolean sameAlbum = !album.isEmpty() && album.equals(LangUtil.filterForComparing(LangUtil.normalize(track.getAlbumName())));
        if (!exactArtists) {
            if (!exactTitle) return NO_MATCH;
            // 缺失歌手时需要同专辑佐证，两边都有歌手时只允许遗漏部分成员
            boolean compatibleArtists = missingArtist ? sameAlbum
                    : artists.containsAll(otherArtists) || otherArtists.containsAll(artists);
            if (!compatibleArtists) return NO_MATCH;
        }

        double similarity = exactTitle ? 1 : titleSimilarity(title.name, other.name);
        if (similarity < MIN_TITLE_SIMILARITY) return NO_MATCH;

        boolean knownDuration = original.hasDuration() && track.hasDuration();
        double difference = knownDuration ? Math.abs(original.getDuration() - track.getDuration()) : Double.POSITIVE_INFINITY;
        if (knownDuration && difference > MAX_DURATION_DIFFERENCE) return NO_MATCH;
        if (!exactTitle || !exactArtists) {
            boolean pendingDuration = allowPendingDuration && original.hasDuration() && !track.hasDuration();
            if (difference > CLOSE_DURATION_DIFFERENCE && !pendingDuration) return NO_MATCH;
        }

        // 歌名及歌手决定主要顺序，时长越接近分数越高，专辑仅作辅助
        double titleWeight = exactTitle ? 4 : 2 + similarity;
        double artistWeight = exactArtists ? 2 : missingArtist ? 0 : 1;
        double durationWeight = knownDuration ? 0.5 * (1 - difference / MAX_DURATION_DIFFERENCE) : 0;
        return titleWeight + artistWeight + durationWeight + (sameAlbum ? 0.1 : 0);
    }

    private Set<String> artistNames(String value) {
        Set<String> names = new HashSet<>();
        for (String artist : ARTIST_SEPARATOR.split(LangUtil.normalize(value))) {
            String key = LangUtil.filterForComparing(artist);
            switch (key) {
                case "":
                case "null":
                case "unknown":
                case "unknownartist":
                case "variousartists":
                case "未知歌手":
                case "未知艺术家":
                case "群星":
                    break;
                default:
                    names.add(key);
            }
        }
        return names;
    }

    private double titleSimilarity(String first, String second) {
        // 歌名中的编号或年份不同，避免用模糊匹配合并不同曲目
        if (!NON_DIGITS.matcher(first).replaceAll(" ").trim().equals(NON_DIGITS.matcher(second).replaceAll(" ").trim()))
            return 0;
        int[] left = first.codePoints().toArray(), right = second.codePoints().toArray();
        int leftLen = left.length, rightLen = right.length;
        int length = Math.max(leftLen, rightLen);
        if (Math.min(leftLen, rightLen) < MIN_TITLE_SIMILARITY * length) return 0;

        // Unicode 码点上的编辑距离，使用一行保存动态规划结果
        int[] distances = new int[rightLen + 1];
        for (int j = 0, distanceLen = distances.length; j < distanceLen; j++) distances[j] = j;
        for (int i = 1; i <= leftLen; i++) {
            int diagonal = distances[0];
            distances[0] = i;
            for (int j = 1; j <= rightLen; j++) {
                int previous = distances[j];
                int substitution = diagonal + (left[i - 1] == right[j - 1] ? 0 : 1);
                distances[j] = Math.min(substitution, 1 + Math.min(previous, distances[j - 1]));
                diagonal = previous;
            }
        }
        return 1 - (double) distances[rightLen] / length;
    }

    private enum Version {
        LIVE("live|现场(?:版本?)?|現場(?:版本?)?|演唱会|演唱會|ライブ"),
        INSTRUMENTAL("instrumental|karaoke|off[ -]?vocal|伴奏(?:版本?)?|インスト"),
        COVER("cover(?:ed)?|翻唱(?:版本?)?|カバー"),
        REMIX("remix(?:ed)?|混音(?:版本?)?|リミックス"),
        REMASTER("remaster(?:ed)?|重[制製](?:版本?)?|リマスター"),
        RERECORDING("re[- ]?record(?:ed|ing)|重[录錄](?:版本?)?|再録"),
        ACOUSTIC("acoustic|unplugged|不插电|不插電"),
        DEMO("demo|小样|小樣"),
        RADIO_EDIT("radio edit"),
        EXTENDED("extended mix"),
        SHORT("short version"),
        SPED_UP("sped up"),
        SLOWED("slowed");

        private final Pattern marker;

        Version(String marker) {
            this.marker = Pattern.compile("(?<![a-z])(?:" + marker + ")(?![a-z])");
        }
    }

    private final class RecordingTitle {
        private final String name;
        private final Map<Version, String> versions = new EnumMap<>(Version.class);

        private RecordingTitle(String value) {
            String normalized = LangUtil.normalize(value);
            Matcher brackets = BRACKETED_LABEL.matcher(normalized);
            StringBuffer base = new StringBuffer();
            while (brackets.find()) {
                String label = brackets.group();
                if (addVersion(label.substring(1, label.length() - 1))) brackets.appendReplacement(base, " ");
            }
            brackets.appendTail(base);

            String baseTitle = base.toString().trim();
            Matcher separated = SEPARATED_LABEL.matcher(baseTitle);
            if (separated.find() && addVersion(separated.group(1))) {
                baseTitle = baseTitle.substring(0, separated.start());
            } else {
                Matcher bare = BARE_LABEL.matcher(baseTitle);
                if (bare.find() && bare.start() > 0) {
                    String label = bare.group(1) != null ? bare.group(1) : bare.group(2);
                    if (addVersion(label)) baseTitle = baseTitle.substring(0, bare.start());
                }
            }
            name = LangUtil.filterForComparing(baseTitle);
        }

        private boolean addVersion(String label) {
            Set<Version> types = EnumSet.noneOf(Version.class);
            String detail = label;
            for (Version version : Version.values()) {
                Matcher marker = version.marker.matcher(detail);
                if (!marker.find()) continue;
                types.add(version);
                detail = marker.replaceAll(" ");
            }
            if (types.isEmpty()) return false;

            String key = LangUtil.filterForComparing(LABEL_DECORATION.matcher(detail).replaceAll(" "));
            for (Version version : types) {
                if (!versions.containsKey(version) || !key.isEmpty()) versions.put(version, key);
            }
            return true;
        }

        private boolean sameVersion(RecordingTitle other) {
            if (!versions.keySet().equals(other.versions.keySet())) return false;
            for (Map.Entry<Version, String> version : versions.entrySet()) {
                String detail = version.getValue(), otherDetail = other.versions.get(version.getKey());
                if (!detail.isEmpty() && !otherDetail.isEmpty() && !detail.equals(otherDetail)) return false;
            }
            return true;
        }
    }
}
