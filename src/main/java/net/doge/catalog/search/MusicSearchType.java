package net.doge.catalog.search;

import net.doge.catalog.source.NetResourceSource;

/**
 * @author Doge
 * @description 音乐搜索类型
 * @date 2020/12/7
 */
public class MusicSearchType {
    // 常规
    public static final int NORMAL = 0;
    // 歌词
    public static final int LYRIC = 1;
    // 节目
    public static final int PROGRAM = 2;

    // 对应 MusicSearchReq 的各搜索分支，聚合搜索支持全部类别。
    public static boolean supports(int source, int type) {
        if (source == NetResourceSource.ALL) return type >= NORMAL && type <= PROGRAM;
        switch (type) {
            case NORMAL:
                return source == NetResourceSource.NC || source == NetResourceSource.KG
                        || source == NetResourceSource.QQ || source == NetResourceSource.KW
                        || source == NetResourceSource.MG || source == NetResourceSource.QI
                        || source == NetResourceSource.HF || source == NetResourceSource.GG
                        || source == NetResourceSource.FS || source == NetResourceSource.QS;
            case LYRIC:
                return source == NetResourceSource.NC || source == NetResourceSource.KG
                        || source == NetResourceSource.QQ || source == NetResourceSource.MG;
            case PROGRAM:
                return source == NetResourceSource.NC || source == NetResourceSource.XM || source == NetResourceSource.ME;
            default:
                return false;
        }
    }

    // 只有猫耳支持节目细分标签，其他节目源需要传默认分类。
    public static boolean supportsTag(int source) {
        return source == NetResourceSource.ALL || source == NetResourceSource.ME;
    }
}
