package net.doge.sdk.util;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.image.ImageFiles;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;

import java.awt.image.BufferedImage;
import java.net.URI;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.RejectedExecutionException;

// 列表只提取缩略图地址，播放详情按需加载并缓存原图。
public final class TrackCover {
    private static final String QQ_ALBUM = "https://y.gtimg.cn/music/photo_new/T002R300x300M000%s.jpg";
    private static final String KUWO_ALBUM = "https://img4.kuwo.cn/star/albumcover/";

    // 详情请求复用列表的地址，播放端仍优先下载原图，失败时不把占位图写入磁盘。
    public static void load(NetMusicInfo musicInfo, String albumThumbUrl, String... originals) {
        String previous = url(musicInfo.getAlbumThumbUrl());
        String thumbnail = url(albumThumbUrl);
        if (previous == null && thumbnail != null) musicInfo.setAlbumThumbUrl(thumbnail);
        if (musicInfo.hasAlbumImage()) return;
        Runnable load = () -> {
            try {
                Set<String> candidates = new LinkedHashSet<>();
                Collections.addAll(candidates, originals);
                candidates.add(thumbnail);
                candidates.add(previous);
                for (String candidate : candidates) {
                    String address = url(candidate);
                    if (address == null) continue;
                    BufferedImage image = ImageFiles.readFromUrl(address);
                    if (image == null) continue;
                    musicInfo.cacheAlbumImage(image);
                    break;
                }
            } finally {
                musicInfo.callback();
            }
        };
        musicInfo.beginCoverLoad();
        try {
            SdkTasks.loadImage(load);
        } catch (RejectedExecutionException e) {
            musicInfo.callback();
            throw e;
        }
    }

    // 帖子中的播放器配置可能使用相对地址，也可能内嵌其他平台的封面。
    public static String embedded(JSONObject data, String base) {
        if (data == null) return null;
        for (String key : new String[]{"cover", "pic"}) {
            String value = data.getString(key);
            if (value == null || value.trim().isEmpty()) continue;
            try {
                String resolved = url(URI.create(base).resolve(value.trim()).toString());
                if (resolved != null) return resolved;
            } catch (IllegalArgumentException ignored) {
                // 当前字段损坏时继续尝试备用字段。
            }
        }
        return null;
    }

    public static String original(String cover) {
        if (cover == null) return null;
        if (cover.contains("music.126.net")) return cover.replaceFirst("param=\\d+y\\d+", "param=500y500");
        if (cover.contains("y.gtimg.cn")) return cover.replaceFirst("300x300", "500x500");
        return cover;
    }

    // 跳过空值、非图片字段及不可用的地址，保留原始查询参数。
    public static String url(String value) {
        if (value == null) return null;
        String url = SdkUtil.artworkUrl(value.trim());
        if (!url.startsWith("https://") && !url.startsWith("http://")) return null;
        try {
            URI uri = URI.create(url);
            return uri.getHost() != null && uri.getUserInfo() == null ? url : null;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    // 按音源指定的优先级读取字段，避免把嵌套对象序列化成地址。
    public static String first(JSONObject record, String... keys) {
        return extract(record, false, keys);
    }

    private static String extract(JSONObject record, boolean sized, String... keys) {
        if (record == null) return null;
        for (String key : keys) {
            Object value = record.get(key);
            if (!(value instanceof String)) continue;
            String raw = (String) value;
            String cover = url(sized ? raw.replace("{size}", "150") : raw);
            if (cover != null) return cover;
        }
        return null;
    }

    // 同一专辑或节目的上级封面仅在曲目没有独立封面时使用。
    public static String fallback(String cover, String... alternatives) {
        if (cover != null) return cover;
        for (String alternative : alternatives) {
            String valid = url(alternative);
            if (valid != null) return valid;
        }
        return null;
    }

    // 网易云普通歌曲使用专辑图，电台节目优先使用本期封面。
    public static String netease(JSONObject song, JSONObject album) {
        String cover = first(album, "picUrl", "blurPicUrl");
        return cover != null ? cover : first(song, "picUrl", "coverUrl");
    }

    public static String neteaseProgram(JSONObject program, JSONObject radio) {
        String cover = first(program, "coverUrl", "picUrl");
        return cover != null ? cover : first(radio, "picUrl", "coverUrl");
    }

    // QQ 音乐歌单使用扁平的 albummid，其他接口从 album 读取 mid 或 pmid。
    public static String qq(JSONObject song, String albumId) {
        JSONObject album = object(song, "album");
        String cover = first(album, "picUrl", "cover");
        if (cover == null) cover = first(song, "albumpic", "albumPic", "cover");
        if (cover != null) return cover;
        if (!validMid(albumId) && album != null) albumId = album.getString("pmid");
        return validMid(albumId) ? String.format(QQ_ALBUM, albumId) : null;
    }

    public static String qqOriginal(String mid) {
        return validMid(mid) ? String.format(SdkCommon.SONG_IMG_QQ_API, mid) : null;
    }

    private static boolean validMid(String mid) {
        return mid != null && !"0".equals(mid) && !"null".equalsIgnoreCase(mid) && mid.matches("[a-zA-Z0-9]+");
    }

    // 酷狗的搜索、榜单与专辑接口使用不同层级和大小写的图片模板。
    public static String kugou(JSONObject song) {
        String cover = kugouImage(song);
        if (cover != null) return cover;
        for (String key : new String[]{"album_info", "albuminfo", "base", "audio_info"}) {
            cover = kugouImage(object(song, key));
            if (cover != null) return cover;
        }
        return null;
    }

    private static String kugouImage(JSONObject record) {
        if (record == null) return null;
        String cover = extract(record, true, "Image", "image", "AlbumImage", "album_image",
                "sizable_cover", "album_sizable_cover", "imgurl", "img", "cover");
        if (cover != null) return cover;
        return extract(object(record, "trans_param"), true, "union_cover", "album_cover");
    }

    // 酷我搜索的专辑图为相对路径，不能用同条记录的 MV 截图或歌手头像代替。
    public static String kuwo(JSONObject song) {
        String cover = first(song, "pic", "pic120", "pic300", "albumpic", "musicPic", "web_albumpic_short");
        if (cover != null) return cover;
        if (song == null) return null;
        String path = song.getString("web_albumpic_short");
        if (path == null || path.isEmpty() || path.contains(":") || path.contains("..")) return null;
        path = path.replaceFirst("^/?(star/albumcover/)?", "");
        return path.matches("[0-9]+/.+") ? url(KUWO_ALBUM + path) : null;
    }

    // 咪咕的封面既有单个对象，也有按尺寸排列的图片数组。
    public static String migu(JSONObject song) {
        if (song == null) return null;
        for (String key : new String[]{"albumImgs", "imgItems", "imgItem"}) {
            Object images = song.get(key);
            String cover = null;
            if (images instanceof JSONArray) {
                for (Object entry : (JSONArray) images) {
                    if (!(entry instanceof JSONObject)) continue;
                    JSONObject item = (JSONObject) entry;
                    String image = first(item, "img", "imgUrl");
                    if (image == null) continue;
                    if ("03".equals(item.getString("imgSizeType"))) return image;
                    if (cover == null) cover = image;
                }
            } else if (images instanceof JSONObject) cover = first((JSONObject) images, "img", "imgUrl");
            if (cover != null) return cover;
        }
        return first(song, "albumPic", "albumPicUrl", "img", "img3", "imageUrl", "pic");
    }

    // 汽水专辑、曲目和备用搜索结果可能分别携带模板或完整的图片地址。
    public static String qishui(JSONObject entity) {
        if (entity == null) return null;
        String cover = first(entity, "cover_url", "url_cover", "cover", "album_cover_url");
        if (cover != null) return cover;
        for (String key : new String[]{"url_cover", "cover", "cover_thumb", "cover_medium", "cover_large"}) {
            cover = qishuiImage(object(entity, key), 160);
            if (cover != null) return cover;
        }
        return null;
    }

    static String qishuiImage(JSONObject image, int size) {
        if (image == null) return null;
        String uri = image.getString("uri");
        String prefix = image.getString("template_prefix");
        for (String field : new String[]{"url_list", "urls"}) {
            Object list = image.get(field);
            if (!(list instanceof JSONArray)) continue;
            for (Object entry : (JSONArray) list) {
                if (!(entry instanceof String)) continue;
                String base = url((String) entry);
                if (base == null) continue;
                if ("urls".equals(field) && (base.endsWith("/") || URI.create(base).getPath().isEmpty())) {
                    if (uri == null || uri.isEmpty() || prefix == null || prefix.isEmpty()) continue;
                    String root = base.endsWith("/") ? base : base + "/";
                    String path = uri.startsWith("/") ? uri.substring(1) : uri;
                    base = url(root + path + "~" + prefix + "-resize:" + size + ":" + size + ".jpg");
                }
                if (base != null) return base;
            }
        }
        return first(image, "url");
    }

    static JSONObject object(JSONObject parent, String key) {
        Object value = parent == null ? null : parent.get(key);
        return value instanceof JSONObject ? (JSONObject) value : null;
    }
}
