package net.doge.ui.catalog.renderer;

import net.doge.i18n.I18n;
import net.doge.catalog.model.NetUserInfo;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;
import net.doge.util.core.text.LangUtil;

// 仅绑定已有元数据，封面异步更新后复用相同布局
public class NetUserListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetUserInfo userInfo = (NetUserInfo) value;
        String name = userInfo.hasName() ? userInfo.getName() : "";
        String gender = userInfo.hasGender() ? userInfo.getGender() : "";
        boolean hasRadioCount = userInfo.hasRadioCount(), hasProgramCount = userInfo.hasProgramCount();
        String playlistCount = userInfo.hasPlaylistCount() ? userInfo.getPlaylistCount() + " " + I18n.getText("listPlaylists")
                : hasRadioCount && hasProgramCount ? details(userInfo.getRadioCount() + " " + I18n.getText("listStations"), userInfo.getProgramCount() + " " + I18n.getText("listEpisodes"))
                : hasRadioCount ? userInfo.getRadioCount() + " " + I18n.getText("listStations")
                : hasProgramCount ? userInfo.getProgramCount() + " " + I18n.getText(userInfo.fromDt() ? "listAlbums" : userInfo.fromBI() ? "listVideos" : "listEpisodes")
                : "";
        String follow = userInfo.hasFollow() ? LangUtil.formatNumber(userInfo.getFollow()) + " " + I18n.getText("listFollowing") : "";
        String fan = userInfo.hasFan() ? LangUtil.formatNumber(userInfo.getFan()) + " " + I18n.getText("listFollowers") : "";
        return new Card(bestArtwork(userInfo.getAvatarThumb(), userInfo.getAvatar()), "media.user", name, details(gender, playlistCount), details(follow, fan), "");
    }
}
