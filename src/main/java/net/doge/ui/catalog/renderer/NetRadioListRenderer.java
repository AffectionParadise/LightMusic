package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetRadioInfo;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;

// 仅绑定已有元数据，封面异步更新后复用相同布局
import static net.doge.ui.catalog.CatalogText.count;

public class NetRadioListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetRadioInfo radioInfo = (NetRadioInfo) value;
        String name = radioInfo.hasName() ? radioInfo.getName() : "";
        return new Card(bestArtwork(radioInfo.getCoverImgThumb(), radioInfo.getCoverImg()), "media.radio", name,
                radioInfo.getPlayCount(), radioInfo.getDj(), radioInfo.getCategory(), count(radioInfo.getTrackCount(), "list.unit.episodes"));
    }
}
