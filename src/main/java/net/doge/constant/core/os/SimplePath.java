package net.doge.constant.core.os;

import java.io.File;

/**
 * @author Doge
 * @description
 * @date 2020/12/9
 */
public class SimplePath {
    private static final String SEPARATOR = File.separator;

    private static String buildPath(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String part : parts) sb.append(part).append(SEPARATOR);
        return sb.toString();
    }

    // 临时路径
    public static final String TEMP_PATH = System.getProperty("java.io.tmpdir");

    // 运行时可写资源目录
    public static final String RESOURCE_PATH = buildPath("resource");
    // 自定义主题图片
    public static final String CUSTOM_STYLE_PATH = buildPath(RESOURCE_PATH, "customStyle");

    // 缓存路径
    public static String cachePath = buildPath("cache");
    // 图片缓存路径
    public static String imgCachePath = buildPath(cachePath, "img");
    // 下载路径
    public static final String DOWNLOAD_PATH = buildPath("download");
    // 下载的音乐路径
    public static String downloadMusicPath = buildPath(DOWNLOAD_PATH, "music");
    // 下载的 MV 路径
    public static String downloadMvPath = buildPath(DOWNLOAD_PATH, "mv");
}
