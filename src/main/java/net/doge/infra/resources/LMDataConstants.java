package net.doge.infra.resources;

/**
 * @author Doge
 * @description LM 数据参数
 * @date 2020/12/15
 */
public class LMDataConstants {
    // 内置 LM 数据目录名
    public static final String RESOURCE_DIRECTORY = "lmdata";
    // 内置 LM 数据在类路径中的目录
    public static final String RESOURCE_ROOT = "/" + RESOURCE_DIRECTORY + "/";
    // 数据文件后缀
    public static final String DATA_FILE_SUFFIX = ".lmd";
    // 图标数据文件名
    public static final String ICON_DATA_FILE_NAME = "icon" + DATA_FILE_SUFFIX;
    // 主题数据文件名
    public static final String THEME_IMAGES_FILE_NAME = "theme-images" + DATA_FILE_SUFFIX;
    public static final String THEME_DATA_FILE_NAME = "themes" + DATA_FILE_SUFFIX;
    // 字体数据文件名
    public static final String FONT_DATA_FILE_NAME = "font" + DATA_FILE_SUFFIX;
}
