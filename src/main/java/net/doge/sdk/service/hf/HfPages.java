package net.doge.sdk.service.hf;

import net.doge.infra.http.HttpRequest;
import net.doge.util.core.collection.MapUtil;
import net.doge.util.core.text.StringUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

// 新版公开页面不依赖论坛登录态。曲目编号、歌手编号和旧版用户编号属于不同命名空间。
public final class HfPages {
    public static final String BASE = "https://www.hifiti.net/";
    public static final String SINGER_PREFIX = "singer:";
    private static final String SONG_DETAIL_HF_API = BASE + "music/";
    private static final Pattern ID = Pattern.compile("[1-9][0-9]{0,18}");
    private static final Map<String, Snapshot> DETAILS = Collections.synchronizedMap(MapUtil.lruCache(32));
    private static final long LIFETIME = TimeUnit.MINUTES.toNanos(2);

    // 路径参数只接受站点使用的正整数编号。
    public static boolean validId(String id) {
        return id != null && ID.matcher(id).matches();
    }

    // 失败响应和空正文不参与页面解析。
    public static Document get(HttpRequest request) {
        String body = request.executeAsStrIfSuccessful();
        return Jsoup.parse(body == null ? "" : body, BASE);
    }

    // 详情、歌词、评论和播放地址共用短期页面快照，不缓存时效性音频地址。
    public static Document detail(String id) {
        if (!validId(id)) return Jsoup.parse("", BASE);
        Snapshot cached = DETAILS.get(id);
        if (cached != null && System.nanoTime() - cached.created < LIFETIME)
            return Jsoup.parse(cached.html, BASE);
        String body = HttpRequest.get(SONG_DETAIL_HF_API).pathSegment(id)
                .executeAsStrIfSuccessful();
        if (StringUtil.isEmpty(body)) return Jsoup.parse("", BASE);
        Document page = Jsoup.parse(body, BASE);
        if (page.selectFirst(".abc-splayer-player, .abc-thread-content") != null)
            DETAILS.put(id, new Snapshot(body));
        return page;
    }

    // 每个调用方单独解析 DOM，避免跨线程共享可变节点。
    private static final class Snapshot {
        final String html;
        final long created = System.nanoTime();

        Snapshot(String html) {
            this.html = html;
        }
    }
}
