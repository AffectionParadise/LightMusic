package net.doge.sdk.service.playlist.tag;

import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.tag.TagLoader;
import net.doge.sdk.service.playlist.tag.impl.hotplaylisttag.*;

public class HotPlaylistTagReq {
    private static HotPlaylistTagReq instance;

    private HotPlaylistTagReq() {
    }

    public static HotPlaylistTagReq getInstance() {
        if (instance == null) instance = new HotPlaylistTagReq();
        return instance;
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
