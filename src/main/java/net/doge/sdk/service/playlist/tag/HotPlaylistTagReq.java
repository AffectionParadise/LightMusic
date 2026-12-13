package net.doge.sdk.service.playlist.tag;

import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.playlist.tag.impl.hotplaylisttag.*;
import net.doge.sdk.service.tag.TagLoader;

public class HotPlaylistTagReq {
    private static final class Holder {
        static final HotPlaylistTagReq INSTANCE = new HotPlaylistTagReq();
    }

    private HotPlaylistTagReq() {
    }

    public static HotPlaylistTagReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 加载歌单标签
     *
     * @return
     */
    public void initHotPlaylistTag() {
        TagLoader.load(Tags.HOT_PLAYLIST,
                NcHotPlaylistTagReq.getInstance()::initHighQualityPlaylistTag,
                NcHotPlaylistTagReq.getInstance()::initPickedPlaylistTag,
                KgHotPlaylistTagReq.getInstance()::initHotPlaylistTag,
                KgHotPlaylistTagReq.getInstance()::initIpTag,
                QqHotPlaylistTagReq.getInstance()::initHotPlaylistTag,
                KwHotPlaylistTagReq.getInstance()::initHotPlaylistTag,
                MgHotPlaylistTagReq.getInstance()::initHotPlaylistTag,
                QiHotPlaylistTagReq.getInstance()::initHotPlaylistTag,
                MeHotPlaylistTagReq.getInstance()::initHotPlaylistTag,
                MeHotPlaylistTagReq.getInstance()::initExpPlaylistTag,
                FsHotPlaylistTagReq.getInstance()::initHotPlaylistTag);
    }
}
