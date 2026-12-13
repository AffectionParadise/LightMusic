package net.doge.sdk.service.hf;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.service.music.info.impl.musicurl.EmbeddedTrack;
import net.doge.sdk.util.TrackCover;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 搜索、最新音乐、歌手合集和下载榜共享实体解析与分页规则。
public final class HfCatalog {
    public static final int RANKS_PER_PAGE = 20;
    private static final Pattern SONG = Pattern.compile("^(?:music/|thread-)([1-9]\\d{0,18})(?:\\.htm)?/?$");
    private static final Pattern SINGER = Pattern.compile("^singer/([1-9]\\d{0,18})/?$");
    private static final Pattern COUNT = Pattern.compile("(?:找到|共|主题数[：:])\\s*([0-9,]+)");
    private static final Pattern NUMBER = Pattern.compile("^(?:\\.{3}|…)?(\\d{1,7})$");

    // 将调用方的页码与每页数量换算为站点的固定页，支持跨页和不足一页的尾页。
    public static CommonResult<NetMusicInfo> page(int page, int limit, int size, IntFunction<Document> load) {
        if (page < 1 || limit < 1 || size < 1) return CommonResult.create();
        long offset = (long) (page - 1) * limit;
        if (offset >= Integer.MAX_VALUE) return CommonResult.create();
        int first = (int) (offset / size) + 1;
        int skip = (int) (offset % size);
        List<NetMusicInfo> result = new ArrayList<>();
        int total = 0;
        for (int number = first; !Thread.currentThread().isInterrupted(); number++) {
            Document doc = load.apply(number);
            int active = number(doc.select(".page-item.active .page-link").text());
            if (active > 0 && active != number) break;
            List<NetMusicInfo> songs = songs(doc);
            if (songs.isEmpty()) break;
            int last = lastPage(doc);
            int count = count(doc);
            if (count > 0) total = count;
            else if (last > number) total = (int) Math.min(Integer.MAX_VALUE, (long) last * size);
            else total = (int) Math.min(Integer.MAX_VALUE, (long) (number - 1) * size + songs.size());
            int end = Math.min(songs.size(), skip + Math.min(size, limit - result.size()));
            if (skip < end) result.addAll(songs.subList(skip, end));
            if (result.size() == limit || number >= last || (long) number * size >= total) break;
            skip = 0;
        }
        return new CommonResult<>(result, total);
    }

    // 搜索结果和歌手页有精确总数，优先于页码估算。
    public static int count(Document doc) {
        String summary = doc.select(".alert-info, .card-threadlist .border-bottom .text-muted, .col-4.col-sm-5").text();
        Matcher match = COUNT.matcher(summary);
        return match.find() ? number(match.group(1).replace(",", "")) : 0;
    }

    // 站点有些两位数页码的链接缺少斜线，取可见数字并排除翻页箭头。
    public static int lastPage(Document doc) {
        int last = 1;
        for (Element link : doc.select(".page-link")) last = Math.max(last, number(link.text()));
        return last;
    }

    // 页码和数量只接受限定范围内的整数。
    private static int number(String text) {
        Matcher match = NUMBER.matcher(text);
        return match.find() ? Integer.parseInt(match.group(1)) : 0;
    }

    // 同一首歌的封面和标题均有链接，只解析标题，忽略置顶公告和无编号条目。
    public static List<NetMusicInfo> songs(Document doc) {
        Map<String, NetMusicInfo> songs = new LinkedHashMap<>();
        Map<String, String> singers = singers(doc);
        for (Element row : doc.select("li.abc-songlist-item, .media.thread.tap, .abc-rank-list li")) {
            Element link = row.selectFirst(".subject a[href], .abc-rank-badge + a[href]");
            NetMusicInfo song = link == null ? external(row) : song(link, row, singers);
            if (song != null) songs.putIfAbsent(song.getSource() + ":" + song.getId(), song);
        }
        return new ArrayList<>(songs.values());
    }

    // 搜索尾页还会返回没有 HF 详情页的外部曲目，保留真实来源以便播放、收藏和查看评论。
    private static NetMusicInfo external(Element row) {
        String type = row.attr("data-vendor");
        String id = row.attr("data-rid");
        String name = row.select(".subject").text();
        if (name.isEmpty()) return null;
        Elements labels = row.select(".small .text-muted");
        String artist = labels.isEmpty() ? "" : labels.first().text();
        String albumName = labels.size() > 1 ? labels.get(1).text().replaceFirst("^·\\s*", "") : "";
        String albumThumbUrl = cover(row.selectFirst(".abc-cover-box img"));

        NetMusicInfo musicInfo = EmbeddedTrack.track(type, id);
        if (musicInfo == null) return null;
        musicInfo.setName(name);
        musicInfo.setArtist(artist);
        musicInfo.setAlbumName(albumName);
        musicInfo.setAlbumThumbUrl(albumThumbUrl);
        return musicInfo;
    }

    // 只读相关推荐卡片，面包屑中的当前曲目不能作为相似歌曲返回。
    public static List<NetMusicInfo> related(Document doc, String current) {
        Map<String, NetMusicInfo> songs = new LinkedHashMap<>();
        Map<String, String> singers = singers(doc);
        for (Element link : doc.select(".relate_post a[href], .card:has(> .card-header:contains(相关推荐)) li a[href]")) {
            NetMusicInfo song = song(link, null, singers);
            if (song != null && !current.equals(song.getId())) songs.putIfAbsent(song.getId(), song);
        }
        return new ArrayList<>(songs.values());
    }

    // 榜单及推荐链接将歌名和歌手放在同一行，普通列表则有独立的歌手字段。
    private static NetMusicInfo song(Element link, Element row, Map<String, String> singers) {
        Matcher match = SONG.matcher(path(link));
        if (!match.matches() || link.text().isEmpty()) return null;
        String id = match.group(1);
        String name = link.text();
        String artist = "";
        String artistId = null;
        String albumThumbUrl = null;
        if (row == null || row.selectFirst(".abc-rank-badge") != null) {
            int split = name.lastIndexOf(" - ");
            if (split > 0) {
                artist = name.substring(split + 3).trim();
                name = name.substring(0, split).trim();
            }
        } else {
            Element credit = row.selectFirst(".small .text-muted, .haya-post-info-username .username");
            if (credit != null) {
                artist = credit.text();
                if (HfPages.validId(credit.attr("uid"))) artistId = credit.attr("uid");
            }
            albumThumbUrl = cover(row.selectFirst(".abc-cover-box img, img.abc-album-cover"));
        }
        if (artistId == null) artistId = singers.get(artist);

        NetMusicInfo musicInfo = new NetMusicInfo();
        musicInfo.setSource(NetResourceSource.HF);
        musicInfo.setId(id);
        musicInfo.setName(name);
        musicInfo.setArtist(artist);
        musicInfo.setArtistId(artistId);
        musicInfo.setAlbumThumbUrl(albumThumbUrl);
        return musicInfo;
    }

    // 所有链接仅提取站内路径和编号，后续请求仍由固定的 API 地址构造。
    private static String path(Element link) {
        String href = link.attr("href").trim();
        if (href.startsWith(HfPages.BASE)) href = href.substring(HfPages.BASE.length());
        return href.replaceFirst("^/", "").split("[?#]", 2)[0];
    }

    // 只有歌手卡片与署名一致时才绑定合集编号，避免给同页其他歌手误配。
    public static Map<String, String> singers(Document doc) {
        Map<String, String> singers = new LinkedHashMap<>();
        for (Element link : doc.select("a[href]:has(h5)")) {
            Matcher match = SINGER.matcher(path(link));
            if (!match.matches()) continue;
            String name = singerName(link.select("h5").text());
            if (!name.isEmpty()) singers.put(name, HfPages.SINGER_PREFIX + match.group(1));
        }
        return singers;
    }

    // 去掉歌手卡片统一追加的合集后缀。
    public static String singerName(String title) {
        return title.replaceFirst("歌曲合集$", "").trim();
    }

    // 站点缺图时返回通用 SVG，交给客户端使用本地默认封面。
    public static String cover(Element image) {
        if (image == null) return null;
        String url = image.absUrl("src");
        if (url.isEmpty() || url.contains("default-cover.svg")) return null;
        return TrackCover.url(url);
    }
}
