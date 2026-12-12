package net.doge.ui.catalog.renderer;

import net.doge.i18n.I18n;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;

// 仅绑定已有元数据，封面异步更新后复用相同布局
public class NetArtistListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetArtistInfo artistInfo = (NetArtistInfo) value;
        String name = artistInfo.hasName() ? artistInfo.getName() : "";
        String songNum = artistInfo.hasSongNum() ? artistInfo.fromME() ? artistInfo.getSongNum() + " " + I18n.getText("listStations") : artistInfo.getSongNum() + " " + I18n.getText("listTracks") : "";
        String albumNum = artistInfo.hasAlbumNum() ? artistInfo.getAlbumNum() + " " + I18n.getText("listAlbums") : "";
        String mvNum = artistInfo.hasMvNum() ? artistInfo.getMvNum() + " MV" : "";
        return new Card(bestArtwork(artistInfo.getCoverImgThumb(), artistInfo.getCoverImg()), "media.artist", name, details(songNum, albumNum), mvNum, "");
    }
}
