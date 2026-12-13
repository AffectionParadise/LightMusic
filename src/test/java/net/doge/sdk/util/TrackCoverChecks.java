package net.doge.sdk.util;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.sun.net.httpserver.HttpServer;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.sdk.common.concurrent.SdkTasks;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

// 用各类列表响应的最小字段集验证封面选择和缺失字段处理。
public final class TrackCoverChecks {
    private static final String IMAGE = "https://example.org/cover.jpg";
    private static final String OTHER = "https://example.org/other.jpg";

    public static void main(String[] args) throws Exception {
        checkNetEase();
        checkKugou();
        checkKuwo();
        checkQQ();
        checkMigu();
        checkQishui();
        checkDetails();
        expect(IMAGE, TrackCover.embedded(JSONObject.of("pic", "/cover.jpg"), "https://example.org/"));
        expect(IMAGE, TrackCover.embedded(JSONObject.of("cover", "//example.org/cover.jpg"), "https://other.org/"));
        expect(IMAGE, TrackCover.first(JSONObject.of("front_cover", "//example.org/cover.jpg"), "front_cover"));
        expect(IMAGE, TrackCover.first(JSONObject.of("coverPath", "", "albumCoverPath", IMAGE), "coverPath", "albumCoverPath"));
        expect(IMAGE, TrackCover.fallback(null, " ", IMAGE, OTHER));
        expect(IMAGE, TrackCover.fallback(IMAGE, OTHER));
        expect(null, TrackCover.url("file:///tmp/local.png"));
        expect(null, TrackCover.url("https://"));
        expect(null, TrackCover.url("https://name:pass@example.org/art"));
        expect(null, TrackCover.first(JSONObject.of("cover", new JSONObject()), "cover"));
    }

    private static void checkNetEase() {
        JSONObject song = JSONObject.of("coverUrl", OTHER);
        JSONObject album = JSONObject.of("picUrl", IMAGE);
        expect(IMAGE, TrackCover.netease(song, album));
        expect(OTHER, TrackCover.netease(song, SdkUtil.optionalObject(song, "al")));
        expect(OTHER, TrackCover.neteaseProgram(song, album));
        expect(IMAGE, TrackCover.neteaseProgram(new JSONObject(), album));
    }

    private static void checkKugou() {
        String template = "//example.org/stdmusic/{size}/file.jpg";
        String expected = "https://example.org/stdmusic/150/file.jpg";
        expect(expected, TrackCover.kugou(JSONObject.of("Image", template, "AlbumImage", "")));
        expect(expected, TrackCover.kugou(JSONObject.of("image", "", "trans_param", JSONObject.of("union_cover", template))));
        expect(expected, TrackCover.kugou(JSONObject.of("album_info", JSONObject.of("sizable_cover", template))));
        expect(IMAGE, TrackCover.kugou(JSONObject.of("albuminfo", JSONObject.of("imgurl", IMAGE))));
        expect(null, TrackCover.kugou(JSONObject.of("trans_param", "invalid")));
    }

    private static void checkKuwo() {
        JSONObject song = JSONObject.of("MVPIC", OTHER, "web_artistpic_short", OTHER);
        expect(null, TrackCover.kuwo(song));
        song.put("web_albumpic_short", "120/s4s55/55/3847750561.jpg");
        expect("https://img4.kuwo.cn/star/albumcover/120/s4s55/55/3847750561.jpg", TrackCover.kuwo(song));
        song.put("pic", IMAGE);
        expect(IMAGE, TrackCover.kuwo(song));
    }

    private static void checkQQ() {
        JSONObject song = JSONObject.of("album", JSONObject.of("pmid", "abc123"));
        String expected = "https://y.gtimg.cn/music/photo_new/T002R300x300M000abc123.jpg";
        expect(expected, TrackCover.qq(song, ""));
        expect(expected, TrackCover.qq(new JSONObject(), "abc123"));
        expect(null, TrackCover.qq(new JSONObject(), "0"));
        expect(null, TrackCover.qq(new JSONObject(), null));
    }

    private static void checkMigu() {
        JSONArray images = new JSONArray();
        images.add(null);
        images.add(JSONObject.of("imgSizeType", "01", "img", OTHER));
        images.add(JSONObject.of("imgSizeType", "03", "img", IMAGE));
        expect(IMAGE, TrackCover.migu(JSONObject.of("albumImgs", images)));
        images.remove(2);
        expect(OTHER, TrackCover.migu(JSONObject.of("imgItem", images)));
        expect(IMAGE, TrackCover.migu(JSONObject.of("imgItem", JSONObject.of("img", IMAGE))));
        expect(null, TrackCover.migu(JSONObject.of("albumImgs", new JSONArray())));
    }

    private static void checkQishui() {
        JSONObject template = JSONObject.of("urls", JSONArray.of("", "//example.org/"), "uri", "art", "template_prefix", "tpl");
        JSONObject album = JSONObject.of("url_cover", template);
        expect("https://example.org/art~tpl-resize:160:160.jpg", TrackCover.qishui(album));
        expect("https://example.org/art~tpl-resize:960:960.jpg", SdkUtil.parseQsCoverImgUrl(album));
        expect(IMAGE, TrackCover.qishui(JSONObject.of("cover_thumb", JSONObject.of("url_list", JSONArray.of(IMAGE)))));
        expect(null, TrackCover.qishui(JSONObject.of("url_avatar", template)));
        expect(null, TrackCover.qishui(JSONObject.of("url_cover", JSONObject.of("urls", new JSONArray()))));
        expect(null, TrackCover.qishui(null));
    }

    // 详情封面补齐后，验证缓存命中、下载去重、失败回调及缩略图回退。
    private static void checkDetails() throws Exception {
        SdkTasks.configure(Runnable::run, Runnable::run);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(7, 7, BufferedImage.TYPE_INT_RGB), "png", png);
        AtomicInteger hits = new AtomicInteger();
        server.createContext("/image", exchange -> {
            hits.incrementAndGet();
            exchange.getResponseHeaders().add("Content-Type", "image/png");
            exchange.sendResponseHeaders(200, png.size());
            try {
                png.writeTo(exchange.getResponseBody());
            } finally {
                exchange.close();
            }
        });
        server.start();
        try {
            String thumbnail = "http://127.0.0.1:" + server.getAddress().getPort() + "/image";
            TestTrack track = new TestTrack();
            AtomicInteger callbacks = new AtomicInteger();
            track.setInvokeLater(callbacks::incrementAndGet);
            TrackCover.load(track, null, "file:///invalid", "");
            if (track.image != null || callbacks.get() != 1) throw new AssertionError("Invalid cover cached");
            track.setInvokeLater(callbacks::incrementAndGet);
            TrackCover.load(track, thumbnail, "invalid", thumbnail);
            expect(thumbnail, track.getAlbumThumbUrl());
            if (track.image == null || track.image.getWidth() != 7 || callbacks.get() != 2)
                throw new AssertionError("Cover fallback");
            TrackCover.load(track, OTHER);
            expect(thumbnail, track.getAlbumThumbUrl());
            if (hits.get() != 1) throw new AssertionError("Duplicate load");
        } finally {
            server.stop(0);
        }
    }

    private static final class TestTrack extends NetMusicInfo {
        private BufferedImage image;

        @Override
        public boolean hasAlbumImage() {
            return image != null;
        }

        @Override
        public void cacheAlbumImage(BufferedImage image) {
            this.image = image;
        }
    }

    private static void expect(String expected, String actual) {
        if (!Objects.equals(expected, actual)) throw new AssertionError(expected + " != " + actual);
    }
}
