package net.doge.sdk.service.artist.tag;

import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.tag.TagLoader;
import net.doge.sdk.service.artist.tag.impl.KgArtistTagReq;
import net.doge.sdk.service.artist.tag.impl.NcArtistTagReq;
import net.doge.sdk.service.artist.tag.impl.QqArtistTagReq;

public class ArtistTagReq {
    private static final class Holder {
        static final ArtistTagReq INSTANCE = new ArtistTagReq();
    }

    private ArtistTagReq() {
    }

    public static ArtistTagReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 加载歌手标签
     *
     * @return
     */
    public void initArtistTag() {
        TagLoader.load(Tags.ARTIST,
                NcArtistTagReq.getInstance()::initStyleArtistTag,
                KgArtistTagReq.getInstance()::initIpTag,
                QqArtistTagReq.getInstance()::initArtistTag);
    }
}
