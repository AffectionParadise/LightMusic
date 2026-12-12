package net.doge.sdk.service.music.tag;

import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.tag.TagLoader;
import net.doge.sdk.service.music.tag.impl.newsongtag.FsNewSongTagReq;
import net.doge.sdk.service.music.tag.impl.newsongtag.KgNewSongTagReq;
import net.doge.sdk.service.music.tag.impl.newsongtag.NcNewSongTagReq;

public class NewSongTagReq {
    private static NewSongTagReq instance;

    private NewSongTagReq() {
    }

    public static NewSongTagReq getInstance() {
        if (instance == null) instance = new NewSongTagReq();
        return instance;
    }

    /**
     * 加载新歌标签
     *
     * @return
     */
    public void initNewSongTag() {
//        Tags.newSongTag.put("异次元", new String[]{"", "", "", "", "", "", "forum-13", "", ""});
        TagLoader.load(Tags.NEW_SONG,
                NcNewSongTagReq.getInstance()::initNewSongTag,
                KgNewSongTagReq.getInstance()::initNewSongTag,
                KgNewSongTagReq.getInstance()::initThemePlaylistTag,
                FsNewSongTagReq.getInstance()::initNewSongTag);
    }
}
