package net.doge.platform;

import net.doge.infra.io.FileUtil;

import java.io.File;

/**
 * @author Doge
 * @description
 * @date 2020/12/9
 */
public class SimplePath {
    // 临时路径
    public static final String TEMP_PATH = System.getProperty("java.io.tmpdir");

    // 运行时可写资源目录
    public static final String RESOURCE_PATH = "resource";

    // 缓存路径
    public static String cachePath = "cache";
    // 下载路径
    public static final String DOWNLOAD_PATH = "download";
    // 下载的音乐路径
    public static String downloadMusicPath = FileUtil.resolvePath(DOWNLOAD_PATH, "music");
    // 下载的 MV 路径
    public static String downloadMvPath = FileUtil.resolvePath(DOWNLOAD_PATH, "mv");

    // 从当前缓存目录计算图片目录，避免修改设置后两条路径不同步
    public static File getImageCacheDirectory() {
        return new File(cachePath, "img");
    }
}
