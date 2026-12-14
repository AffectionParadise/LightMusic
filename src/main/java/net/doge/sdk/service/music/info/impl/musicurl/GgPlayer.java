package net.doge.sdk.service.music.info.impl.musicurl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONException;
import com.alibaba.fastjson2.JSONObject;
import net.doge.infra.http.ConnectRuntimeException;
import net.doge.infra.http.HttpRequest;
import net.doge.infra.http.TimeoutRuntimeException;
import net.doge.sdk.service.music.GgPage;
import net.doge.sdk.util.TrackCover;
import net.doge.util.core.net.UrlUtil;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Pattern;

// 只解析公开播放器声明的曲目数据，不加载页面脚本。
public record GgPlayer(String name, String artist, String url, String albumThumbUrl) {
    private static final String PARSE_API = GgPage.ROOT + "plugin/clih_music/api/parse_music.php";
    private static final Pattern TAGS = Pattern.compile("\\bmusicTags\\s*=\\s*(\\[[^\\]]{1,8192}])");
    private static final Pattern PLAYER = Pattern.compile("(?s)\\b(?:audio|music)\\s*:\\s*\\[\\s*\\{(.{1,8192}?)\\}");
    private static final Pattern FIELD = Pattern.compile("[\"']?\\b(url|pic|cover|title|name|artist|author)[\"']?\\s*:\\s*(base64_decode\\s*\\(\\s*)?([\"'])(.*?)\\3");
    private static final GgPlayer EMPTY = new GgPlayer("", "", "", null);
    private static volatile Cached recent;
    private record Cached(String request, long time, GgPlayer player) {}

    // 同一首歌的播放地址和资料请求短时复用结果，不缓存失败或长期保存临时链接。
    public static GgPlayer resolve(Document doc) {
        for (Element script : doc.select("script:not([src])")) {
            String source = script.data();
            var tags = TAGS.matcher(source);
            if (tags.find()) {
                try {
                    JSONArray params = JSON.parseArray(tags.group(1));
                    String request = params.toJSONString();
                    Cached last = recent;
                    if (last != null && request.equals(last.request) && System.nanoTime() - last.time < 30_000_000_000L)
                        return last.player;
                    String response = HttpRequest.post(PARSE_API)
                            .referer(doc.location())
                            .timeout(8)
                            .jsonBody(request)
                            .executeAsStrIfSuccessful();
                    GgPlayer player = parse(response);
                    if (!player.url.isBlank()) {
                        recent = new Cached(request, System.nanoTime(), player);
                        return player;
                    }
                } catch (ConnectRuntimeException | TimeoutRuntimeException | JSONException ignored) {
                    // 保留内嵌来源适配器作为站点接口不可用时的后备。
                }
            }
            var embedded = PLAYER.matcher(source);
            if (embedded.find()) {
                GgPlayer player = legacy(embedded.group(1));
                if (!player.url.isEmpty()) return player;
            }
        }
        return EMPTY;
    }

    // 新版接口把链接和封面按 ROT13、Base64 的顺序编码。
    static GgPlayer parse(String response) {
        if (response == null || response.isBlank()) return EMPTY;
        JSONObject result = JSON.parseObject(response);
        if (result == null || !"0".equals(result.getString("code"))) return EMPTY;
        JSONArray data = result.getJSONArray("data");
        if (data == null) return EMPTY;
        for (Object value : data) {
            if (!(value instanceof JSONObject item)) continue;
            String url = address(decode(item.getString("url"), true));
            if (url.isEmpty()) continue;
            String name = item.getString("title");
            String artist = item.getString("author");
            String albumThumbUrl = TrackCover.url(address(decode(item.getString("pic"), true)));

            return new GgPlayer(name, artist, url, albumThumbUrl);
        }
        return EMPTY;
    }

    // 旧版字段可单独使用 base64_decode，站点统一占位图不作为歌曲封面。
    private static GgPlayer legacy(String config) {
        JSONObject item = new JSONObject();
        var fields = FIELD.matcher(config);
        while (fields.find()) {
            String value = fields.group(4).replace("\\/", "/");
            item.put(fields.group(1), fields.group(2) == null ? value : decode(value, false));
        }
        String name = item.getString("title");
        String artist = item.getString("author");
        if (name == null) name = item.getString("name");
        if (artist == null) artist = item.getString("artist");
        String url = address(item.getString("url"));
        String albumThumbUrl = TrackCover.embedded(item, GgPage.ROOT);
        if ("咕咕咕音乐".equals(name)) name = "";
        if ("gggmusic.com".equalsIgnoreCase(artist)) artist = "";
        if ((GgPage.ROOT + "upload/666.jpg").equals(albumThumbUrl)) albumThumbUrl = null;

        return new GgPlayer(name, artist, url, albumThumbUrl);
    }

    // 保留 UTF-8 中文文件名，非法编码只影响当前字段。
    private static String decode(String value, boolean rotate) {
        if (value == null || value.isBlank()) return "";
        if (value.startsWith("https://") || value.startsWith("http://")) return value;
        try {
            byte[] bytes = Base64.getDecoder().decode(value);
            if (rotate) for (int i = 0; i < bytes.length; i++) {
                int c = bytes[i] | 32;
                if (c >= 'a' && c <= 'z') bytes[i] += (byte) (c < 'n' ? 13 : -13);
            }
            String decoded = new String(bytes, StandardCharsets.UTF_8);
            return decoded.indexOf('\uFFFD') < 0 ? decoded : "";
        } catch (IllegalArgumentException ignored) {
            return "";
        }
    }

    // 补全站内相对路径，拒绝非 HTTP 链接。
    private static String address(String value) {
        if (value == null || value.isBlank()) return "";
        try {
            URI path = URI.create(UrlUtil.encodeBlank(value.trim()));
            if (!path.isAbsolute() && !value.contains("/")) return "";
            URI uri = URI.create(GgPage.ROOT).resolve(path);
            if (uri.getHost() != null && uri.getUserInfo() == null
                    && ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme())))
                return uri.toASCIIString();
        } catch (IllegalArgumentException ignored) {
            // 损坏的字段交由其他候选处理。
        }
        return "";
    }
}
