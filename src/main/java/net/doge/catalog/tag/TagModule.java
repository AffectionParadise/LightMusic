package net.doge.catalog.tag;

import net.doge.catalog.source.NetResourceSource;

// 模块标识同时声明所属分类和平台，查询参数与显示顺序无关。
public enum TagModule {
    // 节目搜索 (猫耳)
    PROGRAM_SEARCH_ME(Tags.PROGRAM_SEARCH, NetResourceSource.ME),

    // 曲风歌单 (网易云)
    STYLE_PLAYLIST_NC(Tags.REC_PLAYLIST, NetResourceSource.NC),
    // 推荐歌单(推荐) (酷狗)
    RECOMMEND_CAT_PLAYLIST_KG(Tags.REC_PLAYLIST, NetResourceSource.KG),
    // 分类推荐歌单(最新) (QQ)
    NEW_PLAYLIST_QQ(Tags.REC_PLAYLIST, NetResourceSource.QQ),
    // 分类歌单(最新) (猫耳)
    NEW_PLAYLIST_ME(Tags.REC_PLAYLIST, NetResourceSource.ME),
    // 分类歌单 (5sing)
    NEW_PLAYLIST_FS(Tags.REC_PLAYLIST, NetResourceSource.FS),

    // 精品歌单 (网易云)
    HIGH_QUALITY_PLAYLIST_NC(Tags.HOT_PLAYLIST, NetResourceSource.NC),
    // 网友精选碟 (网易云)
    PICKED_PLAYLIST_NC(Tags.HOT_PLAYLIST, NetResourceSource.NC),
    // Top 歌单 (酷狗)
    TOP_PLAYLIST_KG(Tags.HOT_PLAYLIST, NetResourceSource.KG),
    // 编辑精选歌单 (酷狗)
    IP_PLAYLIST_KG(Tags.HOT_PLAYLIST, NetResourceSource.KG),
    // 分类歌单 (QQ)
    CAT_PLAYLIST_QQ(Tags.HOT_PLAYLIST, NetResourceSource.QQ),
    // 分类歌单 (酷我)
    CAT_PLAYLIST_KW(Tags.HOT_PLAYLIST, NetResourceSource.KW),
    // 分类歌单 (咪咕)
    CAT_PLAYLIST_MG(Tags.HOT_PLAYLIST, NetResourceSource.MG),
    // 分类歌单 (千千)
    CAT_PLAYLIST_QI(Tags.HOT_PLAYLIST, NetResourceSource.QI),
    // 分类歌单 (猫耳)
    CAT_PLAYLIST_ME(Tags.HOT_PLAYLIST, NetResourceSource.ME),
    // 探索歌单 (猫耳)
    EXP_PLAYLIST_ME(Tags.HOT_PLAYLIST, NetResourceSource.ME),
    // 分类歌单 (5sing)
    HOT_PLAYLIST_FS(Tags.HOT_PLAYLIST, NetResourceSource.FS),

    // 曲风歌曲 (网易云)
    STYLE_HOT_SONG_NC(Tags.HOT_SONG, NetResourceSource.NC),
    // 歌曲推荐 (酷狗)
    CARD_SONG_KG(Tags.HOT_SONG, NetResourceSource.KG),
    // 主题歌曲 (酷狗)
    THEME_SONG_KG(Tags.HOT_SONG, NetResourceSource.KG),
    // 频道歌曲 (酷狗)
    FM_SONG_KG(Tags.HOT_SONG, NetResourceSource.KG),
    // 编辑精选歌曲 (酷狗)
    IP_SONG_KG(Tags.HOT_SONG, NetResourceSource.KG),
    // 热门歌曲 (音乐磁场)
    HOT_MUSIC_HF(Tags.HOT_SONG, NetResourceSource.HF),
    // 热门歌曲 (咕咕咕音乐)
    HOT_MUSIC_GG(Tags.HOT_SONG, NetResourceSource.GG),

    // 新歌速递 (网易云)
    FAST_NEW_SONG_NC(Tags.NEW_SONG, NetResourceSource.NC),
    // 曲风歌曲 (网易云)
    STYLE_NEW_SONG_NC(Tags.NEW_SONG, NetResourceSource.NC),
    // 推荐新歌 (酷狗)
    RECOMMEND_NEW_SONG_KG(Tags.NEW_SONG, NetResourceSource.KG),
    // 风格歌曲 (酷狗)
    STYLE_SONG_KG(Tags.NEW_SONG, NetResourceSource.KG),
    // 主题歌单歌曲 (酷狗)
    THEME_PLAYLIST_SONG_KG(Tags.NEW_SONG, NetResourceSource.KG),
    // 推荐新歌 (QQ)
    RECOMMEND_NEW_SONG_QQ(Tags.NEW_SONG, NetResourceSource.QQ),
    // 推荐新歌 (音乐磁场)
    RECOMMEND_NEW_SONG_HF(Tags.NEW_SONG, NetResourceSource.HF),
    // 推荐新歌 (咕咕咕音乐)
    RECOMMEND_NEW_SONG_GG(Tags.NEW_SONG, NetResourceSource.GG),
    // 推荐新歌 (5sing)
    RECOMMEND_NEW_SONG_FS(Tags.NEW_SONG, NetResourceSource.FS),

    // 新碟上架 (网易云)
    NEW_ALBUM_NC(Tags.NEW_ALBUM, NetResourceSource.NC),
    // 数字专辑语种风格馆 (网易云)
    LANG_DI_ALBUM_NC(Tags.NEW_ALBUM, NetResourceSource.NC),
    // 曲风专辑 (网易云)
    STYLE_ALBUM_NC(Tags.NEW_ALBUM, NetResourceSource.NC),
    // 新碟上架 (酷狗)
    NEW_ALBUM_KG(Tags.NEW_ALBUM, NetResourceSource.KG),
    // 编辑精选专辑 (酷狗)
    IP_ALBUM_KG(Tags.NEW_ALBUM, NetResourceSource.KG),
    // 新碟上架 (QQ)
    NEW_ALBUM_QQ(Tags.NEW_ALBUM, NetResourceSource.QQ),
    // 分类专辑 (豆瓣)
    CAT_ALBUM_DB(Tags.NEW_ALBUM, NetResourceSource.DB),
    // 分类专辑 (堆糖)
    CAT_ALBUM_DT(Tags.NEW_ALBUM, NetResourceSource.DT),

    // 歌手榜 (网易云)
    ARTIST_RANK_LIST_NC(Tags.ARTIST, NetResourceSource.NC),
    // 分类歌手 (网易云)
    CAT_ARTIST_NC(Tags.ARTIST, NetResourceSource.NC),
    // 曲风歌手 (网易云)
    STYLE_ARTIST_NC(Tags.ARTIST, NetResourceSource.NC),
    // 热门歌手 (酷狗)
    HOT_ARTIST_LIST_KG(Tags.ARTIST, NetResourceSource.KG),
    // 编辑精选歌手 (酷狗)
    IP_ARTIST_KG(Tags.ARTIST, NetResourceSource.KG),
    // 歌手榜单 (QQ)
    ARTIST_RANK_QQ(Tags.ARTIST, NetResourceSource.QQ),
    // 推荐歌手 (酷我)
    ARTIST_LIST_KW(Tags.ARTIST, NetResourceSource.KW),
    // 全部歌手 (酷我)
    ALL_ARTIST_KW(Tags.ARTIST, NetResourceSource.KW),
    // 分类歌手 (咪咕)
    CAT_ARTIST_MG(Tags.ARTIST, NetResourceSource.MG),
    // 分类歌手 (千千)
    CAT_ARTIST_QI(Tags.ARTIST, NetResourceSource.QI),
    // 分类声优 (猫耳)
    CAT_CV_ME(Tags.ARTIST, NetResourceSource.ME),

    // 分类热门电台 (网易云)
    CAT_HOT_RADIO_NC(Tags.RADIO, NetResourceSource.NC),
    // 分类推荐电台 (网易云)
    CAT_REC_RADIO_NC(Tags.RADIO, NetResourceSource.NC),
    // 排行榜电台 (喜马拉雅)
    RANK_RADIO_XM(Tags.RADIO, NetResourceSource.XM),
    // 分类电台 (喜马拉雅)
    CAT_RADIO_XM(Tags.RADIO, NetResourceSource.XM),
    // 频道电台 (喜马拉雅)
    CHANNEL_RADIO_XM(Tags.RADIO, NetResourceSource.XM),
    // 分类电台 (猫耳)
    CAT_RADIO_ME(Tags.RADIO, NetResourceSource.ME),
    // 分类电台 (豆瓣)
    CAT_RADIO_DB(Tags.RADIO, NetResourceSource.DB),
    // 分类游戏电台 (豆瓣)
    CAT_GAME_RADIO_DB(Tags.RADIO, NetResourceSource.DB),
    // 分类电台 (咪咕)
    CAT_RADIO_MG(Tags.RADIO, NetResourceSource.MG),

    // 探索节目 (猫耳)
    EXP_PROGRAM_ME(Tags.PROGRAM, NetResourceSource.ME),
    // 首页分类节目 (猫耳)
    INDEX_CAT_PROGRAM_ME(Tags.PROGRAM, NetResourceSource.ME),

    // MV 排行 (网易云)
    MV_RANK_NC(Tags.MV, NetResourceSource.NC),
    // 全部 MV (网易云)
    ALL_MV_NC(Tags.MV, NetResourceSource.NC),
    // 推荐 MV (酷狗)
    RECOMMEND_MV_KG(Tags.MV, NetResourceSource.KG),
    // 编辑精选 MV (酷狗)
    IP_MV_KG(Tags.MV, NetResourceSource.KG),
    // 推荐 MV (QQ)
    RECOMMEND_MV_QQ(Tags.MV, NetResourceSource.QQ),
    // 推荐 MV (QQ)
    RECOMMEND_MV_QQ_2(Tags.MV, NetResourceSource.QQ),
    // 最新 MV (QQ)
    NEW_MV_QQ(Tags.MV, NetResourceSource.QQ),
    // 推荐 MV (酷我)
    RECOMMEND_MV_KW(Tags.MV, NetResourceSource.KW),
    // 推荐视频 (好看)
    RECOMMEND_VIDEO_HK(Tags.MV, NetResourceSource.HK),
    // 分区排行榜视频 (哔哩哔哩)
    CAT_RANK_VIDEO_BI(Tags.MV, NetResourceSource.BI),
    // 每周必看视频 (哔哩哔哩)
    POP_SERIES_VIDEO_BI(Tags.MV, NetResourceSource.BI),
    // 视频 (发姐)
    VIDEO_FA(Tags.MV, NetResourceSource.FA),
    // 视频 (李志)
    VIDEO_LZ(Tags.MV, NetResourceSource.LZ);

    final Tags group;
    final int source;

    TagModule(Tags group, int source) {
        this.group = group;
        this.source = source;
    }
}
