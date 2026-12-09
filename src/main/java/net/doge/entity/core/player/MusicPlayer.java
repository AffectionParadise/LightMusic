package net.doge.entity.core.player;

import com.sun.media.jfxmedia.locator.Locator;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.scene.media.AudioEqualizer;
import javafx.scene.media.EqualizerBand;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;
import lombok.Getter;
import net.doge.constant.core.async.GlobalExecutors;
import net.doge.constant.core.lang.I18n;
import net.doge.constant.core.os.Format;
import net.doge.constant.core.player.EqualizerData;
import net.doge.constant.core.player.PlayerStatus;
import net.doge.constant.core.ui.image.ImageConstants;
import net.doge.constant.core.ui.spectrum.SpectrumConstants;
import net.doge.constant.service.source.NetResourceSource;
import net.doge.entity.core.player.processor.VisualSpectrumProcessor;
import net.doge.entity.service.AudioFile;
import net.doge.entity.service.NetMusicInfo;
import net.doge.entity.service.base.MusicResource;
import net.doge.ui.MainFrame;
import net.doge.util.core.StringUtil;
import net.doge.util.core.math.MathUtil;
import net.doge.util.media.DurationUtil;
import net.doge.util.media.MediaUtil;
import net.doge.util.ui.ScaleUtil;

import java.awt.image.BufferedImage;
import java.lang.reflect.Field;

/**
 * @author Doge
 * @description
 * @date 2020/12/7
 */
@Getter
public class MusicPlayer {
    // 播放界面
    private final MainFrame f;
    // 当前载入的音乐的元信息
    private final MetaMusicInfo metaMusicInfo = new MetaMusicInfo();
    // 载入的本地音乐信息
    private AudioFile audioFile;
    // 载入的在线音乐信息，如果是本地音乐则为 null
    private NetMusicInfo musicInfo;
    // 当前播放器状态
    private volatile PlayerStatus status;
    // 播放器
    private volatile MediaPlayer mp;

    // mp 错误计数
    private int mpErrorCount;
    private final int MAX_ERROR_COUNT = 5;

    // 频谱柱状图高度数据
    public final double[] barHeights = new double[SpectrumConstants.NUM_BANDS];
    public final double[] barHeightsOrigin = new double[SpectrumConstants.NUM_BANDS];
    public final double[] barHeightsGap = new double[SpectrumConstants.NUM_BANDS];
    // 频谱可视化处理类
    private VisualSpectrumProcessor processor;

    public MusicPlayer(MainFrame f) {
        this.f = f;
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

    public void load(AudioFile source, NetMusicInfo musicInfo) {
        // 先清除上一次播放数据
        clearMetadata();
        // 释放上一个 MediaPlayer 对象
        disposeMp();
        // 加载音乐信息
        initMusicInfo(source, musicInfo);
        status = PlayerStatus.LOADED;
    }

    // 清除上一次的播放数据
    private void clearMetadata() {
        metaMusicInfo.setFormat(null);
        metaMusicInfo.setName(null);
        metaMusicInfo.setArtist(null);
        metaMusicInfo.setAlbumName(null);
        metaMusicInfo.setDuration(0);
        metaMusicInfo.setInvokeLater(null);
        metaMusicInfo.setAlbumImage(null);
        audioFile = null;
        musicInfo = null;
        clearBarHeightsData();
        mpErrorCount = 0;
    }

    // 清除频谱数据
    private void clearBarHeightsData() {
        if (processor != null) processor.reset();
        for (int i = 0, len = barHeightsOrigin.length; i < len; i++) {
            barHeightsOrigin[i] = 0;
            barHeightsGap[i] = barHeights[i];
        }
    }

    // 卸载当前文件
    public void unload() {
        disposeMp();
        clearMetadata();
        status = PlayerStatus.EMPTY;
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

    // 确认 JavaFX 已进入实际播放状态，供外部歌词时钟同步使用
    public boolean isMediaPlaying() {
        MediaPlayer current = mp;
        return isPlaying() && current != null && current.getStatus() == MediaPlayer.Status.PLAYING;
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

        String unknown = I18n.getText("unknown");
        // 在线音乐的信息
        if (musicInfo != null) {
            String name = musicInfo.getName();
            String artist = musicInfo.getArtist();
            String albumName = musicInfo.getAlbumName();

            // 歌曲名称
            metaMusicInfo.setName(StringUtil.isEmpty(name) ? unknown : name);
            // 艺术家
            metaMusicInfo.setArtist(StringUtil.isEmpty(artist) ? unknown : artist);
            // 专辑名称
            metaMusicInfo.setAlbumName(StringUtil.isEmpty(albumName) ? unknown : albumName);
            // 专辑图片
            GlobalExecutors.requestExecutor.execute(() -> {
                if (!musicInfo.hasAlbumImage()) {
                    musicInfo.setInvokeLater(() -> {
                        BufferedImage albumImage = musicInfo.getAlbumImage();
                        // 处理切换歌曲时封面图片混淆的情况
                        if (!musicInfo.equals(this.musicInfo)) return;
                        metaMusicInfo.setAlbumImage(albumImage != null ? albumImage : ImageConstants.DEFAULT_IMG);
                        f.showAlbumImage();
                    });
                } else {
                    metaMusicInfo.setAlbumImage(musicInfo.getAlbumImage());
                    f.showAlbumImage();
                }
            });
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
            GlobalExecutors.requestExecutor.execute(() -> {
                BufferedImage albumImage = MediaUtil.getAlbumImage(source);
                // 处理切换歌曲时封面图片混淆的情况
                if (!source.equals(audioFile)) return;
                metaMusicInfo.setAlbumImage(albumImage != null ? albumImage : ImageConstants.DEFAULT_IMG);
                f.showAlbumImage();
            });
        }
    }

    // 错误计数
    public void countsMpError() {
        mpErrorCount++;
    }

    // 判断是否超出最大尝试次数
    public boolean mpErrorExceeded() {
        return mpErrorCount > MAX_ERROR_COUNT;
    }

    // 释放 MediaPlayer 对象
    public void disposeMp() {
        if (mp == null) return;
        // 可能会造成死锁，交给线程池处理
//        Future<?> future = GlobalExecutors.requestExecutor.submit(() -> mp.dispose());
//        try {
//            future.get(100, TimeUnit.MILLISECONDS);
//        } catch (Exception e) {
//
//        } finally {
//            if (!future.isDone()) future.cancel(true);
//        }
        MediaPlayer tmp = mp;
        mp = null;
        // 先暂停播放，避免 runLater 延迟调用
        tmp.pause();
        Platform.runLater(() -> tmp.dispose());
    }

    private void initRequestHeaders(NetMusicInfo musicInfo, Media media) {
        if (musicInfo == null || musicInfo.getSource() != NetResourceSource.BI) return;
        try {
            // 由于 Media 类不能重写，只能通过反射机制设置请求头
            Field field = Media.class.getDeclaredField("jfxLocator");
            field.setAccessible(true);
            Locator locator = (Locator) field.get(media);
            locator.setConnectionProperty("referer", "http://www.bilibili.com/");
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    // 初始化 MediaPlayer 对象
    public void initMp() {
        // 加载文件(在线音乐直接播放 url)
        String src = audioFile != null ? audioFile.toURI().toString() : musicInfo.getPlayUrl();
        Media media = new Media(src);
        initRequestHeaders(musicInfo, media);
        mp = new MediaPlayer(media);
        // 初始化 MediaPlayer 设置
        f.initPlayer();
    }

    // 播放
    public boolean play() {
        if (mp == null) return false;
        mp.play();
        status = PlayerStatus.PLAYING;
        return true;
    }

    // 暂停
    public void pause() {
        if (mp == null) return;
        mp.pause();
        status = PlayerStatus.PAUSED;
    }

    // 停止
    public void stop() {
        if (mp == null) return;
        status = PlayerStatus.STOPPED;
    }

    // 重新播放
    public void replay() {
        if (mp == null) return;
        mp.seek(Duration.seconds(0));
        status = PlayerStatus.PLAYING;
    }

    // 设置音量
    public void setVolume(double volume) {
        if (mp == null) return;
        mp.setVolume(volume);
    }

    // 设置静音
    public void setMute(boolean mute) {
        if (mp == null) return;
        mp.setMute(mute);
    }

    // 设置均衡
    public void setBalance(double b) {
        if (mp == null) return;
        mp.setBalance(b);
    }

    // 设置当前播放时间
    public void seek(double t) {
        if (mp == null) return;
        mp.seek(Duration.seconds(t));
        // 如果停止播放，改变播放进度时先暂停，不然会自动播放
        if (isStopped()) pause();
    }

    // 设置播放速率
    public void setRate(double rate) {
        if (mp == null) return;
        mp.setRate(rate);
    }

    //处理频谱数据
    public void processMagnitudes(float[] magnitudes, double duration) {
        int barNum = SpectrumConstants.barNum;
        int maxBarHeight = ScaleUtil.scale(SpectrumConstants.maxBarHeight);

        if (barNum <= 0 || maxBarHeight <= 0) return;

        if (processor == null || barNum != processor.getBarCount() || maxBarHeight != processor.getMaxHeight())
            processor = new VisualSpectrumProcessor(barNum, maxBarHeight, 44100);
        double[] heights = processor.process(magnitudes, duration);

        // 同步处理后的高度数组
        for (int i = 0; i < barNum; i++) {
            double h = heights[i];
            barHeightsOrigin[i] = h;
            barHeightsGap[i] = Math.abs(h - barHeights[i]);
        }
    }

    // 调整均衡器增益
    public void adjustEqualizerBands(double[] ds) {
        if (mp == null) return;
        AudioEqualizer audioEqualizer = mp.getAudioEqualizer();
        if (audioEqualizer == null) return;
        ObservableList<EqualizerBand> bands = audioEqualizer.getBands();
        bands.get(0).setCenterFrequency(31.25);
        bands.get(1).setCenterFrequency(62.5);
        for (int i = 0, size = bands.size(); i < size; i++) {
            EqualizerBand band = bands.get(i);
            double val = MathUtil.clamp(ds[i], EqualizerData.MIN_GAIN, EqualizerData.MAX_GAIN);
            band.setGain(val);
        }
    }

    // 获取缓冲完成的时间
    public double getBufferedSeconds() {
        MediaPlayer current = mp;
        if (current == null) return 0;
        Duration bufferProgressTime = current.getBufferProgressTime();
        return bufferProgressTime != null ? bufferProgressTime.toSeconds() : 0;
    }

    // 获取当前播放时间
    public double getCurrTimeSeconds() {
        MediaPlayer current = mp;
        if (current == null) return 0;
        Duration currentTime = current.getCurrentTime();
        return currentTime != null ? currentTime.toSeconds() : 0;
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
        double s = getCurrTimeSeconds() / metaMusicInfo.getDuration();
        return s <= 1 ? s : Double.isInfinite(s) ? 0 : 1;
    }
}
