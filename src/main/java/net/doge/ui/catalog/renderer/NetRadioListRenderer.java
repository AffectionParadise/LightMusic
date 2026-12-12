package net.doge.ui.catalog.renderer;

import net.doge.i18n.I18n;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;
import net.doge.util.core.text.LangUtil;

// 仅绑定已有元数据，封面异步更新后复用相同布局
public class NetRadioListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetRadioInfo radioInfo = (NetRadioInfo) value;
        String name = radioInfo.hasName() ? radioInfo.getName() : "";
        String dj = radioInfo.hasDj() ? radioInfo.getDj() : "";
        String category = radioInfo.hasCategory() ? radioInfo.getCategory() : "";
        String trackCount = radioInfo.hasTrackCount() ? radioInfo.getTrackCount() + " " + I18n.getText("listEpisodes") : "";
        String playCount = radioInfo.hasPlayCount() ? LangUtil.formatNumber(radioInfo.getPlayCount()) + " " + I18n.getText("listPlays") : "";
        return new Card(bestArtwork(radioInfo.getCoverImgThumb(), radioInfo.getCoverImg()), "media.radio", name, details(dj, category), details(trackCount, playCount), "");
    }
}
