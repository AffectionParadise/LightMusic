package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.model.NetSheetInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;

// 推荐和收藏复用同一类资源的字段映射
public class ItemRecommendListRenderer extends CoverListCellRenderer {
    private final NetPlaylistListRenderer playlistInfo = new NetPlaylistListRenderer();
    private final NetAlbumListRenderer albumInfo = new NetAlbumListRenderer();
    private final NetArtistListRenderer artistInfo = new NetArtistListRenderer();
    private final NetUserListRenderer userInfo = new NetUserListRenderer();
    private final NetRadioListRenderer radioInfo = new NetRadioListRenderer();
    private final NetRankListRenderer rankInfo = new NetRankListRenderer();
    private final NetSheetListRenderer sheetInfo = new NetSheetListRenderer();
    private final NetMvListRenderer mvInfo = new NetMvListRenderer();

    @Override
    protected Card describe(Object value) {
        if (value instanceof NetPlaylistInfo) return playlistInfo.describe(value);
        if (value instanceof NetAlbumInfo) return albumInfo.describe(value);
        if (value instanceof NetArtistInfo) return artistInfo.describe(value);
        if (value instanceof NetUserInfo) return userInfo.describe(value);
        if (value instanceof NetRadioInfo) return radioInfo.describe(value);
        if (value instanceof NetRankInfo) return rankInfo.describe(value);
        if (value instanceof NetSheetInfo) return sheetInfo.describe(value);
        if (value instanceof NetMvInfo) return mvInfo.describe(value);
        return null;
    }
}
