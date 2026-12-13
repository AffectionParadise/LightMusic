package net.doge.sdk.service.playlist.tag;

import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.playlist.tag.impl.recplaylisttag.*;
import net.doge.sdk.service.tag.TagLoader;

public class RecPlaylistTagReq {
    private static final class Holder {
        static final RecPlaylistTagReq INSTANCE = new RecPlaylistTagReq();
    }

    private RecPlaylistTagReq() {
    }

    public static RecPlaylistTagReq getInstance() {
        return Holder.INSTANCE;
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
