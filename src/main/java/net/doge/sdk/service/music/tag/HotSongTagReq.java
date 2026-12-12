package net.doge.sdk.service.music.tag;

import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.tag.TagLoader;
import net.doge.sdk.service.music.tag.impl.hotsongtag.KgHotSongTagReq;
import net.doge.sdk.service.music.tag.impl.hotsongtag.NcHotSongTagReq;

public class HotSongTagReq {
    private static HotSongTagReq instance;

    private HotSongTagReq() {
    }

    public static HotSongTagReq getInstance() {
        if (instance == null) instance = new HotSongTagReq();
        return instance;
    }

    /**
     * 加载飙升歌曲标签
     *
     * @return
     */
    public void initHotSongTag() {
//        Tags.hotSongTag.put("异次元", new String[]{"", "", "", "", "", "forum-13", ""});
        TagLoader.load(Tags.HOT_SONG,
                NcHotSongTagReq.getInstance()::initHotSongTag,
                KgHotSongTagReq.getInstance()::initThemeSongTag,
                KgHotSongTagReq.getInstance()::initFmTag,
                KgHotSongTagReq.getInstance()::initIpTag);
    }
}
