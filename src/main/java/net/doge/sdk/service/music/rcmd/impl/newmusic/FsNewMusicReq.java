package net.doge.sdk.service.music.rcmd.impl.newmusic;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.text.StringUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FsNewMusicReq {
    private static final class Holder {
        static final FsNewMusicReq INSTANCE = new FsNewMusicReq();
    }

    private FsNewMusicReq() {
    }

    public static FsNewMusicReq getInstance() {
        return Holder.INSTANCE;
    }

    // 最新上传(原唱) API (5sing)
    private final String LATEST_YC_MUSIC_FS_API = "https://5sing.kugou.com/yc/list";
    // 网站推荐(原唱) API (5sing)
    private final String WEBSITE_REC_YC_MUSIC_FS_API = "https://5sing.kugou.com/yc/list";
    // 候选推荐(原唱) API (5sing)
    private final String CANDI_REC_YC_MUSIC_FS_API = "https://5sing.kugou.com/yc/list";
    // 最新上传(翻唱) API (5sing)
    private final String LATEST_FC_MUSIC_FS_API = "https://5sing.kugou.com/fc/list";
    // 网站推荐(翻唱) API (5sing)
    private final String WEBSITE_REC_FC_MUSIC_FS_API = "https://5sing.kugou.com/fc/list";
    // 候选推荐(翻唱) API (5sing)
    private final String CANDI_REC_FC_MUSIC_FS_API = "https://5sing.kugou.com/fc/list";
    // 所有伴奏(伴奏) API (5sing)
    private final String ALL_BZ_MUSIC_FS_API = "http://5sing.kugou.com/bz/bzsong/more_%s.shtml";

    /**
     * 最新上传(原唱)
     */
    public CommonResult<NetMusicInfo> getLatestYcSong(String tag, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.NEW_SONG.find(tag);

        String param = entry.value(TagModule.RECOMMEND_NEW_SONG_FS);
        if (StringUtil.notEmpty(param)) {
            String[] sp = param.split(" ", -1);
            Map<String, Object> params = new HashMap<>();
            params.put("t", -1);
            params.put("s", sp[0]);
            params.put("l", sp[1]);
            params.put("p", page);
            String musicInfoBody = HttpRequest.get(LATEST_YC_MUSIC_FS_API)
                    .queryParams(params)
                    .executeAsStr();
            Document doc = Jsoup.parse(musicInfoBody);
            Elements songs = doc.select(".lists dl dd.l_info");
            Elements em = doc.select(".page_num em");
            t = Integer.parseInt(em.text()) * limit;
            for (int i = 0, len = songs.size(); i < len; i++) {
                Element song = songs.get(i);
                Elements a = song.select("h3 a");
                Elements pa = song.select("p.m_z a");

                String songId = RegexUtil.getGroup1("/(.*?/.*?).html", a.attr("href")).replaceFirst("/", "_");
                String songName = a.text();
                String artist = RegexUtil.getGroup1("音乐人：(.*)", pa.text());
                String artistId = RegexUtil.getGroup1("http://5sing.kugou.com/(\\d+)", pa.attr("href"));
                String albumThumbUrl = TrackCover.url(song.parent().select("dt img").attr("src"));

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.FS);
                musicInfo.setId(songId);
                musicInfo.setName(songName);
                musicInfo.setArtist(artist);
                musicInfo.setArtistId(artistId);
                musicInfo.setAlbumThumbUrl(albumThumbUrl);

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 网站推荐(原唱)
     */
    public CommonResult<NetMusicInfo> getWebsiteRecYcSong(String tag, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.NEW_SONG.find(tag);

        String param = entry.value(TagModule.RECOMMEND_NEW_SONG_FS);
        if (StringUtil.notEmpty(param)) {
            String[] sp = param.split(" ", -1);
            Map<String, Object> params = new HashMap<>();
            params.put("t", 1);
            params.put("s", sp[0]);
            params.put("l", sp[1]);
            params.put("p", page);
            String musicInfoBody = HttpRequest.get(WEBSITE_REC_YC_MUSIC_FS_API)
                    .queryParams(params)
                    .executeAsStr();
            Document doc = Jsoup.parse(musicInfoBody);
            Elements songs = doc.select(".lists dl dd.l_info");
            Elements em = doc.select(".page_num em");
            t = Integer.parseInt(em.text()) * limit;
            for (int i = 0, len = songs.size(); i < len; i++) {
                Element song = songs.get(i);
                Elements a = song.select("h3 a");
                Elements pa = song.select("p.m_z a");

                String songId = RegexUtil.getGroup1("/(.*?/.*?).html", a.attr("href")).replaceFirst("/", "_");
                String songName = a.text();
                String artist = RegexUtil.getGroup1("音乐人：(.*)", pa.text());
                String artistId = RegexUtil.getGroup1("http://5sing.kugou.com/(\\d+)", pa.attr("href"));
                String albumThumbUrl = TrackCover.url(song.parent().select("dt img").attr("src"));

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.FS);
                musicInfo.setId(songId);
                musicInfo.setName(songName);
                musicInfo.setArtist(artist);
                musicInfo.setArtistId(artistId);
                musicInfo.setAlbumThumbUrl(albumThumbUrl);

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 候选推荐(原唱)
     */
    public CommonResult<NetMusicInfo> getCandiRecYcSong(String tag, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.NEW_SONG.find(tag);

        String param = entry.value(TagModule.RECOMMEND_NEW_SONG_FS);
        if (StringUtil.notEmpty(param)) {
            String[] sp = param.split(" ", -1);
            Map<String, Object> params = new HashMap<>();
            params.put("t", 2);
            params.put("s", sp[0]);
            params.put("l", sp[1]);
            params.put("p", page);
            String musicInfoBody = HttpRequest.get(CANDI_REC_YC_MUSIC_FS_API)
                    .queryParams(params)
                    .executeAsStr();
            Document doc = Jsoup.parse(musicInfoBody);
            Elements songs = doc.select(".lists dl dd.l_info");
            Elements em = doc.select(".page_num em");
            t = Integer.parseInt(em.text()) * limit;
            for (int i = 0, len = songs.size(); i < len; i++) {
                Element song = songs.get(i);
                Elements a = song.select("h3 a");
                Elements pa = song.select("p.m_z a");

                String songId = RegexUtil.getGroup1("/(.*?/.*?).html", a.attr("href")).replaceFirst("/", "_");
                String songName = a.text();
                String artist = RegexUtil.getGroup1("音乐人：(.*)", pa.text());
                String artistId = RegexUtil.getGroup1("http://5sing.kugou.com/(\\d+)", pa.attr("href"));
                String albumThumbUrl = TrackCover.url(song.parent().select("dt img").attr("src"));

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.FS);
                musicInfo.setId(songId);
                musicInfo.setName(songName);
                musicInfo.setArtist(artist);
                musicInfo.setArtistId(artistId);
                musicInfo.setAlbumThumbUrl(albumThumbUrl);

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 最新上传(翻唱)
     */
    public CommonResult<NetMusicInfo> getLatestFcSong(String tag, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.NEW_SONG.find(tag);

        String param = entry.value(TagModule.RECOMMEND_NEW_SONG_FS);
        if (StringUtil.notEmpty(param)) {
            String[] sp = param.split(" ", -1);
            Map<String, Object> params = new HashMap<>();
            params.put("t", -1);
            params.put("s", sp[0]);
            params.put("l", sp[1]);
            params.put("p", page);
            String musicInfoBody = HttpRequest.get(LATEST_FC_MUSIC_FS_API)
                    .queryParams(params)
                    .executeAsStr();
            Document doc = Jsoup.parse(musicInfoBody);
            Elements songs = doc.select(".lists dl dd.l_info");
            Elements em = doc.select(".page_num em");
            t = Integer.parseInt(em.text()) * limit;
            for (int i = 0, len = songs.size(); i < len; i++) {
                Element song = songs.get(i);
                Elements a = song.select("h3 a");
                Elements pa = song.select("p.m_z a");

                String songId = RegexUtil.getGroup1("/(.*?/.*?).html", a.attr("href")).replaceFirst("/", "_");
                String songName = a.text();
                String artist = RegexUtil.getGroup1("音乐人：(.*)", pa.text());
                String artistId = RegexUtil.getGroup1("http://5sing.kugou.com/(\\d+)", pa.attr("href"));
                String albumThumbUrl = TrackCover.url(song.parent().select("dt img").attr("src"));

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.FS);
                musicInfo.setId(songId);
                musicInfo.setName(songName);
                musicInfo.setArtist(artist);
                musicInfo.setArtistId(artistId);
                musicInfo.setAlbumThumbUrl(albumThumbUrl);

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 网站推荐(翻唱)
     */
    public CommonResult<NetMusicInfo> getWebsiteRecFcSong(String tag, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.NEW_SONG.find(tag);

        String param = entry.value(TagModule.RECOMMEND_NEW_SONG_FS);
        if (StringUtil.notEmpty(param)) {
            String[] sp = param.split(" ", -1);
            Map<String, Object> params = new HashMap<>();
            params.put("t", 1);
            params.put("s", sp[0]);
            params.put("l", sp[1]);
            params.put("p", page);
            String musicInfoBody = HttpRequest.get(WEBSITE_REC_FC_MUSIC_FS_API)
                    .queryParams(params)
                    .executeAsStr();
            Document doc = Jsoup.parse(musicInfoBody);
            Elements songs = doc.select(".lists dl dd.l_info");
            Elements em = doc.select(".page_num em");
            t = Integer.parseInt(em.text()) * limit;
            for (int i = 0, len = songs.size(); i < len; i++) {
                Element song = songs.get(i);
                Elements a = song.select("h3 a");
                Elements pa = song.select("p.m_z a");

                String songId = RegexUtil.getGroup1("/(.*?/.*?).html", a.attr("href")).replaceFirst("/", "_");
                String songName = a.text();
                String artist = RegexUtil.getGroup1("音乐人：(.*)", pa.text());
                String artistId = RegexUtil.getGroup1("http://5sing.kugou.com/(\\d+)", pa.attr("href"));
                String albumThumbUrl = TrackCover.url(song.parent().select("dt img").attr("src"));

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.FS);
                musicInfo.setId(songId);
                musicInfo.setName(songName);
                musicInfo.setArtist(artist);
                musicInfo.setArtistId(artistId);
                musicInfo.setAlbumThumbUrl(albumThumbUrl);

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 候选推荐(翻唱)
     */
    public CommonResult<NetMusicInfo> getCandiRecFcSong(String tag, int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t = 0;
        TagTable.Entry entry = Tags.NEW_SONG.find(tag);

        String param = entry.value(TagModule.RECOMMEND_NEW_SONG_FS);
        if (StringUtil.notEmpty(param)) {
            String[] sp = param.split(" ", -1);
            Map<String, Object> params = new HashMap<>();
            params.put("t", 2);
            params.put("s", sp[0]);
            params.put("l", sp[1]);
            params.put("p", page);
            String musicInfoBody = HttpRequest.get(CANDI_REC_FC_MUSIC_FS_API)
                    .queryParams(params)
                    .executeAsStr();
            Document doc = Jsoup.parse(musicInfoBody);
            Elements songs = doc.select(".lists dl dd.l_info");
            Elements em = doc.select(".page_num em");
            t = Integer.parseInt(em.text()) * limit;
            for (int i = 0, len = songs.size(); i < len; i++) {
                Element song = songs.get(i);
                Elements a = song.select("h3 a");
                Elements pa = song.select("p.m_z a");

                String songId = RegexUtil.getGroup1("/(.*?/.*?).html", a.attr("href")).replaceFirst("/", "_");
                String songName = a.text();
                String artist = RegexUtil.getGroup1("音乐人：(.*)", pa.text());
                String artistId = RegexUtil.getGroup1("http://5sing.kugou.com/(\\d+)", pa.attr("href"));
                String albumThumbUrl = TrackCover.url(song.parent().select("dt img").attr("src"));

                NetMusicInfo musicInfo = new NetMusicInfo();
                musicInfo.setSource(NetResourceSource.FS);
                musicInfo.setId(songId);
                musicInfo.setName(songName);
                musicInfo.setArtist(artist);
                musicInfo.setArtistId(artistId);
                musicInfo.setAlbumThumbUrl(albumThumbUrl);

                r.add(musicInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 所有伴奏(伴奏)
     */
    public CommonResult<NetMusicInfo> getAllBzSong(int page, int limit) {
        List<NetMusicInfo> r = new ArrayList<>();
        int t;

        String musicInfoBody = HttpRequest.get(String.format(ALL_BZ_MUSIC_FS_API, page))
                .executeAsStr();
        Document doc = Jsoup.parse(musicInfoBody);
        Elements songs = doc.select("tr");
        Elements em = doc.select(".page_num em");
        t = Integer.parseInt(RegexUtil.getGroup1("\\d+/(\\d+)", em.text())) * limit;
        for (int i = 0, len = songs.size(); i < len; i++) {
            Element song = songs.get(i);
            Elements td = song.select("td");
            // 排除表头
            if (td.isEmpty()) continue;

            Elements a = song.select(".aleft a");
            Elements pa = td.get(2).select("a");

            String songId = RegexUtil.getGroup1("http://5sing.kugou.com/(.*?/.*?).html", a.attr("href")).replaceFirst("/", "_");
            String songName = a.text();
            String artist = pa.text();
            String artistId = RegexUtil.getGroup1("http://5sing.kugou.com/(\\d+)", pa.attr("href"));

            NetMusicInfo musicInfo = new NetMusicInfo();
            musicInfo.setSource(NetResourceSource.FS);
            musicInfo.setId(songId);
            musicInfo.setName(songName);
            musicInfo.setArtist(artist);
            musicInfo.setArtistId(artistId);

            r.add(musicInfo);
        }
        return new CommonResult<>(r, t);
    }
}
