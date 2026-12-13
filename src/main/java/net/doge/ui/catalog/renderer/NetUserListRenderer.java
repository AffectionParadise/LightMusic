package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetUserInfo;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;

// 仅绑定已有元数据，封面异步更新后复用相同布局
import static net.doge.ui.catalog.CatalogText.count;
import static net.doge.ui.catalog.CatalogText.genderIcon;

public class NetUserListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetUserInfo userInfo = (NetUserInfo) value;
        String name = userInfo.hasName() ? userInfo.getName() : "";
        return new Card(bestArtwork(userInfo.getAvatarThumb(), userInfo.getAvatar()), "media.user", name,
                count(userInfo.getPlaylistCount(), "list.unit.playlists"), count(userInfo.getRadioCount(), "list.unit.stations"),
                count(userInfo.getProgramCount(), userInfo.fromDt() ? "list.unit.albums" : userInfo.fromBI() ? "list.unit.videos" : "list.unit.episodes"),
                count(userInfo.getFollow(), "list.unit.following"), count(userInfo.getFan(), "list.unit.followers"))
                .withTitleIcon(genderIcon(userInfo.getGender()));
    }
}
