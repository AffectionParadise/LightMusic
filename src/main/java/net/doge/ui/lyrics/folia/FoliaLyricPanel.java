package net.doge.ui.lyrics.folia;

import com.alibaba.fastjson2.JSONObject;
import me.friwi.jcefmaven.CefAppBuilder;
import net.doge.app.GlobalExecutors;
import net.doge.i18n.I18n;
import net.doge.infra.image.ImageConstants;
import net.doge.infra.image.ImageFiles;
import net.doge.infra.image.ImageUtil;
import net.doge.infra.io.FileUtil;
import net.doge.infra.log.LogUtil;
import net.doge.lyrics.LyricType;
import net.doge.lyrics.Statement;
import net.doge.platform.SimplePath;
import net.doge.playback.MetaMusicInfo;
import net.doge.ui.lyrics.LyricListStyle;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.util.core.crypto.CryptoUtil;
import org.cef.CefApp;
import org.cef.CefBrowserSettings;
import org.cef.CefClient;
import org.cef.CefSettings;
import org.cef.browser.CefBrowser;
import org.cef.browser.CefFrame;
import org.cef.browser.CefSwingOsrBrowser;
import org.cef.callback.CefContextMenuParams;
import org.cef.callback.CefMenuModel;
import org.cef.handler.CefContextMenuHandlerAdapter;
import org.cef.handler.CefLifeSpanHandlerAdapter;
import org.cef.handler.CefLoadHandlerAdapter;
import org.cef.handler.CefRequestHandlerAdapter;
import org.cef.network.CefRequest;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * 承载透明的 Folia 歌词画布，并在面板显示期间同步播放数据
 */
public class FoliaLyricPanel extends CustomPanel {
    private static CefApp chromium;
    private static final String LOADING_CARD = "loading";
    private static final String BROWSER_CARD = "browser";
    private static final int COVER_MAX_EDGE = 640;
    private static final long CLOCK_UPDATE_INTERVAL_NANOS = 400_000_000L;
    private static final double CLOCK_DRIFT_SECONDS = .04;
    private static final long CLOCK_STALL_TIMEOUT_NANOS = 150_000_000L;

    private final CardLayout cards;
    private final CustomLabel status = new CustomLabel();
    private Component browserView;
    private CefClient client;
    private volatile FoliaObsSource source;
    private int generation;
    private boolean browserReady;
    private boolean trackLoading;
    private JSONObject config;
    private LyricListStyle lastStyle;
    private List<Statement> lastLines;
    private LyricType lastLyricType;
    private ThemeColors lastPalette;
    private Color lastForeground;
    private Color lastAccent;
    private BufferedImage lastCover;
    private String coverUrl;
    private double lastDuration;
    private double lastTime, lastSpeed, lastOffset;
    private boolean lastPlaying;
    private long lastClockNanos, lastSampleNanos;
    private double clockAnchor;

    // 初始化透明占位并根据面板可见性启停渲染器
    private final Runnable fallback;

    public FoliaLyricPanel() {
        this(null);
    }

    public FoliaLyricPanel(Runnable fallback) {
        super(new CardLayout());
        this.fallback = fallback;
        cards = (CardLayout) getLayout();
        status.setFocusable(false);
        status.setHorizontalAlignment(CustomLabel.LEADING);
        status.setVerticalAlignment(CustomLabel.TOP);
        status.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        add(status, LOADING_CARD);
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0) return;
            if (isShowing()) start();
            else stop();
        });
    }

    // 只更新提示标签，不遍历 Chromium 自己管理的控件树
    public void refreshStatus() {
        status.setFont(Fonts.NORMAL);
        status.refreshLocalizedText();
    }

    // 仅重载可见的歌词渲染器，继续使用当前时间轴
    public void refreshFont() {
        if (!isShowing()) return;
        stop();
        start();
    }

    // 切歌期间保留 Chromium 连接，并暂时显示透明占位
    public void setTrackLoading(boolean loading) {
        if (trackLoading == loading) return;
        trackLoading = loading;
        if (browserReady) cards.show(this, loading ? LOADING_CARD : BROWSER_CARD);
    }

    // 背景画布仅负责渲染，不参与鼠标命中测试
    @Override
    public boolean contains(int x, int y) {
        return false;
    }

    // 在样式、歌词、字幕、时长、配色或专辑封面变化时重新发送配置
    public void updateTrack(LyricListStyle style, List<Statement> lines, LyricType lyricType, MetaMusicInfo track,
                            Color foreground, Color accent) {
        double duration = finite(track.getDuration());
        BufferedImage cover = null;
        if (style.usesCover()) {
            cover = track.getAlbumImage();
            if (cover == null) cover = ImageConstants.DEFAULT_IMG;
        }
        boolean coverChanged = cover != lastCover;
        if (lastPalette == ThemeManager.target() && style == lastStyle && lines == lastLines && lyricType == lastLyricType
                && Objects.equals(foreground, lastForeground) && Objects.equals(accent, lastAccent)
                && duration == lastDuration && !coverChanged) return;
        lastStyle = style;
        lastLines = lines;
        lastLyricType = lyricType;
        lastPalette = ThemeManager.target();
        lastForeground = foreground;
        lastAccent = accent;
        lastDuration = duration;
        status.setForeground(foreground);
        String id = Integer.toHexString(Objects.hash(track.getName(), track.getArtist(), track.getAlbumName()));
        config = FoliaTimeline.config(style, lines, lyricType, duration, id, track.getName(), track.getArtist(), track.getAlbumName(),
                I18n.getConfiguredLanguageTag(), foreground, accent);
        if (coverChanged) {
            lastCover = cover;
            coverUrl = null;
            if (cover != null) loadCoverUrl(cover);
        } else if (coverUrl != null) config.put("coverUrl", coverUrl);
        if (source != null) {
            source.updateConfig(config);
            publishClock();
        }
    }

    // 在图片线程池中编码封面，完成后仅更新仍在使用这张封面的歌词配置
    private void loadCoverUrl(BufferedImage cover) {
        CompletableFuture.supplyAsync(() -> {
            int edge = Math.max(cover.getWidth(), cover.getHeight());
            BufferedImage preview = edge > COVER_MAX_EDGE ? ImageUtil.scale(cover, (double) COVER_MAX_EDGE / edge) : cover;
            byte[] png = ImageFiles.toBytes(preview != null ? preview : cover);
            return "data:image/png;base64," + CryptoUtil.base64Encode(png);
        }, GlobalExecutors.imageExecutor).whenComplete((url, error) -> SwingUtilities.invokeLater(() -> {
            if (cover != lastCover) return;
            if (error != null) {
                LogUtil.error("生成歌词场景专辑封面", error);
                return;
            }
            coverUrl = url;
            config.put("coverUrl", url);
            if (source != null) source.updateConfig(config);
        }));
    }

    // 浏览器尚在初始化时也保留最新的播放位置
    public void updatePosition(double time, double speed, double offset, boolean playing) {
        time = finite(time);
        offset = finite(offset);
        speed = speed > 0 && Double.isFinite(speed) ? speed : 1;
        long now = System.nanoTime();
        boolean timeChanged = time != lastTime;
        boolean backwards = time < lastTime;
        if (timeChanged) lastSampleNanos = now;
        playing = playing && (timeChanged || lastPlaying && now - lastSampleNanos < CLOCK_STALL_TIMEOUT_NANOS);
        boolean changed = playing != lastPlaying || speed != lastSpeed || offset != lastOffset;
        if (!changed && !timeChanged) return;
        lastTime = time;
        lastSpeed = speed;
        lastOffset = offset;
        lastPlaying = playing;

        // 浏览器逐帧推算播放时间。忽略播放器轮询与 Swing 定时器之间的小幅抖动。
        long elapsed = now - lastClockNanos;
        double expected = clockAnchor + elapsed * 1e-9 * speed;
        if (!changed && playing && !backwards && elapsed < CLOCK_UPDATE_INTERVAL_NANOS
                && Math.abs(time - expected) < CLOCK_DRIFT_SECONDS) return;
        publishClock();
    }

    private void publishClock() {
        if (source == null) return;
        lastClockNanos = System.nanoTime();
        clockAnchor = lastTime;
        source.updateClock(lastTime, lastDuration, lastSpeed, lastOffset, lastPlaying);
    }

    private static double finite(double value) {
        return Double.isFinite(value) ? value : 0;
    }

    // 将 GStreamer 的频谱发送给原版渲染器的音频响应层
    public void updateAudio(float[] magnitudes, int threshold) {
        FoliaObsSource current = source;
        if (current != null && magnitudes.length > 0) current.updateAudio(magnitudes, threshold);
    }

    // 只在 Folia 歌词面板实际可见时启动 Chromium 和本机浏览器源
    private void start() {
        int request = ++generation;
        status.setText("");
        CompletableFuture.supplyAsync(() -> {
            try {
                FoliaArchive archive = FoliaArchive.loadEmbedded();
                getChromium();
                return archive;
            } catch (Exception | LinkageError error) {
                throw new CompletionException(error);
            }
        }).whenComplete((archive, error) -> SwingUtilities.invokeLater(() -> {
            if (request != generation || !isShowing()) return;
            if (error != null) {
                reportFailure(error.getCause());
                return;
            }
            try {
                openBrowser(archive);
            } catch (Exception | LinkageError failure) {
                stop();
                reportFailure(failure);
            }
        }));
    }

    // 初始化并复用支持透明离屏渲染的 Chromium 实例
    private static synchronized CefApp getChromium() throws Exception {
        if (chromium == null) {
            CefAppBuilder builder = new CefAppBuilder();
            String foliaPath = FileUtil.resolvePath(SimplePath.RESOURCE_PATH, "folia");
            builder.setInstallDir(new File(foliaPath, "chromium"));
            List<String> mirrors = new ArrayList<>(builder.getMirrors());
            Collections.reverse(mirrors);
            builder.setMirrors(mirrors);
            // 隔离 Chromium 配置目录，避免与系统中的其他 CEF 应用共用进程锁
            builder.getCefSettings().root_cache_path = FileUtil.resolveAbsolutePath(foliaPath, "profile");
            CefSettings settings = builder.getCefSettings();
            settings.windowless_rendering_enabled = true;
            settings.background_color = settings.new ColorType(0, 0, 0, 0);
            chromium = builder.build();
        }
        return chromium;
    }

    // 启动本机浏览器源并创建离屏浏览器
    private void openBrowser(FoliaArchive archive) throws Exception {
        source = new FoliaObsSource(archive);
        if (config != null) source.updateConfig(config);
        publishClock();
        String page = source.getPageUrl();
        client = getChromium().createClient();
        client.addRequestHandler(new CefRequestHandlerAdapter() {
            // 只允许本机歌词页和 LIZI 样式的沙箱内嵌文档
            @Override
            public boolean onBeforeBrowse(CefBrowser browser, CefFrame frame, CefRequest request,
                                          boolean userGesture, boolean redirect) {
                return frame.isMain() ? !page.equals(request.getURL()) : !"about:srcdoc".equals(request.getURL());
            }
        });
        client.addLifeSpanHandler(new CefLifeSpanHandlerAdapter() {
            // 阻止渲染页面打开额外的浏览器窗口
            @Override
            public boolean onBeforePopup(CefBrowser browser, CefFrame frame, String targetUrl, String targetFrameName) {
                return true;
            }
        });
        int request = generation;
        client.addLoadHandler(new CefLoadHandlerAdapter() {
            // 主页面成功加载后显示画布，HTTP 错误时释放浏览器
            @Override
            public void onLoadEnd(CefBrowser browser, CefFrame frame, int statusCode) {
                if (!frame.isMain() || !page.equals(frame.getURL())) return;
                SwingUtilities.invokeLater(() -> {
                    if (request != generation || !isShowing()) return;
                    if (statusCode >= 400) {
                        stop();
                        reportFailure(new IllegalStateException("HTTP " + statusCode));
                    } else {
                        browserReady = true;
                        if (!trackLoading) cards.show(FoliaLyricPanel.this, BROWSER_CARD);
                    }
                });
            }

            // 遇到主页面加载失败时显示错误，忽略主动取消的加载
            @Override
            public void onLoadError(CefBrowser browser, CefFrame frame, ErrorCode code, String text, String url) {
                if (!frame.isMain() || code == ErrorCode.ERR_ABORTED) return;
                SwingUtilities.invokeLater(() -> {
                    if (request != generation) return;
                    stop();
                    reportFailure(new IllegalStateException(code + ": " + text));
                });
            }
        });
        client.addContextMenuHandler(new CefContextMenuHandlerAdapter() {
            // 清空 Chromium 的默认右键菜单
            @Override
            public void onBeforeContextMenu(CefBrowser browser, CefFrame frame, CefContextMenuParams params, CefMenuModel model) {
                model.clear();
            }
        });
        CefBrowserSettings browserSettings = new CefBrowserSettings();
        browserSettings.windowless_frame_rate = 60;
        CefSwingOsrBrowser browser = new CefSwingOsrBrowser(client, page, browserSettings);
        browserView = browser.getUIComponent();
        add(browserView, BROWSER_CARD);
        // 隐藏的卡片也要完成布局，确保 Chromium 能以当前窗口尺寸生成首帧
        doLayout();
        browser.createImmediately();
    }

    // 区分资源缺失和渲染失败，显示对应的本地化提示
    private void reportFailure(Throwable error) {
        if (!(error instanceof FileNotFoundException)) LogUtil.error("启动 Folia 歌词渲染器", error);
        if (fallback != null && isShowing()) fallback.run();
        status.setLocalizedHtml("", I18n.getText(error instanceof FileNotFoundException ? "lyrics.foliaMissing" : "lyrics.foliaError"));
    }

    // 离开歌词页或切回普通样式时释放浏览器和事件连接
    private void stop() {
        generation++;
        browserReady = false;
        if (client != null) {
            client.dispose();
            client = null;
        }
        if (browserView != null) {
            cards.show(this, LOADING_CARD);
            remove(browserView);
            browserView = null;
        }
        if (source != null) {
            source.close();
            source = null;
        }
    }
}
