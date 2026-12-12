package net.doge.sdk.service.album.tag;

import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.tag.TagLoader;
import net.doge.sdk.service.album.tag.impl.DbNewAlbumTagReq;
import net.doge.sdk.service.album.tag.impl.KgNewAlbumTagReq;
import net.doge.sdk.service.album.tag.impl.NcNewAlbumTagReq;

public class NewAlbumTagReq {
    private static NewAlbumTagReq instance;

    private NewAlbumTagReq() {
    }

    public static NewAlbumTagReq getInstance() {
        if (instance == null) instance = new NewAlbumTagReq();
        return instance;
    }

    /**
     * 加载新碟标签
     *
     * @return
     */
    public void initNewAlbumTag() {
        TagLoader.load(Tags.NEW_ALBUM,
                NcNewAlbumTagReq.getInstance()::initAlbumTag,
                KgNewAlbumTagReq.getInstance()::initIpTag,
                DbNewAlbumTagReq.getInstance()::initAlbumTag);
    }
}
