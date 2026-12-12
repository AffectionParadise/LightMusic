package net.doge.infra.http;

/**
 * @author Doge
 * @description 连接异常
 * @date 2020/12/20
 */
public class ConnectRuntimeException extends RuntimeException {
    public ConnectRuntimeException() {
    }

    public ConnectRuntimeException(String msg) {
        super(msg);
    }

    public ConnectRuntimeException(String msg, Throwable cause) {
        super(msg, cause);
    }
}
