package net.doge.ui.catalog.renderer;

import net.doge.i18n.I18n;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;

// 仅绑定已有元数据，封面异步更新后复用相同布局
public class NetAlbumListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetAlbumInfo albumInfo = (NetAlbumInfo) value;
        String name = albumInfo.hasName() ? albumInfo.getName() : "";
        String artist = albumInfo.hasArtist() ? albumInfo.getArtist() : "";
        String songNum = albumInfo.hasSongNum() ? albumInfo.isPhoto() ? albumInfo.getSongNum() + " " + I18n.getText("listImages") : albumInfo.getSongNum() + " " + I18n.getText("listTracks") : "";
        String publishTime = albumInfo.hasPublishTime() ? albumInfo.getPublishTime() + " " + I18n.getText("listRelease") : "";
        return new Card(bestArtwork(albumInfo.getCoverImgThumb(), albumInfo.getCoverImg()), "media.album", name, artist, details(songNum, publishTime), "");
    }
}
