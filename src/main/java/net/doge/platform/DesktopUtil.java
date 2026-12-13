package net.doge.platform;

import com.github.houbb.heaven.util.util.OsUtil;
import net.doge.infra.log.LogUtil;
import net.doge.infra.http.BrowserRequest;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

/**
 * @author Doge
 * @description 桌面工具类
 * @date 2020/12/15
 */
public class DesktopUtil {
    /**
     * 打开文件(夹)
     *
     * @param file
     */
    public static void open(File file) {
        if (file == null || !Desktop.isDesktopSupported()) return;
        try {
            Desktop desktop = Desktop.getDesktop();
            desktop.open(file);
        } catch (IOException | UnsupportedOperationException | IllegalArgumentException | SecurityException e) {
            LogUtil.error(e);
        }
    }

    /**
     * 浏览器打开 url
     *
     * @param url
     * @return
     */
    public static void browse(String url) {
        if (url == null || !Desktop.isDesktopSupported()) return;
        try {
            Desktop desktop = Desktop.getDesktop();
            URI uri = new URI(url);
            desktop.browse(uri);
        } catch (IOException | URISyntaxException | UnsupportedOperationException | IllegalArgumentException |
                 SecurityException e) {
            LogUtil.error(e);
        }
    }

    /**
     * 打开资源管理器
     *
     * @param file
     * @return
     */
    public static void explore(File file) {
        String path = file.getAbsolutePath();
        if (OsUtil.isWindows()) TerminalUtil.execAsync("explorer", "/select,", path);
        else if (OsUtil.isMac()) TerminalUtil.execAsync("open", path);
        else if (OsUtil.isUnix()) TerminalUtil.execAsync("nautilus", path);
    }

    /**
     * 编辑文本文件
     *
     * @param file
     * @return
     */
    public static void edit(File file) {
        String path = file.getAbsolutePath();
        if (OsUtil.isWindows()) TerminalUtil.execAsync("notepad", path);
        else if (OsUtil.isMac()) TerminalUtil.execAsync("open", "-e", path);
        else if (OsUtil.isUnix()) TerminalUtil.execAsync("vim", path);
    }

    /**
     * 发送模拟浏览器的请求
     *
     * @param
     * @return
     */
    public static String impersonateGet(String url) {
        return impersonateGet(url, "chrome131");
    }

    public static String impersonateGet(String url, String impersonate) {
        return BrowserRequest.get(url, impersonate);
    }
}
