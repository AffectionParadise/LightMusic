package net.doge.sdk.service.hf;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.music.info.impl.musicurl.EmbeddedTrack;
import net.doge.sdk.service.tag.TagLoader;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

// 只依赖缩小的页面结构，站点更新、网络离线和歌曲下架均不影响回归。
public final class HfChecks {
    public static void main(String[] args) {
        listing();
        paging();
        detail();
        legacy();
        TagLoader.load(Tags.HOT_SONG);
        TagLoader.load(Tags.NEW_SONG);
        check(Tags.HOT_SONG.names(NetResourceSource.HF).contains("周下载榜"), "download chart");
        check(!Tags.NEW_SONG.names(NetResourceSource.HF).contains("站务"), "removed forum categories");
        check(Tags.NEW_SONG.names(NetResourceSource.GG).contains("华语"), "unrelated provider");
    }

    // 搜索页把封面链接、歌曲链接和独立的第三方结果放在同一列表中。
    private static void listing() {
        Document doc = parse("<a href='/singer/81'><h5>示例歌曲合集</h5></a>"
                + "<div class='alert-info'>已为您找到 2 条</div>"
                + "<li class='abc-songlist-item'><a href='music/43' class='abc-cover-box'><img src='/upload/cover.webp'></a>"
                + "<div class='subject'><a href='music/43'><span>歌</span>名</a></div>"
                + "<div class='small'><span class='text-muted'>示例</span></div></li>"
                + "<li class='abc-songlist-item' data-vendor='kuwo' data-rid='43'>"
                + "<a class='abc-cover-box'><img src='static/default-cover.svg'></a>"
                + "<div class='subject'>另一个版本</div><div class='small'>"
                + "<span class='text-muted'>乙</span><span class='text-muted'> · 专辑</span></div></li>"
                + "<li class='abc-songlist-item' data-vendor='other' data-rid='44'><div class='subject'>未知</div></li>");
        List<NetMusicInfo> songs = HfCatalog.songs(doc);
        check(songs.size() == 2 && HfCatalog.count(doc) == 2, "mixed rows");
        NetMusicInfo song = songs.get(0);
        check("43".equals(song.getId()) && "歌名".equals(song.getName()), "id and highlighted title");
        check("singer:81".equals(song.getArtistId()), "singer id");
        check((HfPages.BASE + "upload/cover.webp").equals(song.getAlbumThumbUrl()), "relative image");
        NetMusicInfo other = songs.get(1);
        check(other.getSource() == NetResourceSource.KW && "43".equals(other.getId()), "vendor identity");
        check("专辑".equals(other.getAlbumName()) && other.getAlbumThumbUrl() == null, "vendor fields");
    }

    // 跨上游页面时按偏移截取，尾页以实际行数纠正总量。
    private static void paging() {
        AtomicInteger calls = new AtomicInteger();
        CommonResult<NetMusicInfo> data = HfCatalog.page(2, 3, 2, page -> {
            calls.incrementAndGet();
            return parse("<ul class='abc-rank-list'>" + (page == 2 ? ranked(3) + ranked(4) : ranked(5)) + "</ul>"
                    + "<span class='page-item active'><a class='page-link'>" + page + "</a></span>"
                    + "<a class='page-link'>...3</a><a class='page-link'>▶</a>");
        });
        check(calls.get() == 2 && data.total == 5 && data.data.size() == 2, "last page");
        check("4".equals(data.data.get(0).getId()) && "5".equals(data.data.get(1).getId()), "page order");
        check("测试 - 4".equals(data.data.get(0).getName()) && "甲".equals(data.data.get(0).getArtist()), "rank fields");
        check(HfCatalog.lastPage(parse("<a class='page-link'>▶</a>")) == 1, "single pager link");
        check(HfCatalog.count(parse("<div class='card-threadlist'><div class='border-bottom'>"
                + "<span class='text-muted'>共 210 首</span></div></div>")) == 210, "singer total");
        check(HfCatalog.page(2, 2, 2, p -> parse("<li class='page-item active'><a class='page-link'>1</a></li>"
                + "<ul class='abc-rank-list'>" + ranked(1) + "</ul>")).data.isEmpty(), "repeated first page");
    }

    private static String ranked(int id) {
        return "<li><span class='abc-rank-badge'>1</span><a href='music/" + id + "'>测试 - " + id + " - 甲</a></li>";
    }

    // 歌词、歌手简介与下载操作必须分离，播放器编号和 HF 页面编号不能混用。
    private static void detail() {
        Document doc = parse("<div class='abc-thread-content'><div class='abc-splayer-player' data-type='kuwo'"
                + " data-tid='9' data-href='543' data-name='甲' data-artist='乙'>"
                + "<img class='abc-splayer-player__cover-img' src='cover.webp'></div>"
                + "<h5>歌词</h5><p>第一行 &amp; <b>第二行</b><br>第三行</p><h5>下载</h5><p>提示</p></div>"
                + "<a href='singer/11'><h5>乙歌曲合集</h5><p>简介</p></a>"
                + "<div class='card'><div class='card-header'>相关推荐</div><ul><li><a href='music/9'>甲 - 乙</a></li>"
                + "<li><a href='music/10'>新歌 - 乙</a></li></ul></div>");
        HfSong song = new HfSong(doc);
        check("甲".equals(song.name) && "singer:11".equals(song.artistId), "player");
        check("543".equals(EmbeddedTrack.find(doc).getId()), "origin id");
        check("第一行 & 第二行\n第三行".equals(HfSong.lyrics(doc)), "lyrics boundary");
        check(HfCatalog.related(doc, "9").size() == 1, "exclude current");
        check(HfCatalog.songs(parse("<li class='abc-songlist-item'><a href='music/1'>广告</a></li>")).isEmpty(),
                "skip invalid row");
        check(HfCatalog.page(0, 10, 22, p -> {
                    throw new AssertionError("unexpected request");
                }).data.isEmpty(),
                "invalid page");
        check(EmbeddedTrack.find(parse("<div class='abc-splayer-player' data-type='kuwo' data-tid='4'></div>")) == null,
                "missing vendor id");
        check(!HfPages.validId("../user") && !HfPages.validId("singer:81"), "invalid id");
        check(HfSong.lyrics(parse("<p>歌手简介</p>")).isEmpty(), "unrelated paragraphs");
    }

    // 旧版直链及缺少用户字段的帖子仍可读取。
    private static void legacy() {
        Document doc = parse("<script>const options={audio:[{url:'file.mp3',cover:'cover.jpg'}]};</script>"
                + "<div class='media thread tap'><div class='subject'><a href='thread-12.htm'>旧帖子</a></div></div>");
        HfSong song = new HfSong(doc);
        check("file.mp3".equals(song.url) && (HfPages.BASE + "cover.jpg").equals(song.albumThumbUrl), "legacy player");
        check("12".equals(HfCatalog.songs(doc).get(0).getId()), "legacy id");
    }

    private static Document parse(String html) {
        return Jsoup.parse(html, HfPages.BASE);
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
