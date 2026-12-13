package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetArtistInfo;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;

// 仅绑定已有元数据，封面异步更新后复用相同布局
import static net.doge.ui.catalog.CatalogText.count;
import static net.doge.ui.catalog.CatalogText.genderIcon;

public class NetArtistListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetArtistInfo artistInfo = (NetArtistInfo) value;
        String name = artistInfo.hasName() ? artistInfo.getName() : "";
        return new Card(bestArtwork(artistInfo.getCoverImgThumb(), artistInfo.getCoverImg()), "media.artist", name,
                count(artistInfo.getSongNum(), artistInfo.fromME() ? "list.unit.stations" : "list.unit.tracks"),
                count(artistInfo.getAlbumNum(), "list.unit.albums"), count(artistInfo.getMvNum(), "list.unit.mv"))
                .withTitleIcon(genderIcon(artistInfo.getGender()));
    }
}
