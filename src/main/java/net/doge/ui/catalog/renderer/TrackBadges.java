package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.NetResource;
import net.doge.catalog.source.NetResourceSource;
import net.doge.i18n.I18n;
import net.doge.infra.io.FileUtil;
import net.doge.ui.theme.ThemeIcon;
import net.doge.library.model.AudioFile;
import net.doge.platform.Format;
import net.doge.playback.AudioQuality;
import net.doge.ui.theme.ThemeManager;
import net.doge.util.core.text.StringUtil;

import java.awt.*;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static net.doge.infra.image.ScaleUtil.scale;

// 来源、音质和格式均使用原色矢量资源，不跟随主题图标染色。
public final class TrackBadges {
    private static final String[] SOURCES = {
            "source.nc", "source.kg", "source.qq", "source.kw", "source.mg", "source.xm", "source.qi",
            "source.me", "source.hk", "source.db", "source.dt", "source.bi", "source.hf", "source.gg",
            "source.fs", "source.yy", "source.fa", "source.lz", "source.qs"
    };
    private static final String[] QUALITY = {"quality.hr", "quality.sq", "quality.hq", "quality.mq", "quality.lq"};

    // 同一个原色 SVG 在不同显示器上交给 ThemeIcon 按目标像素栅格化。
    private static final Map<String, ThemeIcon> ICONS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<String, String> FORMATS = new HashMap<>();

    static {
        for (String suffix : Format.AUDIO_TYPE_SUPPORTED) FORMATS.put(suffix, "format." + suffix);
        FORMATS.put(Format.FLV, "format.flv");
    }

    // 本地文件有独立的来源标记，文件扩展名不代表音质。
    static String source(NetResource track) {
        if (track == null) return "source.local";
        int source = track.getSource();
        return source >= 0 && source < SOURCES.length ? SOURCES[source] : null;
    }

    // 详情页复用歌曲行的彩色来源徽标，不进行单色染色。
    public static ThemeIcon sourceIcon(NetResource item, boolean light) {
        String key = source(item);
        return key == null ? null : ICONS.computeIfAbsent(variant(key, light), ThemeIcon::load);
    }

    // 未知音质和新平台返回的越界标识都留空。
    static String quality(NetMusicInfo track) {
        int type = track == null ? AudioQuality.UNKNOWN : track.getQualityType();
        return type >= 0 && type < QUALITY.length ? QUALITY[type] : null;
    }

    // 保留热切换后的完整音源名称，供辅助功能读出。
    static String description(NetMusicInfo track) {
        if (track == null) return I18n.getText("navigation.localMusic");
        String platform = source(track) == null ? "" : NetResourceSource.NAMES[track.getSource()];
        return quality(track) == null ? platform : platform + " " + AudioQuality.QT_NAMES[track.getQualityType()];
    }

    // 标签尚未读取时使用本地文件后缀。音质始终由独立的质量字段提供。
    static String fileFormat(AudioFile file) {
        String format = file.getFormat();
        return StringUtil.isEmpty(format) ? FileUtil.getSuffix(file) : format;
    }

    // 只允许资源清单中的键，历史任务的未知格式使用通用标记。
    static String format(String value) {
        if (value == null) return "format.unknown";
        String key = value.trim().toLowerCase(Locale.ROOT);
        return FORMATS.getOrDefault(key.startsWith(".") ? key.substring(1) : key, "format.unknown");
    }

    // 在线歌曲不显示模型默认的 MP3，只有解析到明确后缀时才追加格式。
    static String resolvedFormat(NetMusicInfo track) {
        return track == null ? null : Format.audioSuffix(track.getPlayUrl());
    }

    // 紧凑行与双行共用相同的顺序，空间不足时整枚隐藏。
    // 窄列表的歌手热点从最后一个徽标之后开始，与实际绘制共用宽度规则。
    static int detailStart(NetMusicInfo track, int left, int width) {
        return paint(null, track, null, left, 0, width);
    }

    static int paint(Graphics2D g, NetMusicInfo track, AudioFile file, int left, int center, int width) {
        int right = left + width;
        int x = badge(g, source(track), left, center, right);
        x = badge(g, quality(track), x, center, right);
        String suffix = file == null ? resolvedFormat(track) : fileFormat(file);
        return file == null && suffix == null ? x : badge(g, format(suffix), x, center, right);
    }

    // 下载行优先保留文件格式，宽度足够时同时显示来源。
    public static int paintDownload(Graphics2D g, NetResource resource, String suffix, int left, int center, int width) {
        int right = left + width;
        String icon = format(suffix);
        int room = width - image(icon).getIconWidth() - scale(5);
        int x = resource == null || room < scale(20) ? left : badge(g, source(resource), left, center, right);
        return badge(g, icon, x, center, right);
    }

    // 深浅主题分别加载原色资源，保持平台底色、音质文字和格式轮廓独立。
    private static ThemeIcon image(String key) {
        return ICONS.computeIfAbsent(variant(key, ThemeManager.colors().light), ThemeIcon::load);
    }

    static String variant(String key, boolean light) {
        return light ? key.replace(".", ".light.") : key;
    }

    private static int badge(Graphics2D g, String key, int x, int center, int right) {
        if (key == null || x >= right) return x;
        ThemeIcon image = image(key);
        if (x + image.getIconWidth() > right) return x;
        if (g != null) image.paintIcon(null, g, x, center - image.getIconHeight() / 2);
        return x + image.getIconWidth() + scale(5);
    }
}
