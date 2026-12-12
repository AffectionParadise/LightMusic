package net.doge.playback.engine.gstreamer;

/**
 * GStreamer 运行库、媒体资源或输出设备出现的错误。
 */
public final class GstMediaException extends RuntimeException {
    public enum Kind {RUNTIME, NETWORK, OUTPUT, PLAYBACK}

    private final Kind kind;

    public GstMediaException(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    public Kind getKind() {
        return kind;
    }
}
