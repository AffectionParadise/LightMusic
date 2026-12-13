package net.doge.sdk.service.album.tag;

import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.album.tag.impl.DbNewAlbumTagReq;
import net.doge.sdk.service.album.tag.impl.KgNewAlbumTagReq;
import net.doge.sdk.service.album.tag.impl.NcNewAlbumTagReq;
import net.doge.sdk.service.tag.TagLoader;

public class NewAlbumTagReq {
    private static final class Holder {
        static final NewAlbumTagReq INSTANCE = new NewAlbumTagReq();
    }

    private NewAlbumTagReq() {
    }

    public static NewAlbumTagReq getInstance() {
        return Holder.INSTANCE;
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
