package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetMvInfo;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;
import net.doge.util.media.DurationUtil;

// 仅绑定已有元数据，封面异步更新后复用相同布局
public class NetMvListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetMvInfo mvInfo = (NetMvInfo) value;
        String name = mvInfo.hasName() ? mvInfo.getName() : "";
        String duration = mvInfo.hasDuration() && mvInfo.getDuration() > 0 ? DurationUtil.format(mvInfo.getDuration()) : "";
        return new Card(mvInfo.getCoverImgThumb(), "media.video", name, mvInfo.getPlayCount(),
                mvInfo.getArtist(), duration, mvInfo.getPubTime());
    }
}
