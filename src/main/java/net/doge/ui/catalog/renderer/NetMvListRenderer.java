package net.doge.ui.catalog.renderer;

import net.doge.i18n.I18n;
import net.doge.catalog.model.NetMvInfo;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;
import net.doge.util.core.text.LangUtil;
import net.doge.util.media.DurationUtil;

// 仅绑定已有元数据，封面异步更新后复用相同布局
public class NetMvListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetMvInfo mvInfo = (NetMvInfo) value;
        String name = mvInfo.hasName() ? mvInfo.getName() : "";
        String artist = mvInfo.hasArtist() ? mvInfo.getArtist() : "";
        String duration = mvInfo.hasDuration() ? DurationUtil.format(mvInfo.getDuration()) : "--:--";
        String playCount = mvInfo.hasPlayCount() ? LangUtil.formatNumber(mvInfo.getPlayCount()) + " " + I18n.getText("listPlays") : "";
        String pubTime = mvInfo.hasPubTime() ? mvInfo.getPubTime() : "";
        return new Card(mvInfo.getCoverImgThumb(), "media.video", name, artist, details(duration, playCount, pubTime), "");
    }
}
