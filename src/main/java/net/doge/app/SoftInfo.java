package net.doge.app;

/**
 * @author Doge
 * @description 软件信息
 * @date 2020/12/7
 */
public class SoftInfo {
    // 版本
    public static final String VERSION = "2.2";
    // JDK 版本
    public static final String JDK_VERSION = System.getProperty("java.version");
    // 网址
    public static final String WEBSITE = "https://github.com/AffectionParadise/LightMusic";
    // 内置歌词渲染器的上游源码
    public static final String FOLIA_SOURCE = "https://github.com/chthollyphile/folia-major";
    // LIZI 歌词可视化扩展源码
    public static final String LIZI_SOURCE = "https://github.com/furry-maimai-fork/lizi-mods";
    // GNU AGPL v3 许可证正文
    public static final String LICENSE = "https://www.gnu.org/licenses/agpl-3.0.html";
    // 发布网址
    public static final String RELEASE = WEBSITE + "/releases/tag/application";
    public static final String RELEASE_API = "https://api.github.com/repos/AffectionParadise/LightMusic/releases/tags/application";
    // 邮箱
    public static final String MAIL = "239937115@qq.com";

    // 下载链接
    public static final String RELEASE_ASSET = "https://github.com/AffectionParadise/LightMusic/releases/expanded_assets/application";
    // 软件包名称
    public static final String PACKAGE_FILE_NAME = "LightMusic.zip";
    // 更新程序名称
    public static final String UPDATER_FILE_NAME = "Updater";
}
