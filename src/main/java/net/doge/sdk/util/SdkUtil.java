package net.doge.sdk.util;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.infra.image.ImageConstants;
import net.doge.infra.image.ImageFiles;
import net.doge.infra.image.ImageUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.util.core.json.JsonUtil;

import java.awt.image.BufferedImage;
import java.util.StringJoiner;

public class SdkUtil {
    // 图片圆角
    private static final double ARC = ScaleUtil.scale(0.1);

    /**
     * 获取艺术家数组
     *
     * @param json
     * @return
     */
    private static JSONArray getArtistArray(JSONObject json) {
        String[] artistKeys = {"artists", "artist", "ar", "authors", "singers", "Singers", "singer_list", "singerList", "singer", "singerinfo", "creator", "actors", "author_info"};
        JSONArray artistArray = null;
        for (String key : artistKeys) {
            if (!json.containsKey(key)) continue;
            artistArray = json.getJSONArray(key);
            break;
        }
        return artistArray;
    }

    /**
     * 解析歌曲艺术家名称
     *
     * @param json
     * @return
     */
    public static String parseArtist(JSONObject json) {
        JSONArray artistArray = getArtistArray(json);
        if (JsonUtil.isEmpty(artistArray)) return "";

        // 获取艺术家名称 key
        JSONObject first = artistArray.getJSONObject(0);
        // 酷狗部分接口套了一层 base
        if (first.containsKey("base")) first = first.getJSONObject("base");
        String[] nameKeys = {"name", "singer_name", "author_name", "singername", "userName"};
        String nameKey = null;
        for (String key : nameKeys) {
            if (!first.containsKey(key)) continue;
            nameKey = key;
            break;
        }

        StringJoiner sj = new StringJoiner("、");
        for (int i = 0, len = artistArray.size(); i < len; i++) {
            JSONObject obj = artistArray.getJSONObject(i);
            if (obj.containsKey("base")) obj = obj.getJSONObject("base");
            String name = obj.getString(nameKey);
            sj.add(name);
        }
        return sj.toString();
    }

    /**
     * 解析歌曲艺术家 id
     *
     * @param json
     * @return
     */
    public static String parseArtistId(JSONObject json) {
        JSONArray artistArray = getArtistArray(json);
        if (JsonUtil.isEmpty(artistArray)) return "";

        // 获取艺术家 id
        JSONObject first = artistArray.getJSONObject(0);
        // 酷狗部分接口套了一层 base
        if (first.containsKey("base")) first = first.getJSONObject("base");
        String[] idKeys = {"singermid", "singer_mid", "mid", "singerid", "artistCode", "artistId", "author_id", "userId", "user_id", "id"};
        for (String key : idKeys) {
            if (!first.containsKey(key)) continue;
            return first.getString(key);
        }

        return "";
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
        BufferedImage img = ImageUtil.width(ImageFiles.readFromUrl(imgUrl), ImageConstants.PROFILE_WIDTH);
        if (img == null) img = ImageUtil.width(ImageConstants.DEFAULT_IMG, ImageConstants.PROFILE_WIDTH);
        return ImageUtil.radius(img, ARC);
    }

    // QQ 歌单有两种封面结构，优先使用大图，缺少大图地址时沿用小图。
    public static String qqPlaylistCover(JSONObject playlist) {
        JSONObject cover = playlist.get("cover") instanceof JSONObject ? playlist.getJSONObject("cover") : null;
        String large = playlist.getString("cover_url_big");
        if (large == null || large.trim().isEmpty()) large = cover == null ? null : cover.getString("big_url");
        if (large != null && !large.trim().isEmpty()) return large;
        String small = playlist.getString("cover_url_small");
        return small != null || cover == null ? small : cover.getString("small_url");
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
        if (cropWidth > target) return ImageUtil.width(crop, target);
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
        String[] keys = {"url_cover", "url_avatar"};
        for (String key : keys) {
            if (!entityJson.containsKey(key)) continue;
            JSONObject coverJson = entityJson.getJSONObject(key);
            String uri = coverJson.getString("uri");
            String url = coverJson.getJSONArray("urls").getString(0);
            String templatePrefix = coverJson.getString("template_prefix");
            String coverImgUrl = String.format("%s%s~%s-resize:960:960.jpg", url, uri, templatePrefix);
            return coverImgUrl;
        }
        return null;
    }

    /**
     * 从 entity JSON 中解析标签
     */
    public static String parseTag(JSONObject json) {
        // 获取标签数组
        String[] tagKeys = {"tags", "tagList"};
        JSONArray tagArray = null;
        for (String key : tagKeys) {
            if (!json.containsKey(key)) continue;
            tagArray = json.getJSONArray(key);
            break;
        }
        if (JsonUtil.isEmpty(tagArray)) return "";

        // 获取标签名称 key
        Object first = tagArray.get(0);
        String nameKey = null;
        if (first instanceof JSONObject) {
            JSONObject firstJson = (JSONObject) first;
            String[] nameKeys = {"name", "tagName", "tagname"};
            for (String key : nameKeys) {
                if (!firstJson.containsKey(key)) continue;
                nameKey = key;
                break;
            }
        }

        StringJoiner sj = new StringJoiner("、");
        for (int i = 0, len = tagArray.size(); i < len; i++) {
            Object obj = tagArray.get(i);
            if (obj instanceof String) sj.add(tagArray.getString(i));
            else if (obj instanceof JSONObject) {
                JSONObject tagJson = (JSONObject) obj;
                String name = tagJson.getString(nameKey);
                sj.add(name);
            }
        }
        return sj.toString();
    }
}
