package net.doge.ui.catalog.renderer;

import net.doge.i18n.I18n;
import net.doge.catalog.model.NetRankInfo;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;
import net.doge.util.core.text.LangUtil;

// 仅绑定已有元数据，封面异步更新后复用相同布局
public class NetRankListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetRankInfo rankInfo = (NetRankInfo) value;
        String name = rankInfo.hasName() ? rankInfo.getName() : "";
        String playCount = rankInfo.hasPlayCount() ? LangUtil.formatNumber(rankInfo.getPlayCount()) + " " + I18n.getText("listPlays") : "";
        String updateFre = rankInfo.hasUpdateFre() ? rankInfo.getUpdateFre() : "";
        String updateTime = rankInfo.hasUpdateTime() ? rankInfo.getUpdateTime() + " " + I18n.getText("listUpdated") : "";
        return new Card(bestArtwork(rankInfo.getCoverImgThumb(), rankInfo.getCoverImg()), "media.chart", name, updateFre, playCount, updateTime);
    }
}
