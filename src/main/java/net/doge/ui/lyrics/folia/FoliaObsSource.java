package net.doge.ui.lyrics.folia;

import com.alibaba.fastjson2.JSONObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import net.doge.ui.typography.Fonts;
import net.doge.util.core.RandomUtil;
import net.doge.util.core.math.MathUtil;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 在本机提供 Folia 歌词渲染页面、静态资源和实时播放事件
 */
final class FoliaObsSource implements AutoCloseable {
    static final String UI_FONT_FAMILY = "LightMusic UI";
    private final byte[] uiFont = Fonts.getNormalFontBytes();
    private static final String UI_FONT_PATH = "/lightmusic-ui.ttf";
    private static final String UI_FONT_STYLE = "<style id=\"lightmusic-ui-font\" data-family=\"" + UI_FONT_FAMILY
            + "\">@font-face{font-family:'" + UI_FONT_FAMILY + "';src:url('" + UI_FONT_PATH + "') format('truetype')}</style>";
    private static final Pattern HTML_HEAD = Pattern.compile("<head\\b[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final String TRANSPARENT_PAGE_STYLE =
            "<style>html,body{background:transparent!important}"
                    + "#app-splash,#root>.h-screen.w-screen.bg-transparent{display:none!important}</style>";

    private final String token = RandomUtil.randomUuid();
    private final FoliaArchive archive;
    private final byte[] obsPage;
    private final HttpServer server;
    private final ExecutorService requests = Executors.newFixedThreadPool(6);
    private volatile byte[] config;
    private volatile byte[] clock;
    private volatile byte[] audio;
    private volatile boolean active = true;

    // 准备透明渲染页面并启动监听回环地址的 HTTP 服务
    FoliaObsSource(FoliaArchive archive) throws IOException {
        this.archive = archive;
        obsPage = createObsPage(archive);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::handle);
        server.setExecutor(requests);
        server.start();
    }

    // 获取包含实际监听端口的本机服务地址
    String getOrigin() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    // 生成带访问令牌的 Folia 浏览器入口地址
    String getPageUrl() {
        return getOrigin() + "/obs?obs=1&token=" + token;
    }

    // 保存浏览器待接收的最新歌词和主题配置事件
    void updateConfig(JSONObject payload) {
        config = event("config", payload);
    }

    // Folia 使用自己的高频时钟，LightMusic 发送时间锚点用于播放、暂停和跳转
    void updateClock(double time, double duration, double speed, double offset, boolean playing) {
        clock = event("clock", JSONObject.of("currentTime", time, "duration", duration, "playbackRate", speed,
                "lyricOffsetMs", -offset * 1000, "playerState", playing ? "PLAYING" : "PAUSED",
                "sentAtMs", System.currentTimeMillis()));
    }

    // 将分贝频谱归一化为 Folia 浏览器源接收的 0–255 能量
    void updateAudio(float[] magnitudes, int threshold) {
        int[] values = new int[magnitudes.length];
        for (int i = 0; i < magnitudes.length; i++) {
            double unit = (magnitudes[i] - threshold) / Math.max(1, -30 - threshold);
            values[i] = (int) Math.round(255 * MathUtil.clamp(unit, 0, 1));
        }
        double bass = band(values, 20, 150);
        double lowMid = band(values, 150, 400);
        double mid = band(values, 400, 1200);
        double vocal = band(values, 1000, 3500);
        double treble = band(values, 3500, 12000);
        audio = event("audio", JSONObject.of("audioPower", (bass + lowMid) / 2, "spectrum", values,
                "bands", JSONObject.of("bass", bass, "lowMid", lowMid, "mid", mid, "vocal", vocal, "treble", treble),
                "sentAtMs", System.currentTimeMillis()));
    }

    // 计算指定频率区间内的平均频谱能量
    private static double band(int[] spectrum, double lowHz, double highHz) {
        // 与播放器的频谱处理使用相同的 44.1 kHz 采样基准
        double binsPerHz = spectrum.length / 22050.0;
        int first = (int) (lowHz * binsPerHz), last = (int) (highHz * binsPerHz);
        int total = 0;
        for (int i = first; i <= last; i++) total += spectrum[i];
        return (double) total / (last - first + 1);
    }

    // 验证页面和事件请求的访问令牌，并为本地浏览器提供静态资源
    private void handle(HttpExchange exchange) throws IOException {
        try {
            if (!"GET".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            exchange.getResponseHeaders().set("Referrer-Policy", "no-referrer");
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/obs/events") || path.equals("/obs")) {
                String query = exchange.getRequestURI().getRawQuery();
                if (query == null || !Arrays.asList(query.split("&")).contains("token=" + token)) {
                    exchange.sendResponseHeaders(403, -1);
                    return;
                }
                if (path.equals("/obs/events")) {
                    sendEvents(exchange);
                    return;
                }
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
                exchange.sendResponseHeaders(200, obsPage.length);
                exchange.getResponseBody().write(obsPage);
                return;
            }
            if (path.equals(UI_FONT_PATH) && uiFont.length > 0) {
                exchange.getResponseHeaders().set("Content-Type", "font/ttf");
                exchange.sendResponseHeaders(200, uiFont.length);
                exchange.getResponseBody().write(uiFont);
                return;
            }
            JSONObject entry = archive.find(path.substring(1));
            if (entry == null) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            exchange.getResponseHeaders().set("Content-Type", contentType(path));
            exchange.sendResponseHeaders(200, entry.getLongValue("size"));
            archive.write(entry, exchange.getResponseBody());
        } finally {
            exchange.close();
        }
    }

    // 加载网页脚本前声明界面字体，并隐藏默认背景和连接提示
    private byte[] createObsPage(FoliaArchive archive) throws IOException {
        ByteArrayOutputStream html = new ByteArrayOutputStream();
        archive.write(archive.find("index.html"), html);
        Matcher head = HTML_HEAD.matcher(new String(html.toByteArray(), StandardCharsets.UTF_8));
        if (!head.find()) throw new IOException("Folia OBS page is missing its HTML head");
        String styles = TRANSPARENT_PAGE_STYLE + (uiFont.length == 0 ? "" : UI_FONT_STYLE);
        return head.replaceFirst("$0" + styles).getBytes(StandardCharsets.UTF_8);
    }

    // 向事件流发送更新后的配置、时钟和频谱，并定期发送心跳
    private void sendEvents(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "text/event-stream; charset=utf-8");
        exchange.sendResponseHeaders(200, 0);
        OutputStream out = exchange.getResponseBody();
        byte[] heartbeat = ": connected\n\n".getBytes(StandardCharsets.UTF_8);
        byte[] lastConfig = null, lastClock = null, lastAudio = null;
        long lastWrite = 0;
        try {
            while (active) {
                byte[] nextConfig = config, nextClock = clock, nextAudio = audio;
                long now = System.nanoTime();
                if (nextConfig != lastConfig || nextClock != lastClock || nextAudio != lastAudio
                        || now - lastWrite > 1_000_000_000L) {
                    if (nextConfig != lastConfig && nextConfig != null) out.write(nextConfig);
                    if (nextClock != lastClock && nextClock != null) out.write(nextClock);
                    if (nextAudio != lastAudio && nextAudio != null) out.write(nextAudio);
                    out.write(heartbeat);
                    out.flush();
                    lastWrite = now;
                    lastConfig = nextConfig;
                    lastClock = nextClock;
                    lastAudio = nextAudio;
                }
                Thread.sleep(25);
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    // 将事件名和 JSON 数据编码成浏览器可读取的 SSE 消息
    private static byte[] event(String name, JSONObject payload) {
        return ("event: " + name + "\ndata: " + payload.toJSONString() + "\n\n").getBytes(StandardCharsets.UTF_8);
    }

    // 根据资源文件的扩展名确定响应的媒体类型
    private static String contentType(String path) {
        switch (path.substring(path.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT)) {
            case "html":
                return "text/html; charset=utf-8";
            case "js":
                return "application/javascript; charset=utf-8";
            case "css":
                return "text/css; charset=utf-8";
            case "json":
                return "application/json";
            case "svg":
                return "image/svg+xml";
            case "png":
                return "image/png";
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "webp":
                return "image/webp";
            case "woff":
                return "font/woff";
            case "woff2":
                return "font/woff2";
            case "wasm":
                return "application/wasm";
            default:
                return "application/octet-stream";
        }
    }

    // 结束事件推送并停止 HTTP 服务和请求线程池
    @Override
    public void close() {
        active = false;
        server.stop(0);
        requests.shutdownNow();
    }
}
