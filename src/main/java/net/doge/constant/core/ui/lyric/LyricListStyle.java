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
    IRON_TIME("mod:iron-time:iron-time", "lyricListStyleIronTime"),
    LIZI_PARTICLES("mod:lizi-001-particles:stage", "lyricListStyleLiziParticles"),
    LIZI_STARFIELD("mod:lizi-002-starfield:stage", "lyricListStyleLiziStarfield"),
    LIZI_EMBERS("mod:lizi-010-embers:stage", "lyricListStyleLiziEmbers"),
    LIZI_CUBE("mod:lizi-031-cube:stage", "lyricListStyleLiziCube"),
    LIZI_ETCH("mod:lizi-067-etch:stage", "lyricListStyleLiziEtch"),
    LIZI_FROST("mod:lizi-083-frost:stage", "lyricListStyleLiziFrost"),
    LIZI_BIOLUMA("mod:lizi-099-bioluma:stage", "lyricListStyleLiziBioluma"),
    LIZI_BLOCK_WALL("mod:lizi-510-blockwall:stage", "lyricListStyleLiziBlockWall"),
    LIZI_THUNDERHEAD("mod:lizi-542-thunderhead:stage", "lyricListStyleLiziThunderhead"),
    LIZI_RAIN_PAVILION("mod:lizi-552-rainpavilion:stage", "lyricListStyleLiziRainPavilion"),
    LIZI_HIGHWAY("mod:lizi-559-highway:stage", "lyricListStyleLiziHighway"),
    LIZI_POP_ART("mod:lizi-561-popart:stage", "lyricListStyleLiziPopArt"),
    VOXEL_ARCADE("mod:lizi-563-arcade:stage", "lyricListStyleVoxelArcade"),
    LIZI_TUNNEL("mod:lizi-582-tunnel:stage", "lyricListStyleLiziTunnel"),
    LIZI_NOIR("mod:lizi-604-noir:stage", "lyricListStyleLiziNoir"),
    LIZI_PORTAL("mod:lizi-614-portal:stage", "lyricListStyleLiziPortal"),
    LIZI_UNDERWATER("mod:lizi-617-underwater:stage", "lyricListStyleLiziUnderwater"),
    LIZI_OVERPASS("mod:lizi-621-overpass:stage", "lyricListStyleLiziOverpass"),
    LIZI_PAPER_FLASH("mod:lizi-628-paperflash:stage", "lyricListStyleLiziPaperFlash"),
    LIZI_MOTION_PATH("mod:lizi-629-motionpath:stage", "lyricListStyleLiziMotionPath"),
    LIZI_STAR_TRACK("mod:lizi-631-startrack:stage", "lyricListStyleLiziStarTrack");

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
