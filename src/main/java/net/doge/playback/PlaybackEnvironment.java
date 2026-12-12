package net.doge.playback;

import net.doge.playback.engine.AudioOutputSettings;
import net.doge.playback.engine.MediaNetworkSettings;

import java.awt.image.BufferedImage;

// 播放器只读取本次操作需要的偏好并发布资源就绪事件，无需持有 Swing 窗口。
public interface PlaybackEnvironment {
    PlaybackPreferences getPlaybackPreferences();

    AudioOutputSettings getMusicOutputSettings();

    MediaNetworkSettings getMediaNetworkSettings();

    long cacheLimitBytes();

    BufferedImage defaultArtwork();

    void showAlbumImage();

    void postPlaybackEvent(Runnable event);

    void initPlayer();
}
