package net.doge.ui.lyrics;

import lombok.Getter;
import net.doge.i18n.I18n;

import java.util.Arrays;

/**
 * 播放页可用的歌词列表样式
 */
public enum LyricListStyle {
    NORMAL("normal", "lyrics.style.normal"),
    SONNET("sonnet", "lyrics.style.sonnet"),
    TEMPERA("tempera", "lyrics.style.tempera"),
    LUMIERE("lumiere", "lyrics.style.lumiere"),
    HANABI("hanabi", "lyrics.style.hanabi"),
    MACHI("machi", "lyrics.style.machi"),
    NEBBIA("nebbia", "lyrics.style.nebbia"),
    METAPHOR("metaphor", "lyrics.style.metaphor"),
    CLASSIC("classic", "lyrics.style.classic"),
    CADENZA("cadenza", "lyrics.style.cadenza"),
    PARTITA("partita", "lyrics.style.partita"),
    FUME("fume", "lyrics.style.fume"),
    TILT("tilt", "lyrics.style.tilt"),
    CLADDAGH("claddagh", "lyrics.style.claddagh"),
    MONET("monet", "lyrics.style.monet"),
    PENDOLO("pendolo", "lyrics.style.pendolo"),
    CAPPELLA("cappella", "lyrics.style.cappella"),
    DIORAMA("diorama", "lyrics.style.diorama"),
    RINGS_52HZ("mod:visualizer52hz:rings", "lyrics.style.52Hz"),
    IRON_TIME("mod:iron-time:iron-time", "lyrics.style.ironTime"),
    LIZI_PARTICLES("mod:lizi-001-particles:stage", "lyrics.style.liziParticles"),
    LIZI_STARFIELD("mod:lizi-002-starfield:stage", "lyrics.style.liziStarfield"),
    LIZI_EMBERS("mod:lizi-010-embers:stage", "lyrics.style.liziEmbers"),
    LIZI_CUBE("mod:lizi-031-cube:stage", "lyrics.style.liziCube"),
    LIZI_ETCH("mod:lizi-067-etch:stage", "lyrics.style.liziEtch"),
    LIZI_FROST("mod:lizi-083-frost:stage", "lyrics.style.liziFrost"),
    LIZI_BIOLUMA("mod:lizi-099-bioluma:stage", "lyrics.style.liziBioluma"),
    LIZI_BLOCK_WALL("mod:lizi-510-blockwall:stage", "lyrics.style.liziBlockWall"),
    LIZI_THUNDERHEAD("mod:lizi-542-thunderhead:stage", "lyrics.style.liziThunderhead"),
    LIZI_RAIN_PAVILION("mod:lizi-552-rainpavilion:stage", "lyrics.style.liziRainPavilion"),
    LIZI_HIGHWAY("mod:lizi-559-highway:stage", "lyrics.style.liziHighway"),
    LIZI_POP_ART("mod:lizi-561-popart:stage", "lyrics.style.liziPopArt"),
    VOXEL_ARCADE("mod:lizi-563-arcade:stage", "lyrics.style.voxelArcade"),
    LIZI_TUNNEL("mod:lizi-582-tunnel:stage", "lyrics.style.liziTunnel"),
    LIZI_NOIR("mod:lizi-604-noir:stage", "lyrics.style.liziNoir"),
    LIZI_PORTAL("mod:lizi-614-portal:stage", "lyrics.style.liziPortal"),
    LIZI_UNDERWATER("mod:lizi-617-underwater:stage", "lyrics.style.liziUnderwater"),
    LIZI_OVERPASS("mod:lizi-621-overpass:stage", "lyrics.style.liziOverpass"),
    LIZI_PAPER_FLASH("mod:lizi-628-paperflash:stage", "lyrics.style.liziPaperFlash"),
    LIZI_MOTION_PATH("mod:lizi-629-motionpath:stage", "lyrics.style.liziMotionPath"),
    LIZI_STAR_TRACK("mod:lizi-631-startrack:stage", "lyrics.style.liziStarTrack"),
    GO_CODE("mod:go-code-lyrics:editor", "lyrics.style.goCode"),
    MISIDE_DROP("mod:miside-drop:miside-drop", "lyrics.style.misideDrop"),
    WAVE_LIGHT("mod:wave-light:wave-light", "lyrics.style.waveLight"),
    WORD_TIDE("mod:zichao:zichao", "lyrics.style.wordTide"),
    CINERAMA("mod:cinerama:cinerama-screen", "lyrics.style.cinerama"),
    DELIVERED("mod:lizi-imessage-504:delivered", "lyrics.style.delivered"),
    ROOM("mod:room:room", "lyrics.style.room"),
    PROMPT("mod:visualizer-prompt:prompt", "lyrics.style.prompt"),
    KINETIC("mod:visualizer-kinetic:kinetic", "lyrics.style.kinetic"),
    WENFLASH("mod:wenflash:wenflash", "lyrics.style.wenflash"),
    STARDRIFT("mod:stardrift:stardrift", "lyrics.style.stardrift"),
    LETTERPRESS("mod:letterpress:letterpress", "lyrics.style.letterpress"),
    SWEET_LYRICS("mod:sweet-lyrics:sweet-lyrics", "lyrics.style.sweetLyrics"),
    HUAJIAN("mod:huajian:stage", "lyrics.style.huajian"),
    VINYL_DISC("mod:vinyl-disc:disc", "lyrics.style.vinylDisc"),
    HOPSCOTCH("mod:visualizer-jump:jump-course", "lyrics.style.hopscotch");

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
    // 只为需要封面或调色板的场景传输图片。
    public boolean usesCover() {
        return this == MONET || this == WAVE_LIGHT || this == DELIVERED || this == WENFLASH || this == VINYL_DISC;
    }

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
