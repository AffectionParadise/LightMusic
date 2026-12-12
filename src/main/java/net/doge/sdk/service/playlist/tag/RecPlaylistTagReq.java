package net.doge.sdk.service.playlist.tag;

import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.tag.TagLoader;
import net.doge.sdk.service.playlist.tag.impl.recplaylisttag.*;

public class RecPlaylistTagReq {
    private static RecPlaylistTagReq instance;

    private RecPlaylistTagReq() {
    }

    public static RecPlaylistTagReq getInstance() {
        if (instance == null) instance = new RecPlaylistTagReq();
        return instance;
    }

    /**
     * 加载推荐歌单标签
     *
     * @return
     */
    public void initRecPlaylistTag() {
        TagLoader.load(Tags.REC_PLAYLIST,
                NcRecPlaylistTagReq.getInstance()::initRecPlaylistTag,
                KgRecPlaylistTagReq.getInstance()::initRecPlaylistTag,
                QqRecPlaylistTagReq.getInstance()::initRecPlaylistTag,
                MeRecPlaylistTagReq.getInstance()::initRecPlaylistTag,
                FsRecPlaylistTagReq.getInstance()::initRecPlaylistTag);
    }
}
