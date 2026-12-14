package net.doge.playback;

import lombok.Getter;
import net.doge.catalog.model.ArtworkUpdates;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.source.SourceResolver;
import net.doge.i18n.I18n;
import net.doge.library.metadata.MediaUtil;
import net.doge.library.model.AudioFile;
import net.doge.platform.Format;
import net.doge.playback.audio.AudioEffectSettings;
import net.doge.playback.cache.PlaybackCache;
import net.doge.playback.engine.AudioOutputSettings;
import net.doge.playback.engine.MediaNetworkSettings;
import net.doge.playback.engine.PlaybackPolicy;
import net.doge.playback.engine.gstreamer.GstMediaSession;
import net.doge.util.core.text.StringUtil;
import net.doge.util.media.DurationUtil;

import java.awt.image.BufferedImage;
import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * @author Doge
 * @description
 * @date 2020/12/7
 */
@Getter
public class MusicPlayer {
    private static final int PLAY_FADE_IN_MILLIS = 105;
    private static final int PAUSE_FADE_OUT_MILLIS = 280;
    private final PlaybackEnvironment environment;
    // 当前载入的音乐的元信息
    private final MetaMusicInfo metaMusicInfo = new MetaMusicInfo();
    // 载入的本地音乐信息
    private AudioFile audioFile;
    // 载入的在线音乐信息，如果是本地音乐则为 null
    private NetMusicInfo musicInfo;
    // 当前播放器状态
    private volatile PlayerStatus status;
    // 当前播放会话
    private volatile GstMediaSession session;
    @Getter(lombok.AccessLevel.NONE)
    private long sessionRevision;

    // 播放会话错误计数
    private int sessionErrorCount, networkErrorCount;
    private final int MAX_ERROR_COUNT = 5;

    private final SourceResolver sources;
    private final Executor requests;
    @Getter(lombok.AccessLevel.NONE)
    private Consumer<Object> pendingArtwork;

    public MusicPlayer(PlaybackEnvironment environment, SourceResolver sources, Executor requests) {
        this.requests = requests;
        this.sources = sources;
        this.environment = environment;
        status = PlayerStatus.EMPTY;
    }

    // 判断是否支持该格式
    public boolean support(String format) {
        for (String fmt : Format.AUDIO_TYPE_SUPPORTED) {
            if (!fmt.equalsIgnoreCase(format)) continue;
            return true;
        }
        return false;
    }

    // 载入文件
    public void load(String source, NetMusicInfo musicInfo) {
        load(new AudioFile(source), musicInfo);
    }

    public synchronized void load(AudioFile source, NetMusicInfo musicInfo) {
        // 先清除上一次播放数据
        clearMetadata();
        // 释放上一个播放会话
        disposeSession();
        // 加载音乐信息
        initMusicInfo(source, musicInfo);
        status = PlayerStatus.LOADED;
    }

    // 清除上一次的播放数据
    private void clearMetadata() {
        stopWaitingForArtwork();
        metaMusicInfo.setFormat(null);
        metaMusicInfo.setName(null);
        metaMusicInfo.setArtist(null);
        metaMusicInfo.setAlbumName(null);
        metaMusicInfo.setDuration(0);
        metaMusicInfo.setInvokeLater(null);
        metaMusicInfo.setAlbumImage(null);
        audioFile = null;
        musicInfo = null;
        sessionErrorCount = 0;
        networkErrorCount = 0;
    }

    // 清除频谱数据
    public synchronized GstMediaSession unload(boolean fade) {
        sessionRevision++;
        GstMediaSession outgoing = session;
        session = null;
        if (outgoing != null && (!fade || !outgoing.isPlaying())) {
            outgoing.close();
            outgoing = null;
        }
        clearMetadata();
        status = PlayerStatus.EMPTY;
        return outgoing;
    }

    // 判断播放器是否载入了文件
    public boolean loadedAudioFile() {
        return musicInfo == null && audioFile != null;
    }

    // 判断播放器是否载入了指定文件
    public boolean loadedAudioFile(AudioFile audioFile) {
        return loadedAudioFile() && this.audioFile.equals(audioFile);
    }

    // 判断播放器是否载入了在线音乐
    public boolean loadedNetMusic() {
        return musicInfo != null;
    }

    // 判断播放器是否载入了指定在线音乐
    public boolean loadedNetMusic(NetMusicInfo musicInfo) {
        return loadedNetMusic() && this.musicInfo.equals(musicInfo);
    }

    // 判断播放器是否载入了音乐资源
    public boolean loadedMusicResource() {
        return loadedAudioFile() || loadedNetMusic();
    }

    // 判断播放器是否载入了指定音乐资源
    public boolean loadedMusicResource(MusicResource resource) {
        if (resource instanceof AudioFile) return loadedAudioFile((AudioFile) resource);
        else if (resource instanceof NetMusicInfo) return loadedNetMusic((NetMusicInfo) resource);
        return false;
    }

    // 判断是否在空状态
    public boolean isEmpty() {
        return status == PlayerStatus.EMPTY;
    }

    // 判断是否在就绪状态
    public boolean isLoaded() {
        return status == PlayerStatus.LOADED;
    }

    // 判断是否在播放状态
    public boolean isPlaying() {
        return status == PlayerStatus.PLAYING;
    }

    // 确认管线已进入实际播放状态，供外部歌词时钟同步使用
    public boolean isMediaPlaying() {
        GstMediaSession current = session;
        return isPlaying() && current != null && current.isPlaying();
    }

    // 判断是否在暂停状态
    public boolean isPaused() {
        return status == PlayerStatus.PAUSED;
    }

    // 判断是否在停止状态
    public boolean isStopped() {
        return status == PlayerStatus.STOPPED;
    }

    // 初始化音频信息(pcm wav)
    private void initMusicInfo(AudioFile source, NetMusicInfo musicInfo) {
        this.audioFile = source;
        this.musicInfo = musicInfo;

        // 音频格式(以 source 文件为准)
        metaMusicInfo.setFormat(source == null ? musicInfo.getPlayFormat() : source.getFormat());
        // 时长(优先考虑 NetMusicInfo 的 duration 属性，有时 getDuration 方法返回的时长不准确)
        metaMusicInfo.setDuration(musicInfo != null ? musicInfo.hasDuration() ? musicInfo.getDuration() : 0 : source.getDuration());

        String unknown = I18n.getText("common.unknown");
        // 在线音乐的信息
        if (musicInfo != null) {
            refreshNetworkMetadata(musicInfo);
            // 同时覆盖没有图片请求、请求已完成及稍后才写入缓存的情况。
            pendingArtwork = item -> {
                if (item == musicInfo) requests.execute(() -> readNetworkArtwork(musicInfo));
            };
            ArtworkUpdates.subscribe(pendingArtwork);
            requests.execute(() -> readNetworkArtwork(musicInfo));
        }
        // 本地文件的元信息
        else {
            String artist = source.getArtist();
            String albumName = source.getAlbum();
            // 歌曲名称
            metaMusicInfo.setName(source.hasSongName() ? source.getSongName() : source.getPrefix());
            // 艺术家
            metaMusicInfo.setArtist(StringUtil.isEmpty(artist) ? unknown : artist);
            // 专辑
            metaMusicInfo.setAlbumName(StringUtil.isEmpty(albumName) ? unknown : albumName);

            // 获取 MP3 专辑图片
            requests.execute(() -> {
                BufferedImage albumImage = source.exists() ? MediaUtil.getAlbumImage(source) : null;
                synchronized (this) {
                    if (source != audioFile || this.musicInfo != null) return;
                    metaMusicInfo.setAlbumImage(albumImage != null ? albumImage : environment.defaultArtwork());
                }
                environment.showAlbumImage();
            });
        }
    }

    // 在线详情返回后只补全同一首歌的文本和时长，不重复创建会话或注册封面监听。
    public synchronized boolean refreshNetworkMetadata(NetMusicInfo track) {
        if (track == null || musicInfo != track) return false;
        if (audioFile == null) metaMusicInfo.setFormat(track.getPlayFormat());
        String unknown = I18n.getText("common.unknown");
        metaMusicInfo.setName(StringUtil.isEmpty(track.getName()) ? unknown : track.getName());
        metaMusicInfo.setArtist(StringUtil.isEmpty(track.getArtist()) ? unknown : track.getArtist());
        metaMusicInfo.setAlbumName(StringUtil.isEmpty(track.getAlbumName()) ? unknown : track.getAlbumName());
        if (track.hasDuration()) metaMusicInfo.setDuration(track.getDuration());
        return true;
    }

    // 只有仍在加载该资源的请求才能发布解析结果，切回同一资源时也检查请求身份。
    public synchronized boolean applyPlaybackUrl(NetMusicInfo track, NetMusicInfo resolved, BooleanSupplier current) {
        if (track != musicInfo || !current.getAsBoolean()) return false;
        track.applyPlaybackUrl(resolved);
        return refreshNetworkMetadata(track);
    }

    // 缺图立即使用默认封面，后台写入的真图仍可替换它，不占用下载器的一次性回调。
    private void readNetworkArtwork(NetMusicInfo track) {
        BufferedImage image = track.hasAlbumImage() ? track.getAlbumImage() : null;
        synchronized (this) {
            if (track != musicInfo || pendingArtwork == null) return;
            if (image != null) stopWaitingForArtwork();
            else if (metaMusicInfo.getAlbumImage() != null) return;
            metaMusicInfo.setAlbumImage(image != null ? image : environment.defaultArtwork());
        }
        environment.showAlbumImage();
    }

    // 切歌、卸载或成功读取封面后移除本次订阅。
    private void stopWaitingForArtwork() {
        if (pendingArtwork == null) return;
        ArtworkUpdates.unsubscribe(pendingArtwork);
        pendingArtwork = null;
    }

    // 错误计数
    public void countSessionError() {
        sessionErrorCount++;
    }

    // 判断是否超出最大尝试次数
    public boolean sessionErrorExceeded() {
        return sessionErrorCount > MAX_ERROR_COUNT;
    }

    public synchronized int tryNetworkRecovery(GstMediaSession expected) {
        int attempt = PlaybackPolicy.nextAttempt(session == expected, networkErrorCount, environment.getMediaNetworkSettings().retries);
        if (attempt > 0) networkErrorCount = attempt;
        return attempt;
    }

    public synchronized void resetNetworkRecovery() {
        networkErrorCount = 0;
    }

    // 切歌时先解除当前引用，再异步释放旧管线
    public synchronized void disposeSession() {
        sessionRevision++;
        GstMediaSession current = session;
        session = null;
        if (current != null) current.close();
    }

    // 为当前曲目构建 GStreamer 管线并提前准备解码
    public void initSession() {
        initSession(() -> true);
    }

    // 缓存、网络和原生设备初始化可能耗时。只在读取曲目和接管管线时持有播放控制锁。
    public boolean initSession(BooleanSupplier current) {
        AudioFile file;
        NetMusicInfo info;
        long revision;
        synchronized (this) {
            if (session != null || !loadedMusicResource() || !current.getAsBoolean()) return false;
            file = audioFile;
            info = musicInfo;
            revision = ++sessionRevision;
        }
        GstMediaSession candidate = createSession(file, info, environment.getMusicOutputSettings(), false, false);
        synchronized (this) {
            if (revision != sessionRevision || session != null || !current.getAsBoolean()) {
                candidate.close();
                return false;
            }
            session = candidate;
            environment.initPlayer();
            candidate.prepare();
            return true;
        }
    }

    // 允许下一首在独立会话中预滚，当前曲目的状态与歌词仍由主会话维护
    public static GstMediaSession createSession(AudioFile file, NetMusicInfo info, AudioOutputSettings output) {
        String source = file != null ? file.toURI().toString() : info.getPlayUrl();
        return new GstMediaSession(source, info != null && info.getSource() == NetResourceSource.BI, null, output);
    }

    public PlaybackCache.Entry getMediaCache(NetMusicInfo info) {
        MediaNetworkSettings settings = environment.getMediaNetworkSettings();
        if (info == null || !settings.diskCache) return null;
        String id = info.hasProgramId() ? info.getProgramId() : StringUtil.notEmpty(info.getId()) ? info.getId() : info.getHash();
        if (StringUtil.isEmpty(id)) return null;
        return PlaybackCache.media(info.getSource() + ":" + id + ":" + AudioQuality.playQuality + ":" + settings.preferLossless,
                environment.cacheLimitBytes());
    }

    public boolean hasCachedMedia(NetMusicInfo info) {
        PlaybackCache.Entry entry = getMediaCache(info);
        try (PlaybackCache.Lease cached = entry == null ? null : entry.open()) {
            return cached != null;
        }
    }

    public GstMediaSession createSession(AudioFile file, NetMusicInfo info, AudioOutputSettings output,
                                         boolean forceAdaptive, boolean skipCache) {
        PlaybackCache.Entry entry = getMediaCache(info);
        PlaybackCache.Lease lease = file != null ? PlaybackCache.retainIfCached(file.toPath())
                : entry != null && !skipCache ? entry.open() : null;
        try {
            String source = lease != null ? lease.path.toUri().toString() : file != null ? file.toURI().toString() : info.getPlayUrl();
            if (StringUtil.isEmpty(source) && info != null) {
                sources.fillMusicUrl(info, net.doge.playback.AudioQuality.request(false));
                source = info.getPlayUrl();
            }
            if (StringUtil.isEmpty(source)) throw new IllegalArgumentException("歌曲缺少可用音源");
            return new GstMediaSession(source, info != null && info.getSource() == NetResourceSource.BI, null, output,
                    environment.getMediaNetworkSettings(), entry, lease, forceAdaptive, environment::postPlaybackEvent);
        } catch (RuntimeException | LinkageError failure) {
            if (lease != null) lease.close();
            throw failure;
        }
    }

    public synchronized boolean adoptSession(GstMediaSession expected, GstMediaSession next, AudioFile file, NetMusicInfo info) {
        if (session != expected) return false;
        clearMetadata();
        session = next;
        initMusicInfo(file, info);
        status = PlayerStatus.PLAYING;
        return true;
    }

    // 重连时仅更换预计的旧管线，避免关闭用户已经切换到的新歌曲
    public GstMediaSession reopenSession(GstMediaSession expected) {
        return reopenSession(expected, false, false, false);
    }

    public GstMediaSession reopenSession(GstMediaSession expected, boolean preservePosition,
                                         boolean forceAdaptive, boolean skipCache) {
        return reopenSession(expected, preservePosition, forceAdaptive, skipCache, null);
    }

    public GstMediaSession reopenSession(GstMediaSession expected, boolean preservePosition,
                                         boolean forceAdaptive, boolean skipCache, NetMusicInfo refreshed) {
        AudioFile file;
        NetMusicInfo info;
        synchronized (this) {
            if (session != expected) return null;
            file = audioFile;
            info = refreshed == null ? musicInfo : refreshed;
        }
        GstMediaSession replacement = createSession(file, info, environment.getMusicOutputSettings(), forceAdaptive, skipCache);
        synchronized (this) {
            if (session != expected) {
                replacement.close();
                return null;
            }
            if (skipCache) expected.invalidateCachedMedia();
            if (refreshed != null) {
                musicInfo.applyPlaybackUrl(refreshed);
                metaMusicInfo.setFormat(refreshed.getPlayFormat());
            }
            session = replacement;
            expected.close();
            environment.initPlayer();
            if (preservePosition) replacement.restorePlayback(expected.getPositionSeconds(), isPlaying());
            else replacement.prepare();
            return replacement;
        }
    }

    // 播放
    public synchronized boolean play() {
        GstMediaSession current = session;
        if (current == null) return false;
        status = PlayerStatus.PLAYING;
        current.play(environment.getPlaybackPreferences().smoothPause ? PLAY_FADE_IN_MILLIS : 0);
        return true;
    }

    // 暂停
    public synchronized void pause() {
        GstMediaSession current = session;
        if (current == null) return;
        status = PlayerStatus.PAUSED;
        current.pause(environment.getPlaybackPreferences().smoothPause ? PAUSE_FADE_OUT_MILLIS : 0);
    }

    // 停止
    public synchronized void stop() {
        GstMediaSession current = session;
        if (current == null) return;
        status = PlayerStatus.STOPPED;
        current.pause(environment.getPlaybackPreferences().fadeStop ? 250 : 0);
    }

    // 重新播放
    public synchronized void replay() {
        GstMediaSession current = session;
        if (current == null) return;
        status = PlayerStatus.PLAYING;
        current.seek(0);
        current.play();
    }

    // 设置音量
    public void setVolume(double volume) {
        GstMediaSession current = session;
        if (current != null) current.setVolume(volume);
    }

    // 设置静音
    public void setMute(boolean mute) {
        GstMediaSession current = session;
        if (current != null) current.setMute(mute);
    }

    // 将音效配置应用于当前媒体会话
    public void setAudioEffects(AudioEffectSettings settings) {
        GstMediaSession current = session;
        if (current != null) current.setAudioEffects(settings);
    }

    // 设置当前播放时间
    public void seek(double t) {
        GstMediaSession current = session;
        if (current == null) return;
        current.seek(t);
        // 如果停止播放，改变播放进度时先暂停，不然会自动播放
        if (isStopped()) pause();
    }

    // 设置播放速度
    public void setSpeed(double speed) {
        GstMediaSession current = session;
        if (current != null) current.setSpeed(speed);
    }

    // 获取缓冲完成的时间
    public double getBufferedSeconds() {
        GstMediaSession current = session;
        return current == null ? 0 : current.getBufferedSeconds();
    }

    // 时长尚未解析时也可以显示在线音源的下载比例
    public double getBufferedProgress() {
        GstMediaSession current = session;
        return current == null ? 0 : current.getBufferedProgress();
    }

    // 获取当前播放时间
    public double getCurrTimeSeconds() {
        GstMediaSession current = session;
        return current == null ? 0 : current.getPositionSeconds();
    }

    // 获取总时间秒
    public double getDurationSeconds() {
        return metaMusicInfo.getDuration();
    }

    // 获取总时间字符串
    public String getDurationString() {
        return DurationUtil.format(getDurationSeconds());
    }

    // 获取当前进度比例
    public double getCurrProgress() {
        double duration = getDurationSeconds();
        return duration > 0 ? Math.min(1, getCurrTimeSeconds() / duration) : 0;
    }
}
