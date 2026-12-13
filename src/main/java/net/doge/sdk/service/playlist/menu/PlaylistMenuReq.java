package net.doge.sdk.service.playlist.menu;

import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.service.playlist.menu.impl.NcPlaylistMenuReq;

public class PlaylistMenuReq {
    private static final class Holder {
        static final PlaylistMenuReq INSTANCE = new PlaylistMenuReq();
    }

    private PlaylistMenuReq() {
    }

    public static PlaylistMenuReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 获取相关歌单（通过歌单）
     *
     * @return
     */
    public CommonResult<NetPlaylistInfo> getSimilarPlaylists(NetPlaylistInfo netPlaylistInfo) {
        int source = netPlaylistInfo.getSource();
        switch (source) {
            case NetResourceSource.NC:
                return NcPlaylistMenuReq.getInstance().getSimilarPlaylists(netPlaylistInfo);
            default:
                return CommonResult.create();
        }
    }

    /**
     * 获取歌单收藏者
     *
     * @return
     */
    public CommonResult<NetUserInfo> getPlaylistSubscribers(NetPlaylistInfo playlistInfo, int page, int limit) {
        int source = playlistInfo.getSource();
        switch (source) {
            case NetResourceSource.NC:
                return NcPlaylistMenuReq.getInstance().getPlaylistSubscribers(playlistInfo, page, limit);
            default:
                return CommonResult.create();
        }
    }
}
