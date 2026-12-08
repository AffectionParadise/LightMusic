package net.doge.sdk.service.music.info.entity;

import net.doge.entity.service.NetMusicInfo;
import net.doge.util.core.text.LangUtil;

import java.util.*;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 音乐换源搜索结果筛选
 */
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
    private static final Pattern WAVE_DASH = Pattern.compile("[~〜～∼]");
    private static final Pattern KANA = Pattern.compile("[\\p{IsHiragana}\\p{IsKatakana}]");
    private static final Pattern HAN_TITLE = Pattern.compile("\\p{IsHan}{2,}");
    private static final Pattern BRACKETED_LABEL =
            Pattern.compile("\\([^()]+\\)|\\[[^\\[\\]]+\\]|【[^【】]+】");
    private static final Pattern BRACKETED_SUBTITLE =
            Pattern.compile("(?:" + BRACKETED_LABEL.pattern() + "\\s*)+$");
    private static final Pattern SOUNDTRACK_CREDIT = Pattern.compile("from\\s+(\"[^\"]+\"|“[^”]+”|'[^']+'|‘[^’]+’)");
    private static final Pattern SUBTITLE_VERSION_MARKER =
            Pattern.compile("\\p{Nd}|\\b(?:ver|version|mix|edit|part|pt)\\b|版本?|[上中下]篇");
    private static final Pattern LABEL_SEPARATOR = Pattern.compile("\\s+[-–—]\\s*|\\s*[-–—:]\\s+|:");
    private static final String VERSION_ENDING = "(?:\\s+(?:version|ver\\.?)|\\s*版本?)";
    private static final String MIX_STYLE = "(?:club|dance|house|edm|dj|dub|trap)";
    private static final Pattern BARE_LABEL = bareLabelPattern();
    private static final Pattern LABEL_DECORATION = Pattern.compile("\\b(?:version|ver\\.?|at|in|from)\\b|版本?");
    private static final Pattern EDGE_LABEL_SEPARATORS = Pattern.compile("^[\\s.,、/&+–—-]+|[\\s.,、/&+–—-]+$");
    private static final Pattern MIX_ENDING = Pattern.compile("(?:^|[\\s-]+)mix$");

    private final NetMusicInfo original;
    private final RecordingTitle title;
    private final Set<String> artists;
    private final Set<String> simplifiedArtists;
    private final String album;

    public MusicSourceMatcher(NetMusicInfo original) {
        this.original = original;
        title = new RecordingTitle(original.getName());
        artists = artistNames(original.getArtist());
        simplifiedArtists = simplifiedArtistNames(artists);
        album = Objects.toString(LangUtil.filterPunctuation(LangUtil.normalize(original.getAlbumName())), "");
    }

    // 用原语歌名或去掉影视出处的歌名补搜
    public String getAlternativeSearchKeywords() {
        String searchTitle = title.japaneseSearchTitle != null ? title.japaneseSearchTitle : title.soundtrackSearchTitle;
        if (searchTitle == null) return original.toKeywords();
        String keywords = WAVE_DASH.matcher(searchTitle).replaceAll(" ").trim().replaceAll("\\s+", " ");
        return keywords + (original.hasArtist() ? " " + original.getArtist().replace('、', ' ') : "");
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
        if (title.name.isEmpty() || other.name.isEmpty() || !title.sameVersion(other)
                || !title.compatibleSoundtrackCredit(other)) return NO_MATCH;

        Set<String> otherArtists = artistNames(track.getArtist());
        boolean sameTitle = title.name.equals(other.name);
        boolean exactTitle = sameTitle && title.soundtrackCredits.equals(other.soundtrackCredits);
        boolean missingArtist = artists.isEmpty() || otherArtists.isEmpty();
        boolean exactArtists = !missingArtist && artists.equals(otherArtists);
        boolean sameAlbum = !album.isEmpty() && album.equals(LangUtil.filterPunctuation(LangUtil.normalize(track.getAlbumName())));
        boolean compatibleTitle = sameTitle || title.matchesBilingualTitle(other) || sameAlbum && title.matchesWithoutSubtitle(other);
        // 繁简转换只在歌名已有明确对应关系时作为歌手匹配证据
        boolean simplifiedArtistMatch = !missingArtist && !exactArtists && compatibleTitle
                && simplifiedArtists.equals(simplifiedArtistNames(otherArtists));
        boolean sameArtists = exactArtists || simplifiedArtistMatch;
        if (!sameArtists) {
            if (!exactTitle) return NO_MATCH;
            // 缺失歌手时需要同专辑佐证，两边都有歌手时只允许遗漏部分成员
            boolean compatibleArtists = missingArtist ? sameAlbum
                    : artists.containsAll(otherArtists) || otherArtists.containsAll(artists);
            if (!compatibleArtists) return NO_MATCH;
        }

        // 双语译名和影视出处用一致的歌手和接近的时长确认，普通副标题还需同专辑佐证
        boolean subtitleMatch = !exactTitle && sameArtists && compatibleTitle;
        double similarity = exactTitle || subtitleMatch ? 1 : titleSimilarity(title.name, other.name);
        if (similarity < MIN_TITLE_SIMILARITY) return NO_MATCH;

        boolean knownDuration = original.hasDuration() && track.hasDuration();
        double difference = knownDuration ? Math.abs(original.getDuration() - track.getDuration()) : Double.POSITIVE_INFINITY;
        if (knownDuration && difference > MAX_DURATION_DIFFERENCE) return NO_MATCH;
        if (!exactTitle || !exactArtists) {
            boolean pendingDuration = allowPendingDuration && original.hasDuration() && !track.hasDuration();
            if (difference > CLOSE_DURATION_DIFFERENCE && !pendingDuration) return NO_MATCH;
        }

        // 歌名及歌手决定主要顺序，时长越接近分数越高，专辑仅作辅助
        double titleWeight = exactTitle ? 4 : subtitleMatch ? 3.25 : 2 + similarity;
        double artistWeight = exactArtists ? 2 : simplifiedArtistMatch ? 1.5 : missingArtist ? 0 : 1;
        double durationWeight = knownDuration ? 0.5 * (1 - difference / MAX_DURATION_DIFFERENCE) : 0;
        return titleWeight + artistWeight + durationWeight + (sameAlbum ? 0.1 : 0);
    }

    private Set<String> artistNames(String value) {
        Set<String> names = new HashSet<>();
        for (String artist : ARTIST_SEPARATOR.split(Objects.toString(LangUtil.normalize(value), ""))) {
            String key = LangUtil.filterPunctuation(artist);
            switch (key) {
                case "":
                case "null":
                case "unknown":
                case "unknownartist":
                case "variousartists":
                case "未知歌手":
                case "未知艺术家":
                case "未知藝術家":
                case "群星":
                    break;
                default:
                    names.add(key);
            }
        }
        return names;
    }

    // 将歌手名单逐个转为简体比较键，兼容不同来源的繁简写法
    private Set<String> simplifiedArtistNames(Set<String> names) {
        return names.stream().map(LangUtil::toSimplifiedChinese).collect(Collectors.toSet());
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

    private static Pattern bareLabelPattern() {
        String markers = Arrays.stream(Version.values()).map(version -> version.markers)
                .filter(marker -> !marker.isEmpty()).collect(Collectors.joining("|"));
        String aliases = Arrays.stream(Version.values()).map(version -> version.aliases)
                .filter(alias -> !alias.isEmpty()).collect(Collectors.joining("|"));
        String standalone = "(?:" + markers + "|" + MIX_STYLE + "[ -]+mix)" + VERSION_ENDING + "?";
        String versionedAlias = "(?:" + aliases + ")" + VERSION_ENDING;
        String spaced = "\\s+((?:\\d{4}\\s+)?(?:" + standalone + "|" + versionedAlias + "))";
        String joined = "(?=[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}\\p{IsHangul}])"
                + "((?:" + markers + "|" + aliases + ")\\s*版本?|[纯純]伴奏)";
        return Pattern.compile("(?:" + spaced + "|" + joined + ")$");
    }

    private enum Version {
        RADIO_EDIT("radio edit"),
        EXTENDED("extended[ -]+mix", "extended"),
        SHORT("short version"),
        SLOWED_REVERB("slowed[ &+\\-]+(?:and\\s+)?reverb"),
        SPED_UP("sped[ -]+up|speed[ -]+up|加速"),
        SLOWED("slowed|慢速"),
        NIGHTCORE("nightcore|ナイトコア"),
        SPEED_CHANGED("变速|變速"),
        LIVE("live|concert|现场|現場|演唱会|演唱會|ライブ|라이브",
                "tour|festival|stage|session|巡演|音乐会|音樂會|공연"),
        INSTRUMENTAL("instrumental|inst|karaoke|backing[ -]+track|minus[ -]+one|minus[ -]+vocal"
                + "|no[ -]+vocal|off[ -]?vocal|vocal[ -]+removed|[纯純]?伴奏|卡拉\\s*ok"
                + "|无人声|無人聲|去人声|去人聲|オフボーカル|インスト|반주|노래방",
                "伴唱|纯音乐|純音樂|消音"),
        COVER("cover(?:ed)?|翻唱|カバー|커버", "tribute|rendition|remake|致敬|改编|改編"),
        REMIX("remix(?:ed)?|混音|重混|リミックス|리믹스",
                "mix|" + MIX_STYLE + "(?:[ -]+mix)?|电音|電音"),
        REMASTER("remaster(?:ed)?|重[制製]|リマスター"),
        RERECORDING("re[- ]?record(?:ed|ing)|重[录錄]|再録"),
        ACOUSTIC("acoustic|unplugged|不插[电電]|アコースティック|어쿠스틱", "stripped|原声|原聲"),
        DEMO("demo|小样|小樣|デモ|데모", "试听|試聽"),
        PIANO("", "piano|钢琴|鋼琴|ピアノ|피아노"),
        GUITAR("", "guitar|吉他|ギター|기타"),
        ORCHESTRAL("", "orchestra|symphony|管弦乐|管弦樂"),
        VIOLIN("", "violin|小提琴");

        private final String markers;
        private final String aliases;
        private final Pattern marker;
        private final Pattern alias;

        Version(String markers) {
            this(markers, "");
        }

        Version(String markers, String aliases) {
            this.markers = markers;
            this.aliases = aliases;
            marker = markers.isEmpty() ? null : Pattern.compile("(?<![a-z0-9])(?:" + markers + ")(?![a-z0-9])");
            alias = aliases.isEmpty() ? null : Pattern.compile("(?:" + aliases + ")");
        }
    }

    private final class RecordingTitle {
        private final String name;
        private final String nameWithoutSubtitle;
        private final String bilingualSubtitle;
        private final String japaneseSearchTitle;
        private final String soundtrackSearchTitle;
        private final Set<String> soundtrackCredits = new HashSet<>();
        private final Map<Version, String> versions = new EnumMap<>(Version.class);

        private RecordingTitle(String value) {
            String normalized = Objects.toString(LangUtil.normalize(value), "");
            Matcher brackets = BRACKETED_LABEL.matcher(normalized);
            StringBuffer base = new StringBuffer();
            while (brackets.find()) {
                String label = labelContents(brackets.group());
                String credit = soundtrackCreditKey(label);
                if (!credit.isEmpty()) {
                    soundtrackCredits.add(credit);
                    brackets.appendReplacement(base, " ");
                } else if (addVersion(label)) {
                    brackets.appendReplacement(base, " ");
                }
            }
            brackets.appendTail(base);

            String baseTitle = base.toString().trim();
            Matcher separators = LABEL_SEPARATOR.matcher(baseTitle);
            int separatorStart = -1, labelStart = -1;
            while (separators.find()) {
                separatorStart = separators.start();
                labelStart = separators.end();
            }
            if (separatorStart > 0 && addVersion(baseTitle.substring(labelStart))) {
                baseTitle = baseTitle.substring(0, separatorStart);
            } else {
                Matcher bare = BARE_LABEL.matcher(baseTitle);
                if (bare.find() && bare.start() > 0) {
                    String label = bare.group(1) != null ? bare.group(1) : bare.group(2);
                    if (addVersion(label)) baseTitle = baseTitle.substring(0, bare.start());
                }
            }
            name = titleKey(baseTitle);
            soundtrackSearchTitle = soundtrackCredits.isEmpty() || name.isEmpty() ? null : baseTitle;
            Matcher subtitle = BRACKETED_SUBTITLE.matcher(baseTitle);
            String mainTitle = baseTitle;
            String subtitleName = "", japaneseTitle = null;
            if (subtitle.find() && !SUBTITLE_VERSION_MARKER.matcher(subtitle.group()).find()) {
                mainTitle = baseTitle.substring(0, subtitle.start()).trim();
                String label = subtitle.group().trim();
                if (BRACKETED_LABEL.matcher(label).matches()) {
                    String alternate = labelContents(label);
                    subtitleName = titleKey(alternate);
                    if (KANA.matcher(mainTitle).find() && HAN_TITLE.matcher(subtitleName).matches())
                        japaneseTitle = mainTitle;
                    else if (KANA.matcher(alternate).find() && HAN_TITLE.matcher(titleKey(mainTitle)).matches())
                        japaneseTitle = alternate;
                }
            }
            nameWithoutSubtitle = titleKey(mainTitle);
            bilingualSubtitle = japaneseTitle == null ? "" : subtitleName;
            japaneseSearchTitle = japaneseTitle;
        }

        // 比较歌名时统一日文波浪线和全角、半角波浪号
        private String titleKey(String value) {
            return LangUtil.filterPunctuation(WAVE_DASH.matcher(value).replaceAll(""));
        }

        // 提取括号或引号内的标签内容
        private String labelContents(String label) {
            return label.substring(1, label.length() - 1).trim();
        }

        // 引号内是影视作品名，片名中的数字和版本关键词均属于出处
        private String soundtrackCreditKey(String label) {
            Matcher credit = SOUNDTRACK_CREDIT.matcher(label);
            if (!credit.matches()) return "";
            return titleKey(labelContents(credit.group(1)));
        }

        // 两边都标注出处时须指向同一作品
        private boolean compatibleSoundtrackCredit(RecordingTitle other) {
            return soundtrackCredits.isEmpty() || other.soundtrackCredits.isEmpty() || soundtrackCredits.equals(other.soundtrackCredits);
        }

        private boolean matchesWithoutSubtitle(RecordingTitle other) {
            return nameWithoutSubtitle.equals(other.name) || name.equals(other.nameWithoutSubtitle);
        }

        // 双语写法可以用日文原名或括号中的中文译名对应单语写法
        private boolean matchesBilingualTitle(RecordingTitle other) {
            if (japaneseSearchTitle != null && other.japaneseSearchTitle != null)
                return titleKey(japaneseSearchTitle).equals(titleKey(other.japaneseSearchTitle));
            if (japaneseSearchTitle != null)
                return nameWithoutSubtitle.equals(other.name) || bilingualSubtitle.equals(other.name);
            return other.japaneseSearchTitle != null
                    && (name.equals(other.nameWithoutSubtitle) || name.equals(other.bilingualSubtitle));
        }

        private boolean addVersion(String label) {
            Set<Version> types = EnumSet.noneOf(Version.class);
            String detail = label;
            for (Version version : Version.values()) {
                if (version.marker == null) continue;
                Matcher marker = version.marker.matcher(detail);
                if (!marker.find()) continue;
                types.add(version);
                detail = marker.replaceAll(" ");
            }
            detail = EDGE_LABEL_SEPARATORS.matcher(LABEL_DECORATION.matcher(detail).replaceAll(" ")).replaceAll("");
            // 容易出现在普通歌名里的词，仅在完整版本标签或组合标签中识别
            for (Version version : Version.values()) {
                if (version.alias == null || !version.alias.matcher(detail).matches()) continue;
                types.add(version);
                // Club Mix、House Mix 等保留风格，用于区分同曲的多个混音
                detail = version == Version.REMIX ? MIX_ENDING.matcher(detail).replaceFirst("") : "";
                break;
            }
            if (types.isEmpty()) return false;

            String key = LangUtil.filterPunctuation(detail);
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
