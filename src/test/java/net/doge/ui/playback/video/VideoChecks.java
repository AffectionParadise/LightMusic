package net.doge.ui.playback.video;

import net.doge.catalog.detail.ResourceDetails;
import net.doge.catalog.detail.VideoSource;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.source.MediaRequest;
import net.doge.ui.playback.PlaybackProgress;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

// 不依赖桌面或网络的显示器、地址解析、字幕与独立播放顺序检查。
public final class VideoChecks {
    public static void main(String[] args) throws Exception {
        Rectangle main = new Rectangle(0, 0, 1440, 840);
        Rectangle left = new Rectangle(-1920, -250, 1920, 1040);
        Rectangle window = new Rectangle(-1450, -40, 900, 600);
        check(VideoScreen.restore(window, main, main, left).equals(window), "negative origin");
        check(main.contains(VideoScreen.restore(window, main, main)), "removed display");
        check(main.equals(VideoScreen.restore(new Rectangle(0, 0, 3840, 2160), main, main)), "DPI shrink");
        SwingUtilities.invokeAndWait(VideoChecks::queue);
        resolve();
        subtitles();
        frames();
        check("--:--".equals(PlaybackProgress.endTime(0, 0, false)), "unknown duration");
        check("−00:05".equals(PlaybackProgress.endTime(65, 60, false)), "remaining time");
        check("01:05".equals(PlaybackProgress.endTime(65, 60, true)), "total time");
    }

    // 打开后来源列表允许销毁，缺少 MV 的行不会代替首选项。
    private static void queue() {
        DefaultListModel<Object> rows = new DefaultListModel<>();
        NetMusicInfo song = new NetMusicInfo();
        song.setMvId("first");
        NetMvInfo second = new NetMvInfo();
        second.setId("second");
        rows.addElement(song);
        rows.addElement(new NetMusicInfo());
        rows.addElement(second);
        JList<Object> list = new JList<>(rows);
        list.setSelectedIndex(1);
        check(!VideoQueue.capture(list).hasNext(), "no video");
        list.setSelectedIndex(0);
        VideoQueue queue = VideoQueue.capture(list);
        rows.clear();
        second.setId("changed");
        check("first".equals(queue.next().item.getId()), "selected MV");
        check("second".equals(queue.next().item.getId()) && !queue.hasNext(), "frozen order");
    }

    // 不允许远程解析结果把本地文件伪装成网络媒体。
    private static void resolve() {
        NetMvInfo source = new NetMvInfo();
        source.setId("stable");
        source.setDuration(30d);
        String[] address = {"https://example.invalid/video with space.mp4"};
        ResourceDetails service = (ResourceDetails) Proxy.newProxyInstance(ResourceDetails.class.getClassLoader(),
                new Class<?>[]{ResourceDetails.class}, (proxy, method, args) -> {
                    check("fillMvInfo".equals(method.getName()), "unexpected call");
                    MediaRequest request = (MediaRequest) args[1];
                    check(!request.download() && request.quality == 2, "request quality");
                    ((NetMvInfo) args[0]).setPlayUrl(address[0]);
                    return null;
                });
        VideoSource stream = VideoSource.resolve(service, source, null, 2);
        check(stream.uri.toASCIIString().contains("%20") && !source.hasPlayUrl() && !stream.item.hasPlayUrl(), "isolated address");
        check(stream.cacheKey() != null, "plain video key");
        address[0] = "https://example.invalid/v.mp4?token=short";
        check(VideoSource.resolve(service, source, null, 2).cacheKey() == null, "temporary URL");
        address[0] = "https://example.invalid/stream.m3u8";
        check(VideoSource.resolve(service, source, null, 2).cacheKey() == null, "segmented stream");
        for (String invalid : new String[]{"file:///etc/test", "ftp://example.invalid/v", "https://user:secret@example.invalid/v"}) {
            address[0] = invalid;
            try {
                VideoSource.resolve(service, source, null, 2);
                throw new AssertionError("unexpected scheme");
            } catch (IllegalArgumentException expected) {
                check(!expected.getMessage().contains("secret"), "credentials");
            }
        }
    }

    private static void subtitles() throws Exception {
        Path file = Files.createTempFile("video-cue", ".vtt");
        try {
            String text = "\ufeffWEBVTT\n\n00:02.000 --> 00:03.000 align:start\n第二句\n\n1\n"
                    + "00:00:00,250 --> 00:00:01,000\nHello\n第一句";
            Files.write(file, text.getBytes(StandardCharsets.UTF_8));
            SubtitleTrack track = SubtitleTrack.read(file);
            check(track.at(250).equals("Hello\n第一句") && track.at(1000).isEmpty(), "SRT boundary");
            check(track.at(2999).equals("第二句") && track.at(249).isEmpty(), "WebVTT and backward seek");
            Files.write(file, "00:03.000 --> 00:01.000\nwrong".getBytes(StandardCharsets.UTF_8));
            try {
                SubtitleTrack.read(file);
                throw new AssertionError("bad interval");
            } catch (IOException expected) {
                check(expected.getMessage() != null, "parse failure");
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }

    // 模拟 EDT 忙碌和分辨率切换，确认待绘制队列不积压、不覆盖仍在使用的上一帧。
    private static void frames() {
        VideoFrames video = new VideoFrames();
        int[] notifications = {0};
        video.onFrame(() -> notifications[0]++);
        video.copy(IntBuffer.wrap(new int[]{1, 2, 0, 3, 4, 0}), 2, 2);
        BufferedImage front = video.take(null);
        check((front.getRGB(0, 1) & 0xffffff) == 3, "row stride");
        for (int i = 10; i < 80; i++) video.copy(IntBuffer.wrap(new int[]{i, i, i, i}), 2, 2);
        check(notifications[0] == 2, "redundant repaint");
        check((front.getRGB(1, 1) & 0xffffff) == 4, "overwrote displayed frame");
        BufferedImage next = video.take(front);
        check((next.getRGB(1, 1) & 0xffffff) == 79, "stale frame");
        check(video.take(next) == null, "duplicate frame");
        video.copy(IntBuffer.wrap(new int[]{5, 6, 7}), 3, 1);
        check(video.take(next).getWidth() == 3, "resolution change");
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
