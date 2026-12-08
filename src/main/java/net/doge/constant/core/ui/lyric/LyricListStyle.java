package net.doge.constant.core.ui.lyric;

import lombok.Getter;
import net.doge.constant.core.lang.I18n;

import java.util.Arrays;

/**
 * 播放页可用的歌词列表样式
 */
public enum LyricListStyle {
    NORMAL("normal", "lyricListStyleNormal"),
    SONNET("sonnet", "lyricListStyleSonnet"),
    TEMPERA("tempera", "lyricListStyleTempera"),
    LUMIERE("lumiere", "lyricListStyleLumiere"),
    HANABI("hanabi", "lyricListStyleHanabi"),
    MACHI("machi", "lyricListStyleMachi"),
    NEBBIA("nebbia", "lyricListStyleNebbia"),
    METAPHOR("metaphor", "lyricListStyleMetaphor"),
    CLASSIC("classic", "lyricListStyleClassic"),
    CADENZA("cadenza", "lyricListStyleCadenza"),
    PARTITA("partita", "lyricListStylePartita"),
    FUME("fume", "lyricListStyleFume"),
    TILT("tilt", "lyricListStyleTilt"),
    CLADDAGH("claddagh", "lyricListStyleCladdagh"),
    MONET("monet", "lyricListStyleMonet"),
    PENDOLO("pendolo", "lyricListStylePendolo"),
    CAPPELLA("cappella", "lyricListStyleCappella"),
    DIORAMA("diorama", "lyricListStyleDiorama"),
    RINGS_52HZ("mod:visualizer52hz:rings", "lyricListStyle52Hz"),
    IRON_TIME("mod:iron-time:iron-time", "lyricListStyleIronTime");

    // 获取配置中用于保存样式的固定标识
    @Getter
    private final String id;
    private final String label;

    // 绑定样式的配置标识和本地化名称键
    LyricListStyle(String id, String label) {
        this.id = id;
        this.label = label;
    }

    // 按下拉框中的顺序获取本地化名称
    public static String[] getNames() {
        return Arrays.stream(values()).map(style -> I18n.getText(style.label)).toArray(String[]::new);
    }

    // 判断该样式是否使用 Folia 渲染器
    public boolean isFolia() {
        return this != NORMAL;
    }

    // 普通样式兼容旧标识以及未设置样式的配置
    public static LyricListStyle fromId(String id) {
        for (LyricListStyle style : values()) {
            if (style.id.equals(id)) return style;
        }
        return NORMAL;
    }
}
