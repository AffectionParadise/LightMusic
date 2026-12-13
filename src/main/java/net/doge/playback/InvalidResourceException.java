package net.doge.playback;

/**
 * @author Doge
 * @description 资源获取失败异常
 * @date 2020/12/20
 */
public class InvalidResourceException extends RuntimeException {
    public enum Reason {UNAVAILABLE, PROTECTED_AUDIO, SOURCE_VERIFICATION}

    private final Reason reason;

    public InvalidResourceException() {
        this(null, Reason.UNAVAILABLE);
    }

    public InvalidResourceException(String msg) {
        this(msg, Reason.UNAVAILABLE);
    }

    public InvalidResourceException(String msg, Reason reason) {
        super(msg);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
