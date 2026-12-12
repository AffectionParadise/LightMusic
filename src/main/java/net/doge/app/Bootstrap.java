package net.doge.app;

import net.doge.platform.TerminalUtil;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.MusicServerUtil;
import net.doge.infra.log.LogUtil;
import net.doge.infra.resources.manager.LMIconManager;
import net.doge.playback.engine.gstreamer.GstMediaSession;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.shell.MainFrame;
import net.doge.util.core.crypto.CryptoUtil;

import javax.swing.*;

// 启动和退出顺序在应用层维护，窗口只负责界面与用户操作。
public final class Bootstrap {
    // 验证数据
    private static boolean validateData() {
        String s1 = LMIconManager.getBase64("payment.weixin");
        String s2 = LMIconManager.getBase64("payment.alipay");
        if (!"e3721514976bb205b1ef917f817c6243".equals(CryptoUtil.md5Hex(s1)))
            return false;
        if (!"5d62142f49aaa03205dc8cc7bed351d4".equals(CryptoUtil.md5Hex(s2)))
            return false;
        return true;
    }

    public static void launch() {
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> LogUtil.error("线程出现未捕获异常", error));
        SdkTasks.configure(GlobalExecutors.providers, GlobalExecutors.imageExecutor);
        GlobalExecutors.requestExecutor.execute(() -> {
            if (validateData()) return;
            System.exit(-1);
        });
        UIPreProcessor.process();
        SwingUtilities.invokeLater(() -> MainFrame.open(MusicServerUtil.SEARCH, MusicServerUtil.DETAIL,
                MusicServerUtil.RECOMMEND, MusicServerUtil.SOURCE));
    }

    // 等待媒体线程退出后再释放设备监听与系统计时器。
    public static void shutdown(Runnable releaseTimer) {
        try {
            GstMediaSession.shutdownRuntime();
        } catch (RuntimeException | LinkageError error) {
            LogUtil.error("关闭 GStreamer 失败", error);
        } finally {
            GlobalExecutors.shutdown();
            TerminalUtil.shutdown();
            releaseTimer.run();
        }
        System.exit(0);
    }
}
