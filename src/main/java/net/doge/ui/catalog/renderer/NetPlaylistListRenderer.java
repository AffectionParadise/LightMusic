package net.doge.ui.catalog.renderer;

import net.doge.i18n.I18n;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;
import net.doge.util.core.text.LangUtil;

// 仅绑定已有元数据，封面异步更新后复用相同布局
public class NetPlaylistListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetPlaylistInfo playlistInfo = (NetPlaylistInfo) value;
        String name = playlistInfo.hasName() ? playlistInfo.getName() : "";
        String creator = playlistInfo.hasCreator() ? playlistInfo.getCreator() : "";
        String playCount = playlistInfo.hasPlayCount() ? LangUtil.formatNumber(playlistInfo.getPlayCount()) + " " + I18n.getText("listPlays") : "";
        String trackCount = playlistInfo.hasTrackCount() ? playlistInfo.getTrackCount() + " " + I18n.getText("listTracks") : "";
        return new Card(bestArtwork(playlistInfo.getCoverImgThumb(), playlistInfo.getCoverImg()), "media.playlist", name, creator, details(trackCount, playCount), "");
    }
}
