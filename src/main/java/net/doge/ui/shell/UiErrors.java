package net.doge.ui.shell;

import net.doge.i18n.I18n;
import net.doge.infra.http.ConnectRuntimeException;
import net.doge.infra.http.TimeoutRuntimeException;
import net.doge.infra.log.LogUtil;
import net.doge.playback.IllegalMediaException;
import net.doge.playback.InvalidResourceException;
import net.doge.playback.engine.gstreamer.GstDiagnostics;
import net.doge.playback.engine.gstreamer.GstMediaException;
import net.doge.ui.widget.dialog.TipDialog;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

// 按错误类别选择本地化提示，后台调用只在事件线程更新窗口。
public final class UiErrors {
    // 解开异步包装后再区分取消、网络故障和媒体故障。
    private static Exception unwrap(Exception error) {
        while ((error instanceof CompletionException || error instanceof ExecutionException)
                && error.getCause() instanceof Exception) error = (Exception) error.getCause();
        return error;
    }

    private static void show(Window owner, String message) {
        Runnable display = () -> new TipDialog(owner, message).showDialog();
        if (SwingUtilities.isEventDispatchThread()) display.run();
        else SwingUtilities.invokeLater(display);
    }

    // 音源的授权要求与本机解码器错误分别提示，不显示临时链接或服务端原文。
    private static String resourceMessage(Exception e) {
        if (e instanceof InvalidResourceException) {
            switch (((InvalidResourceException) e).getReason()) {
                case PROTECTED_AUDIO:
                    return I18n.getText("error.protectedAudio");
                case SOURCE_VERIFICATION:
                    return I18n.getText("error.sourceVerification");
            }
        }
        return I18n.getText("error.getResourceFailed");
    }

    /**
     * 处理资源获取异常
     */
    public static void handleResourceException(Exception e, Window f) {
        e = unwrap(e);
        if (e instanceof CancellationException || e instanceof InterruptedException || Thread.currentThread().isInterrupted())
            return;
        LogUtil.error("资源获取失败", e);
        String msg;
        if (e instanceof ConnectRuntimeException) msg = I18n.getText("error.network");
        else if (e instanceof TimeoutRuntimeException) msg = I18n.getText("error.timeout");
        else msg = resourceMessage(e);
        show(f, msg);
    }

    /**
     * 处理播放异常
     */
    public static void handlePlaybackException(Exception e, Window f) {
        e = unwrap(e);
        if (e instanceof CancellationException || e instanceof InterruptedException || Thread.currentThread().isInterrupted())
            return;
        LogUtil.error("播放失败", e);
        if (!(e instanceof GstMediaException)) GstDiagnostics.recordFailure("Playback setup", e);
        String msg;
        if (e instanceof GstMediaException) {
            GstMediaException.Kind kind = ((GstMediaException) e).getKind();
            if (kind == GstMediaException.Kind.RUNTIME) msg = I18n.getText("error.gstreamerRuntime");
            else if (kind == GstMediaException.Kind.NETWORK) msg = I18n.getText("error.network");
            else msg = I18n.getText("error.unsupportedAudioFile");
        } else if (e instanceof IllegalArgumentException || e instanceof IllegalMediaException)
            msg = I18n.getText("error.invalidAudioFile");
        else if (e instanceof ConnectRuntimeException) msg = I18n.getText("error.network");
        else if (e instanceof TimeoutRuntimeException) msg = I18n.getText("error.timeout");
        else msg = resourceMessage(e);
        show(f, msg);
    }
}
