package net.doge.sdk.service.music;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.util.core.text.RegexUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.*;
import java.util.regex.Pattern;

// 咕咕咕音乐的搜索、论坛、榜单和用户主题共用同一种帖子结构。
public final class GgPage {
    public static final String ROOT = "https://www.gggmusic.com/";
    private static final String DETAIL_API = ROOT + "thread-%s.htm";
    private static final Pattern FORMAT = Pattern.compile("(?i)(?:\\s*\\[(?:FLAC|MP3|WAV|APE|AAC|M4A)[^]]*])+$");
    private static final Pattern BRACKETS = Pattern.compile("^(.+?)《(.+?)》$");

    // 使用页面地址解析相对链接，忽略没有有效编号的帖子。
    public static Document detail(String id) {
        if (id == null || !id.matches("[0-9]+")) return Jsoup.parse("", ROOT);
        String url = String.format(DETAIL_API, id);
        String body = HttpRequest.get(url)
                .executeAsStr();
        return Jsoup.parse(body, url);
    }

    // 页码栏最后一项可能是箭头、省略号或唯一的页码。
    public static int pages(Document doc) {
        int last = 1;
        for (Element link : doc.select(".page-link")) {
            String number = RegexUtil.getGroup1("(\\d{1,7})", link.text());
            if (number != null && !number.isEmpty()) last = Math.max(last, Integer.parseInt(number));
        }
        return last;
    }

    // 列表按实际标题提取歌曲，发布者、回复者和浏览次数不属于歌手信息。
    public static CommonResult<NetMusicInfo> songs(Document doc, int page, int limit) {
        if (page < 1 || limit < 1) return CommonResult.create();
        List<NetMusicInfo> songs = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        List<Element> links = new ArrayList<>();
        Set<String> artists = new HashSet<>();
        for (Element row : doc.select("li.thread, .media.thread.tap")) {
            Element link = row.selectFirst(".style3_subject a[href*=thread-], .subject a[href*=thread-]");
            if (link == null) link = row.selectFirst("a[href*=thread-]:not([href*=#])");
            if (link == null) continue;
            links.add(link);
            var title = BRACKETS.matcher(cleanTitle(link.text()));
            if (title.matches()) artists.add(title.group(1).trim());
        }
        for (Element link : links) {
            NetMusicInfo song = song(threadId(link), link.text(), artists);
            if (song != null && seen.add(song.getId())) songs.add(song);
        }
        int pages = pages(doc);
        if (pages > 1) return new CommonResult<>(songs, (int) Math.min(Integer.MAX_VALUE, (long) pages * limit));
        // 搜索和榜单一次返回整页，不能用第二页的空响应覆盖总数。
        int total = songs.size();
        int start = (int) Math.min(total, (page - 1L) * limit);
        int end = start + Math.min(limit, total - start);
        return new CommonResult<>(new ArrayList<>(songs.subList(start, end)), total);
    }

    // 兼容“歌手《曲名》[格式]”和旧版“歌手 - 曲名”，保留版本及括号内副标题。
    public static NetMusicInfo song(Element link) {
        return link == null ? null : song(threadId(link), link.text(), Set.of());
    }

    private static String threadId(Element link) {
        return RegexUtil.getGroup1("(?:^|/)thread-(\\d+)(?:-\\d+)?\\.htm", link.attr("href"));
    }

    private static String cleanTitle(String headline) {
        return FORMAT.matcher(headline.trim()).replaceFirst("").trim();
    }

    // 旧版播放器只有通用站名，详情页使用帖子标题和歌手标签。
    public static NetMusicInfo headline(Document doc, String id) {
        Set<String> artists = new HashSet<>(doc.select(".thread-tags a[rel=tag]").eachText());
        return song(id, doc.select("h1.break-all").text(), artists);
    }

    // 少量标题按“曲名 - 歌手”发布，仅在同页有明确歌手标注时交换字段。
    private static NetMusicInfo song(String id, String headline, Set<String> artists) {
        String name = cleanTitle(headline);
        if (id == null || id.isBlank() || name.isEmpty()) return null;
        String artist = "";
        var title = BRACKETS.matcher(name);
        if (title.matches()) {
            artist = title.group(1).trim();
            name = title.group(2).trim();
        } else {
            int separator = name.indexOf(" - ");
            if (separator > 0) {
                String left = name.substring(0, separator).trim();
                String right = name.substring(separator + 3).trim();
                boolean reversed = artists.contains(right) && !artists.contains(left);
                artist = reversed ? right : left;
                name = reversed ? left : right;
            }
        }

        NetMusicInfo song = new NetMusicInfo();
        song.setSource(NetResourceSource.GG);
        song.setId(id);
        song.setName(name);
        song.setArtist(artist);
        return song;
    }

    // 只读取首帖的歌词段落，保留时间戳和换行，不带入附件、回复及下载说明。
    public static String lyrics(Document doc) {
        Element body = doc.selectFirst(".message[isfirst=1], .message.break-all:not(.mt-1)");
        if (body == null) return "";
        StringBuilder lyrics = new StringBuilder();
        boolean marked = !body.select("h5:contains(歌词), h4:contains(歌词)").isEmpty();
        boolean reading = !marked;
        for (Element block : body.select("h4,h5,p,pre")) {
            if (block.tagName().startsWith("h")) {
                if (reading && !lyrics.isEmpty()) break;
                reading = block.text().contains("歌词");
                continue;
            }
            if (!reading || block.hasClass("thread-tags") || !block.select("a,iframe,script,button").isEmpty()) continue;
            String text = block.wholeText().strip();
            if (!text.isEmpty()) lyrics.append(text).append('\n');
        }
        return lyrics.toString();
    }
}
