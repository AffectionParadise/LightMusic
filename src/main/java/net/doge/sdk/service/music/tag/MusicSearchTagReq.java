package net.doge.sdk.service.music.tag;

import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.tag.TagLoader;
import net.doge.sdk.service.music.tag.impl.musicsearchtag.MeMusicSearchTagReq;

public class MusicSearchTagReq {
    private static final class Holder {
        static final MusicSearchTagReq INSTANCE = new MusicSearchTagReq();
    }

    private MusicSearchTagReq() {
    }

    public static MusicSearchTagReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 加载节目搜索子标签
     *
     * @return
     */
    public void initProgramSearchTag() {
        TagLoader.load(Tags.PROGRAM_SEARCH,
                MeMusicSearchTagReq.getInstance()::initProgramSearchTag);
    }
}
