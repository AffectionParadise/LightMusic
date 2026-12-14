package net.doge.util;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.ImageUtil;
import net.doge.infra.io.FileUtil;
import net.doge.platform.KeyUtil;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.PageUtil;
import net.doge.util.core.RandomUtil;
import net.doge.util.core.VersionUtil;
import net.doge.util.core.async.AsyncUtil;
import net.doge.util.core.collection.ArrayUtil;
import net.doge.util.core.collection.ListUtil;
import net.doge.util.core.collection.MapUtil;
import net.doge.util.core.json.JsonUtil;
import net.doge.util.core.text.CharUtil;
import net.doge.util.core.text.HtmlUtil;
import net.doge.util.core.text.LangUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.time.TimeUtil;
import net.doge.util.media.DurationUtil;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

// 检查迁移后工具函数的边界、缓存淘汰和并发日期转换。
public final class UtilityChecks {
    public static void main(String[] args) throws Exception {
        checkParsing();
        checkCollections();
        checkRendering();
        checkFiles();
        checkEncodings();
        if (!"音乐".equals(StringUtil.trimStringWith(" -音乐- ", ' ', '-'))) throw new AssertionError("Trim");
        if (ArrayUtil.removeLastEmpty(new String[]{"A", null}).length != 1
                || ArrayUtil.removeFirstEmpty(new String[]{"", "B"}).length != 1)
            throw new AssertionError("Trim array");

        Map<String, Integer> cache = MapUtil.lruCache(2);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.get("a");
        cache.put("c", 3);
        if (cache.size() != 2 || cache.containsKey("b")) throw new AssertionError("LRU access order");

        String[] days = {"2000-02-29", "2024-12-31", "2025-01-01", "2013-03-04"};
        IntStream.range(0, 1000).parallel().forEach(i -> {
            String day = days[i % days.length];
            long ms = TimeUtil.dateToMs(day);
            if (!day.equals(TimeUtil.msToDate(ms)) || !day.substring(5).equals(TimeUtil.msToShortDate(ms))
                    || !TimeUtil.msToDatetime(ms).equals(day + " 00:00:00"))
                throw new AssertionError("Date conversion " + day);
        });
    }

    // 外部数据的缺项、混合格式和高精度时间。
    private static void checkParsing() {
        if (DurationUtil.toSeconds("03:15.500") != 195.5 || DurationUtil.toSeconds("1:02:03.5") != 3723.5
                || DurationUtil.chineseToSeconds("时长：1小时3.5秒") != 3603.5
                || DurationUtil.chineseToSeconds("未知") != 0 || DurationUtil.toSeconds(null) != 0
                || !"00:00".equals(DurationUtil.format(-1))) throw new AssertionError("Duration");
        if (!"[00:00.0001]".equals(DurationUtil.formatToLyricTime(0.0001))
                || DurationUtil.lyricTimeToSeconds("[01:01:005]") != 61.005
                || DurationUtil.lyricTimeToSeconds("[broken]") != 0
                || !DurationUtil.formatToLyricTime(Double.NaN).isEmpty()) throw new AssertionError("Lyric time");
        if (TimeUtil.dateToMs("2023-02-29") != -1 || TimeUtil.dateToMs("2024-02-29?") != -1
                || TimeUtil.strToPhrase(null) != null) throw new AssertionError("Invalid date");
        if (LangUtil.compareName(null, null) != 0 || LangUtil.parseNumber("1.25W+") != 12500
                || LangUtil.parseNumber("1,234") != 1234 || LangUtil.parseNumber("1.001K") != 1001
                || LangUtil.parseNumber("暂无") != 0 || !"1.5 万".equals(LangUtil.formatNumber(15000)))
            throw new AssertionError("Counts");
        if (!VersionUtil.isGreaterVersion("1.23456789123", "1.2") || VersionUtil.isGreaterVersion("1.0.0", "1")
                || VersionUtil.isGreaterVersion("1.bad", "1.0")) throw new AssertionError("Version");
        if (!"A & B\nC".equals(HtmlUtil.strip("A &amp; B<br>C")) || !"音乐🎵!".equals(StringUtil.fixEncoding("音乐🎵!")))
            throw new AssertionError("Text");
        StringBuilder deep = new StringBuilder();
        for (int i = 0; i < 4000; i++) deep.append("<div>");
        if (!"X".equals(HtmlUtil.strip(deep.append("X").toString()))) throw new AssertionError("Nested HTML");
        if (!CharUtil.isChineseCharacter(0x20000) || !new String(Character.toChars(0x20000)).equals(KeyUtil.toStr(0x01020000)))
            throw new AssertionError("Supplementary characters");
        if (!RandomUtil.randomString(24, "aB0").matches("[aB0]{24}")) throw new AssertionError("Alphabet");
    }

    // 空值、重复项及队列取消必须保持原有顺序和结果语义。
    private static void checkCollections() {
        if (ListUtil.indexOf(Arrays.asList(null, "a"), "a") != 1 ||
                !ListUtil.joinAll(Arrays.asList(Arrays.asList(1, 2, 4), null, Arrays.asList(3, 1)))
                        .equals(Arrays.asList(1, 3, 2, 4))) throw new AssertionError("Lists");
        if (ArrayUtil.indexOf(new byte[]{1}, new byte[0]) != 0 || PageUtil.totalPage(-1, 10) != 0
                || PageUtil.totalPage(Integer.MAX_VALUE, 2) != 1073741824) throw new AssertionError("Bounds");
        JSONArray values = JSONArray.parseArray("[null,1,{}, {\"id\":null}, {\"id\":2}]");
        if (!JsonUtil.hasObject(values, "id", null) || JsonUtil.findObject(values, "id", 2) == null
                || JsonUtil.hasObject(null, "id", 2)) throw new AssertionError("JSON lookup");
        JSONObject item = JSONObject.parseObject("{\"tags\":[null,\"rock\",{\"tagName\":\"pop\"},{\"name\":\"乐队\"}]}");
        if (!"rock、pop、乐队".equals(SdkUtil.parseTag(item))) throw new AssertionError("Mixed tags");
        ThreadPoolExecutor executor = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new LinkedBlockingQueue<>());
        try {
            FutureTask<?> queued = new FutureTask<>(() -> {
            }, null);
            executor.getQueue().add(queued);
            AsyncUtil.clearBlockingQueue(executor);
            if (!queued.isCancelled()) throw new AssertionError("Queued future still waiting");
        } finally {
            executor.shutdownNow();
        }
        ScheduledThreadPoolExecutor scheduled = new ScheduledThreadPoolExecutor(1);
        try {
            java.util.concurrent.Future<?> delayed = scheduled.schedule(() -> {
            }, 1, TimeUnit.DAYS);
            AsyncUtil.clearBlockingQueue(scheduled);
            if (!delayed.isCancelled()) throw new AssertionError("Delayed task still waiting");
        } finally {
            scheduled.shutdownNow();
        }
    }

    // 非方形区域的偏移、像素顺序和颜色环绕。
    private static void checkRendering() {
        BufferedImage image = new BufferedImage(5, 3, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 3; y++) for (int x = 0; x < 5; x++) image.setRGB(x, y, 5 * y + x);
        if (!Arrays.equals(ImageUtil.toPixels(image, 1, 1, 3, 2), new int[]{6, 7, 8, 11, 12, 13}))
            throw new AssertionError("Pixel region");
        if (!Color.RED.equals(ColorUtil.hsvToColor(360, 100, 100))
                || !new Color(0, 0, 255, 100).equals(ColorUtil.rotate(new Color(255, 0, 0, 100), -480)))
            throw new AssertionError("Hue and alpha");
    }

    // 文件头检查应跳过 UTF-8 BOM 和空白。
    private static void checkFiles() throws Exception {
        if (!"song.lrc".equals(FileUtil.replaceSuffix(new File("song"), "lrc").getName())
                || !"a.b.lrc".equals(FileUtil.replaceSuffix(new File("a.b.mp3"), ".lrc").getName())
                || !".music.lrc".equals(FileUtil.replaceSuffix(new File(".music"), "lrc").getName())
                || !"1.5 K".equals(FileUtil.getUnitString(1536))) throw new AssertionError("File utilities");
        Path sample = Files.createTempFile("utility", ".json");
        try {
            Files.write(sample, "\uFEFF \n {\"标题\":1}".getBytes(StandardCharsets.UTF_8));
            if (!FileUtil.startsWithLeftBrace(sample.toFile())) throw new AssertionError("JSON prefix");
            if (!StandardCharsets.UTF_8.equals(FileUtil.getCharset(sample.toFile()))) throw new AssertionError("UTF-8 BOM");
        } finally {
            Files.deleteIfExists(sample);
        }
    }
    // BOM、旧歌词编码、截断边界及探测后原文件不变。
    private static void checkEncodings() throws Exception {
        Path file = Files.createTempFile("歌词 sample", ".lrc");
        try {
            for (String name : new String[]{"UTF-8", "UTF-16LE", "UTF-16BE", "UTF-32LE", "UTF-32BE", "GB18030", "Shift_JIS"}) {
                String text = name.equals("Shift_JIS") ? "[00:01.23]あなたがわたしのそばにいてくれるだけで世界が七色に染まっていく"
                        : "[00:01.23]我和我的祖国，一刻也不能分割。春天的风和温柔的阳光";
                String source = (name.startsWith("UTF-") ? "\uFEFF" : "") + text;
                byte[] raw = source.getBytes(java.nio.charset.Charset.forName(name));
                Files.write(file, raw);
                var detected = FileUtil.getCharset(file.toFile());
                if (!text.equals(FileUtil.readStr(file.toFile(), detected)) || !Arrays.equals(raw, Files.readAllBytes(file)))
                    throw new AssertionError(name + " -> " + detected);
            }
            for (String text : new String[]{"", "abc", "a".repeat(65535) + "音乐"}) {
                Files.writeString(file, text);
                if (!FileUtil.getCharset(file.toFile()).equals(StandardCharsets.UTF_8)) throw new AssertionError("UTF-8");
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
