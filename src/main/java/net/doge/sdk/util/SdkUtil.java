package net.doge.sdk.util;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.infra.image.ImageConstants;
import net.doge.infra.image.ImageFiles;
import net.doge.infra.image.ImageSampling;
import net.doge.infra.image.ImageUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

public class SdkUtil {
    private static final String[] ARTIST_KEYS = {"artists", "artist", "ar", "authors", "singers", "Singers",
            "artistList", "artist_list", "singer_list", "singerList", "singer", "singerinfo", "singerInfo",
            "author_info", "authorInfo", "actors", "creator"};
    private static final String[] ARTIST_NAMES = {"name", "singer_name", "author_name", "singername", "userName",
            "artistName", "artist_name", "singerName", "nickname", "nickName", "AuthorName", "SingerName"};
    private static final String[] ARTIST_IDS = {"singermid", "singer_mid", "singerMID", "singerMid", "artistMid", "mid",
            "singerid", "singerId", "singer_id", "artistCode", "artistId", "artist_id", "artistid",
            "author_id", "authorId", "userId", "user_id", "id", "AuthorId", "SingerId"};

    // 允许无专辑或无电台信息的单曲继续读取自身的封面和其他字段。
    public static JSONObject optionalObject(JSONObject parent, String key) {
        Object value = parent == null ? null : parent.get(key);
        return value instanceof JSONObject ? (JSONObject) value : new JSONObject();
    }

    // 分别检查每位歌手及其 base，避免将首个对象的字段结构套用到整首歌。
    public static ArtistCredits parseArtists(JSONObject json) {
        if (json == null) return new ArtistCredits("", "");
        ArtistCredits fallback = null;
        for (String key : ARTIST_KEYS) {
            Object raw = json.get(key);
            if (!(raw instanceof List) && !(raw instanceof JSONObject)) continue;
            if (fallback != null && "creator".equals(key)) continue;
            List<ArtistCredits> values = new ArrayList<>();
            if (raw instanceof List) {
                for (Object item : (List<?>) raw) addArtist(values, item);
            } else addArtist(values, raw);
            if (values.isEmpty()) continue;
            ArtistCredits result = ArtistCredits.join(values);
            fallback = fallback == null ? result : fallback.supplement(result);
        }
        // 标量接口只能读取明确属于歌手的字段，歌曲本身的 id、mid 和 name 不参与回退。
        String names = field(json, false, "artist", "ARTIST", "singer", "singername", "singerName", "artistName",
                "artist_name", "singer_name", "author_name");
        String ids = field(json, true, "artistIds", "singerIds", "artistid", "ARTISTID", "singerId", "singerid",
                "artistId", "artist_id", "singer_id", "singermid", "singer_mid", "author_id");
        if (fallback != null) {
            if (names.isEmpty()) {
                if (ids.isEmpty()) return fallback;
                // 单个冗余 ID 不能覆盖数组中缺失的其他歌手，防止同一个 ID 被配给两个人。
                if (fallback.idCount() > 0 && new ArtistCredits("", ids).idCount() == 1) return fallback;
                names = fallback.names;
            }
            if (ids.isEmpty() && fallback.names.isEmpty()) ids = fallback.ids;
        }
        ArtistCredits scalar = new ArtistCredits(names.replace('|', '、'), ids);
        if (fallback == null) return ArtistCredits.join(scalar.entries());
        if (ids.isEmpty() && names.equals(fallback.names)) return fallback;
        return fallback.supplement(scalar);
    }

    // 支持字符串署名、内嵌对象以及名称和 ID 分属内外两层的记录。
    private static void addArtist(List<ArtistCredits> result, Object item) {
        if (item instanceof String) {
            result.add(new ArtistCredits((String) item, ""));
        } else if (item instanceof JSONObject) {
            JSONObject artist = (JSONObject) item;
            JSONObject base = artist.get("base") instanceof JSONObject ? artist.getJSONObject("base") : artist;
            String name = field(base, false, ARTIST_NAMES);
            String id = field(base, true, ARTIST_IDS);
            if (base != artist && name.isEmpty()) name = field(artist, false, ARTIST_NAMES);
            if (base != artist && id.isEmpty()) id = field(artist, true, ARTIST_IDS);
            if (!name.isEmpty() || !id.isEmpty()) result.add(new ArtistCredits(name, id));
        }
    }

    // 跳过空别名、无效编号和非标量字段，继续尝试同一条记录的其他键。
    private static String field(JSONObject item, boolean id, String... keys) {
        for (String key : keys) {
            Object value = item.get(key);
            if (id && value instanceof List) {
                StringJoiner ids = new StringJoiner("、");
                boolean found = false;
                for (Object element : (List<?>) value) {
                    String keyId = element instanceof Number || element instanceof String ? element.toString().trim() : "";
                    boolean valid = ArtistCredits.validId(keyId);
                    ids.add(valid ? keyId : "");
                    found |= valid;
                }
                if (found) return ids.toString();
                continue;
            }
            if (!(value instanceof String || value instanceof Number)) continue;
            String text = value.toString().trim();
            if (text.isEmpty() || "null".equalsIgnoreCase(text) || id && !ArtistCredits.validId(text)) continue;
            return text;
        }
        return "";
    }

    public static String parseArtist(JSONObject json) {
        return parseArtists(json).names;
    }

    public static String parseArtistId(JSONObject json) {
        return parseArtists(json).ids;
    }

    /**
     * 根据链接获取图片
     */
    public static BufferedImage getImageFromUrl(String url) {
        BufferedImage img = ImageFiles.readFromUrl(url);
        return img == null ? ImageConstants.DEFAULT_IMG : img;
    }

    /**
     * 提取头像
     *
     * @param imgUrl
     * @return
     */
    public static BufferedImage extractProfile(String imgUrl) {
        BufferedImage img = ImageFiles.readFromUrl(imgUrl);
        if (img == null) img = ImageConstants.DEFAULT_IMG;
        int edge = Math.min(ImageConstants.PROFILE_WIDTH, Math.min(img.getWidth(), img.getHeight()));
        return ImageSampling.cover(img, edge, edge);
    }

    // QQ 歌单有两种封面结构，优先使用大图，缺少大图地址时沿用小图。
    public static String qqPlaylistCover(JSONObject playlist) {
        if (playlist == null) return null;
        JSONObject cover = optionalObject(playlist, "cover");
        String large = field(playlist, false, "cover_url_big");
        if (large.isEmpty()) large = field(cover, false, "big_url");
        if (!large.isEmpty()) return artworkUrl(large);
        String small = field(playlist, false, "cover_url_small");
        if (small.isEmpty()) small = field(cover, false, "small_url");
        return small.isEmpty() ? null : artworkUrl(small);
    }

    // 仅为省略协议的封面地址补全 HTTPS。
    public static String artworkUrl(String value) {
        return value != null && value.startsWith("//") ? "https:" + value : value;
    }

    // 方形封面与宽屏封面分别按实际显示比例取样，圆角由最终视图统一绘制。
    public static BufferedImage extractCover(String imgUrl) {
        return listCover(ImageFiles.readFromUrl(imgUrl), false);
    }

    public static BufferedImage extractMvCover(String imgUrl) {
        return listCover(ImageFiles.readFromUrl(imgUrl), true);
    }

    // 先在原图取居中区域再缩小，避免极宽图片中间结果过大或纵向采样不足。
    public static BufferedImage listCover(BufferedImage source, boolean wide) {
        if (source == null) source = ImageConstants.DEFAULT_IMG;
        int width = source.getWidth(), height = source.getHeight();
        int cropWidth = Math.min(width, wide ? Math.max(1, height * 16 / 9) : height);
        int cropHeight = Math.min(height, wide ? Math.max(1, width * 9 / 16) : width);
        int target = wide ? ImageConstants.MV_COVER_WIDTH : ImageConstants.COVER_WIDTH;
        if (width == cropWidth && height == cropHeight && width <= target) return source;
        BufferedImage crop = source.getSubimage((width - cropWidth) / 2, (height - cropHeight) / 2, cropWidth, cropHeight);
        if (cropWidth > target)
            return ImageSampling.resize(crop, target, ImageSampling.pixels(cropHeight, (double) target / cropWidth));
        // 小图不插值放大，也不让子图一直持有整张原图。
        return ImageUtil.coverCenter(source, cropWidth, cropHeight);
    }

    /**
     * 提取汽水 entity JSON 中的封面图片 url
     *
     * @param entityJson
     * @return
     */
    public static String parseQsCoverImgUrl(JSONObject entityJson) {
        String cover = TrackCover.qishuiImage(TrackCover.object(entityJson, "url_cover"), 960);
        return cover != null ? cover : TrackCover.qishuiImage(TrackCover.object(entityJson, "url_avatar"), 960);
    }

    /**
     * 从 entity JSON 中解析标签
     */
    public static String parseTag(JSONObject json) {
        // 获取标签数组
        if (json == null) return "";
        for (String key : new String[]{"tags", "tagList"}) {
            Object tags = json.get(key);
            if (!(tags instanceof List)) continue;
            StringJoiner names = new StringJoiner("、");
            for (Object tag : (List<?>) tags) {
                String name = tag instanceof JSONObject ? field((JSONObject) tag, false, "name", "tagName", "tagname")
                        : tag instanceof String ? ((String) tag).trim() : "";
                if (!name.isEmpty()) names.add(name);
            }
            if (names.length() > 0) return names.toString();
        }
        return "";
    }
}
