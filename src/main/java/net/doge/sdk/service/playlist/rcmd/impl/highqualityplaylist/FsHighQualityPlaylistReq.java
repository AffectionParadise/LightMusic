package net.doge.sdk.service.playlist.rcmd.impl.highqualityplaylist;

import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FsHighQualityPlaylistReq {
    private static final class Holder {
        static final FsHighQualityPlaylistReq INSTANCE = new FsHighQualityPlaylistReq();
    }

    private FsHighQualityPlaylistReq() {
    }

    public static FsHighQualityPlaylistReq getInstance() {
        return Holder.INSTANCE;
    }

    // 分类歌单(最热) API (5sing)
    private final String HOT_PLAYLIST_FS_API = "http://5sing.kugou.com/gd/gdList";

    /**
     * 分类歌单(最热)
     */
    public CommonResult<NetPlaylistInfo> getHotPlaylists(String tag, int page, int limit) {
        List<NetPlaylistInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.HOT_PLAYLIST.find(tag);

        String param = entry.value(TagModule.HOT_PLAYLIST_FS);
        if (StringUtil.notEmpty(param)) {
            Map<String, Object> params = new HashMap<>();
            params.put("tagName", param.trim());
            params.put("page", page);
            params.put("type", 0);
            String playlistInfoBody = HttpRequest.get(HOT_PLAYLIST_FS_API)
                    .queryParams(params)
                    .executeAsStr();
            Document doc = Jsoup.parse(playlistInfoBody);
            Elements as = doc.select("span.pagecon a");
            if (as.isEmpty()) t = limit;
            else t = Integer.parseInt(as.last().text()) * limit;
            Elements playlistArray = doc.select("li.item dl");
            for (int i = 0, len = playlistArray.size(); i < len; i++) {
                Element elem = playlistArray.get(i);
                Elements a = elem.select(".jx_name.ellipsis a");
                Elements author = elem.select(".author a");
                Elements img = elem.select(".imgbox img");
                Elements lc = elem.select(".lcount");

                String playlistId = RegexUtil.getGroup1("dj/(.*?)\\.html", a.attr("href"));
                String playlistName = a.text();
                String creator = author.text();
                String creatorId = RegexUtil.getGroup1("/(\\d+)/dj", a.attr("href"));
                Long playCount = Long.parseLong(lc.text());
                String coverImgThumbUrl = img.attr("src");

                NetPlaylistInfo playlistInfo = new NetPlaylistInfo();
                playlistInfo.setSource(NetResourceSource.FS);
                playlistInfo.setId(playlistId);
                playlistInfo.setName(playlistName);
                playlistInfo.setCreator(creator);
                playlistInfo.setCreatorId(creatorId);
                playlistInfo.setPlayCount(playCount);
                playlistInfo.setCoverImgThumbUrl(coverImgThumbUrl);
                SdkTasks.loadImage(playlistInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgThumbUrl);
                    playlistInfo.setCoverImgThumb(coverImgThumb);
                });

                r.add(playlistInfo);
            }
        }
        return new CommonResult<>(r, t);
    }
}
