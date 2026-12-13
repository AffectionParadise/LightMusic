package net.doge.catalog.source;

/**
 * 业务支持的源
 */
public class SourceSupported {
    // HF 搜索不接受自定义每页条数，一次只请求一页以免多页串行超时。
    public static final int HF_SONG_PAGE_SIZE = 22;

    // 在线音乐搜索
    public static final int[] NET_MUSIC_SEARCH = {
            NetResourceSource.NC,
            NetResourceSource.KG,
            NetResourceSource.QQ,
            NetResourceSource.KW,
            NetResourceSource.MG,
            NetResourceSource.QI,
            NetResourceSource.XM,
            NetResourceSource.ME,
            NetResourceSource.HF,
            NetResourceSource.GG,
            NetResourceSource.FS,
            NetResourceSource.QS,
            NetResourceSource.ALL
    };

    // 榜单
    public static final int[] NET_RANK = {
            NetResourceSource.NC,
            NetResourceSource.KG,
            NetResourceSource.QQ,
            NetResourceSource.KW,
            NetResourceSource.MG,
            NetResourceSource.QI,
            NetResourceSource.ME,
            NetResourceSource.QS,
            NetResourceSource.ALL
    };

    // 歌单搜索
    public static final int[] NET_PLAYLIST_SEARCH = {
            NetResourceSource.NC,
            NetResourceSource.KG,
            NetResourceSource.QQ,
            NetResourceSource.KW,
            NetResourceSource.MG,
            NetResourceSource.FS,
            NetResourceSource.QS,
            NetResourceSource.ALL
    };

    // 专辑搜索
    public static final int[] NET_ALBUM_SEARCH = {
            NetResourceSource.NC,
            NetResourceSource.KG,
            NetResourceSource.QQ,
            NetResourceSource.KW,
            NetResourceSource.MG,
            NetResourceSource.QI,
            NetResourceSource.DB,
            NetResourceSource.DT,
            NetResourceSource.QS,
            NetResourceSource.ALL
    };

    // 歌手搜索
    public static final int[] NET_ARTIST_SEARCH = {
            NetResourceSource.NC,
            NetResourceSource.KG,
            NetResourceSource.QQ,
            NetResourceSource.KW,
            NetResourceSource.MG,
            NetResourceSource.QI,
            NetResourceSource.ME,
            NetResourceSource.DB,
            NetResourceSource.QS,
            NetResourceSource.ALL
    };

    // 电台搜索
    public static final int[] NET_RADIO_SEARCH = {
            NetResourceSource.NC,
            NetResourceSource.XM,
            NetResourceSource.ME,
            NetResourceSource.DB,
            NetResourceSource.ALL
    };

    // MV 搜索
    public static final int[] NET_MV_SEARCH = {
            NetResourceSource.NC,
            NetResourceSource.KG,
            NetResourceSource.QQ,
            NetResourceSource.KW,
            NetResourceSource.HK,
            NetResourceSource.BI,
            NetResourceSource.YY,
            NetResourceSource.ALL
    };

    // 用户搜索
    public static final int[] NET_USER_SEARCH = {
            NetResourceSource.NC,
            NetResourceSource.QQ,
            NetResourceSource.XM,
            NetResourceSource.ME,
            NetResourceSource.FS,
            NetResourceSource.HK,
            NetResourceSource.DB,
            NetResourceSource.DT,
            NetResourceSource.BI,
            NetResourceSource.ALL
    };

    // 推荐
    // 推荐歌单
    public static final int[] RECOMMEND_PLAYLIST = {
            NetResourceSource.NC,
            NetResourceSource.KG,
            NetResourceSource.QQ,
            NetResourceSource.KW,
            NetResourceSource.MG,
            NetResourceSource.QI,
            NetResourceSource.ME,
            NetResourceSource.FS,
            NetResourceSource.BI,
            NetResourceSource.QS,
            NetResourceSource.ALL
    };
    // 精品歌单
    public static final int[] HIGH_QUALITY_PLAYLIST = {
            NetResourceSource.NC,
            NetResourceSource.KG,
            NetResourceSource.QQ,
            NetResourceSource.KW,
            NetResourceSource.MG,
            NetResourceSource.QI,
            NetResourceSource.ME,
            NetResourceSource.FS,
            NetResourceSource.ALL
    };
    // 热门歌曲
    public static final int[] HOT_MUSIC = {
            NetResourceSource.NC,
            NetResourceSource.KG,
            NetResourceSource.QQ,
            NetResourceSource.KW,
            NetResourceSource.MG,
            NetResourceSource.HF,
            NetResourceSource.GG,
            NetResourceSource.FS,
            NetResourceSource.FA,
            NetResourceSource.ALL
    };
    // 新歌速递
    public static final int[] NEW_MUSIC = {
            NetResourceSource.NC,
            NetResourceSource.KG,
            NetResourceSource.QQ,
            NetResourceSource.KW,
            NetResourceSource.MG,
            NetResourceSource.QI,
            NetResourceSource.HF,
            NetResourceSource.GG,
            NetResourceSource.FS,
            NetResourceSource.ALL
    };
    // 新碟上架
    public static final int[] NEW_ALBUM = {
            NetResourceSource.NC,
            NetResourceSource.KG,
            NetResourceSource.QQ,
            NetResourceSource.MG,
            NetResourceSource.QI,
            NetResourceSource.DT,
            NetResourceSource.DB,
            NetResourceSource.LZ,
            NetResourceSource.ALL
    };
    // 歌手榜单
    public static final int[] ARTIST_LIST = {
            NetResourceSource.NC,
            NetResourceSource.KG,
            NetResourceSource.QQ,
            NetResourceSource.KW,
            NetResourceSource.MG,
            NetResourceSource.QI,
            NetResourceSource.ME,
            NetResourceSource.ALL
    };
    // 新晋电台
    public static final int[] NEW_RADIO = {
            NetResourceSource.NC,
            NetResourceSource.QQ,
            NetResourceSource.MG,
            NetResourceSource.ME,
            NetResourceSource.ALL
    };
    // 热门电台
    public static final int[] HOT_RADIO = {
            NetResourceSource.NC,
            NetResourceSource.MG,
            NetResourceSource.XM,
            NetResourceSource.ME,
            NetResourceSource.DB,
            NetResourceSource.ALL
    };
    // 推荐节目
    public static final int[] RECOMMEND_PROGRAM = {
            NetResourceSource.NC,
            NetResourceSource.ME,
            NetResourceSource.ALL
    };
    // 推荐 MV
    public static final int[] RECOMMEND_MV = {
            NetResourceSource.NC,
            NetResourceSource.KG,
            NetResourceSource.QQ,
            NetResourceSource.KW,
            NetResourceSource.QI,
            NetResourceSource.FS,
            NetResourceSource.HK,
            NetResourceSource.BI,
            NetResourceSource.FA,
            NetResourceSource.LZ,
            NetResourceSource.ALL
    };
}
