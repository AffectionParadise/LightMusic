package net.doge.ui.lyrics.folia;

import net.doge.lyrics.LyricType;
import net.doge.lyrics.Statement;
import net.doge.playback.MetaMusicInfo;
import net.doge.ui.lyrics.LyricListStyle;
import org.cef.CefApp;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// 在独立的工作目录启动实际 Folia 浏览器。只复制原生二进制，绝不读取用户的浏览器配置。
public final class ChromiumChecks {
    private static JFrame frame;
    private static FoliaLyricPanel panel;

    public static void main(String[] args) throws Exception {
        Path source = Path.of(System.getProperty("lightmusic.root"), "resource/folia/chromium");
        Path destination = Path.of("resource/folia/chromium");
        if (Files.isDirectory(source) && !Files.exists(destination)) {
            try (var paths = Files.walk(source)) {
                for (Path path : paths.toList()) {
                    Path target = destination.resolve(source.relativize(path));
                    if (Files.isDirectory(path)) Files.createDirectories(target);
                    else Files.copy(path, target);
                }
            }
        }
        try {
            SwingUtilities.invokeAndWait(() -> {
                frame = new JFrame();
                panel = new FoliaLyricPanel();
                frame.setContentPane(panel);
                frame.setSize(640, 400);
                frame.setVisible(true);
            });
            render(LyricListStyle.SONNET);
            render(LyricListStyle.TEMPERA);
            SwingUtilities.invokeAndWait(() -> frame.setVisible(false));
            SwingUtilities.invokeAndWait(() -> frame.setVisible(true));
            render(LyricListStyle.SONNET);
        } finally {
            SwingUtilities.invokeAndWait(() -> frame.dispose());
            if (CefApp.getState() == CefApp.CefAppState.INITIALIZED) CefApp.getInstance().dispose();
        }
    }

    // 直接采样离屏浏览器子组件，排除空白画面、占位标签和静止帧。
    private static void render(LyricListStyle style) throws Exception {
        MetaMusicInfo track = new MetaMusicInfo();
        track.setName("Test");
        track.setArtist("LightMusic");
        track.setAlbumName("Demo");
        track.setDuration(90);
        SwingUtilities.invokeAndWait(() -> {
            panel.updateTrack(style, List.of(new Statement(0, "LightMusic", "音乐"),
                    new Statement(4, "Hello world", "你好"), new Statement(12, "Demo")), LyricType.TRANSLATION,
                    track, Color.WHITE, Color.CYAN);
            panel.updatePosition(0, 1, 0, false);
        });
        Set<Integer> frames = new HashSet<>();
        for (int i = 0; i < 100 && frames.size() < 6; i++) {
            Thread.sleep(150);
            double time = (i * .18) % 10;
            SwingUtilities.invokeAndWait(() -> {
                panel.updatePosition(time, 1.2, 0, true);
                if (panel.getComponentCount() < 2) return;
                Component browser = panel.getComponent(1);
                if (!browser.isShowing()) return;
                BufferedImage image = new BufferedImage(640, 400, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = image.createGraphics();
                browser.paint(g);
                g.dispose();
                int hash = 1, count = 0;
                for (int y = 0; y < 400; y += 3) for (int x = 0; x < 640; x += 3) {
                    int pixel = image.getRGB(x, y);
                    if ((pixel >>> 24) > 8) count++;
                    hash = hash * 31 + pixel;
                }
                if (count > 60) frames.add(hash);
            });
        }
        System.out.println(style + " frames=" + frames.size());
        if (frames.size() < 6) throw new AssertionError("No moving OSR image");
    }
}
