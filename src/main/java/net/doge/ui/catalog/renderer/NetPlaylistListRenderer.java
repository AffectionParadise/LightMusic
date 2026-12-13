package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;

// 仅绑定已有元数据，封面异步更新后复用相同布局
import static net.doge.ui.catalog.CatalogText.count;

public class NetPlaylistListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetPlaylistInfo playlistInfo = (NetPlaylistInfo) value;
        String name = playlistInfo.hasName() ? playlistInfo.getName() : "";
        return new Card(bestArtwork(playlistInfo.getCoverImgThumb(), playlistInfo.getCoverImg()), "media.playlist", name,
                playlistInfo.getPlayCount(), playlistInfo.getCreator(), count(playlistInfo.getTrackCount(), "list.unit.tracks"));
    }
}
