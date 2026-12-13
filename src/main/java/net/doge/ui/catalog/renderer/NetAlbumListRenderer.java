package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetAlbumInfo;
import net.doge.i18n.I18n;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;

import static net.doge.ui.catalog.CatalogText.count;

// 仅绑定已有元数据，封面异步更新后复用相同布局

public class NetAlbumListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetAlbumInfo albumInfo = (NetAlbumInfo) value;
        String name = albumInfo.hasName() ? albumInfo.getName() : "";
        return new Card(bestArtwork(albumInfo.getCoverImgThumb(), albumInfo.getCoverImg()), "media.album", name,
                albumInfo.getArtist(), count(albumInfo.getSongNum(), albumInfo.isPhoto() ? "list.unit.images" : "list.unit.tracks"),
                albumInfo.hasPublishTime() ? String.format(I18n.getText("list.released"), albumInfo.getPublishTime()) : "");
    }
}
