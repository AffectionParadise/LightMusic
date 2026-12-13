package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetRankInfo;
import net.doge.i18n.I18n;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;

// 仅绑定已有元数据，封面异步更新后复用相同布局
public class NetRankListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetRankInfo rankInfo = (NetRankInfo) value;
        String name = rankInfo.hasName() ? rankInfo.getName() : "";
        return new Card(bestArtwork(rankInfo.getCoverImgThumb(), rankInfo.getCoverImg()), "media.chart", name,
                rankInfo.getPlayCount(), rankInfo.getUpdateFre(),
                rankInfo.hasUpdateTime() ? String.format(I18n.getText("list.updated"), rankInfo.getUpdateTime()) : "");
    }
}
