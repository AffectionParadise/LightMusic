package net.doge.sdk.service.music.info.impl.musicurl;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.source.NetResourceSource;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 只识别页面播放器明确标注的来源和曲目，不执行页面脚本或按歌名猜测。
public final class EmbeddedTrack {
    private static final Pattern PLAYER = Pattern.compile(
            "\\b(?:abc_splayer_music_info|musicTags)\\s*=\\s*(\\{[^{}]{1,1024}}|\\[[^\\]]{1,8192}])");
    private static final Pattern ITEM = Pattern.compile("\\{([^{}]+)}");
    private static final Pattern TYPE = Pattern.compile("[\"']?type[\"']?\\s*:\\s*[\"']([a-zA-Z]+)[\"']");
    private static final Pattern ID = Pattern.compile("(?:^|,)\\s*[\"']?(?:href|id)[\"']?\\s*:\\s*[\"']?([0-9]{1,20})[\"']?\\s*(?:,|$)");

    // 两个站点的播放器分别使用 href 和 id，帖子编号 tid 与音频编号无关。
    public static NetMusicInfo find(Document page) {
        for (Element player : page.select(".abc-splayer-player[data-type][data-href]")) {
            NetMusicInfo track = track(player.attr("data-type"), player.attr("data-href"));
            if (track != null) return track;
        }
        for (Element script : page.select("script:not([src])")) {
            Matcher player = PLAYER.matcher(script.data());
            while (player.find()) {
                Matcher item = ITEM.matcher(player.group(1));
                while (item.find()) {
                    Matcher type = TYPE.matcher(item.group(1));
                    Matcher id = ID.matcher(item.group(1));
                    if (!type.find() || !id.find()) continue;
                    NetMusicInfo track = track(type.group(1), id.group(1));
                    if (track != null) return track;
                }
            }
        }
        return null;
    }

    // 仅将有明确平台和有效曲目编号的播放器映射到已有适配器。
    public static NetMusicInfo track(String type, String id) {
        if (id == null || !id.matches("[1-9][0-9]{0,19}")) return null;
        int source;
        if ("kuwo".equalsIgnoreCase(type)) source = NetResourceSource.KW;
        else if ("netease".equalsIgnoreCase(type)) source = NetResourceSource.NC;
        else return null;

        NetMusicInfo track = new NetMusicInfo();
        track.setSource(source);
        track.setId(id);
        return track;
    }

    // 复用原始音源的音质选择，外层仍保留论坛条目的来源、封面和歌词。
    static String url(Document page, int quality) {
        NetMusicInfo track = find(page);
        if (track == null) return "";
        return track.getSource() == NetResourceSource.KW
                ? KwMusicUrlReq.getInstance().fetchMusicUrl(track, quality)
                : NcMusicUrlReq.getInstance().fetchMusicUrl(track, quality);
    }
}
