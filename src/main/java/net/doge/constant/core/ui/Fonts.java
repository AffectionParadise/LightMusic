package net.doge.constant.core.ui;

import net.doge.constant.core.config.ConfigConstants;
import net.doge.util.lmdata.manager.LMFontManager;
import net.doge.util.ui.ScaleUtil;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Doge
 * @description 字体
 * @date 2021/1/3
 */
public class Fonts {
    public static int currFont = 0;
    public static final String[] NAMES = {"鸿蒙", "小米", "苹方", "像素"};
    private static final String[] FONT_NAMES = {"HarmonyOS_Sans_SC_Medium", "MiSans-Demibold", "PingFang_SC", "fusion-pixel-12px-monospaced-zh_hans"};

    private static final String NORMAL_NAME = FONT_NAMES[currFont = ConfigConstants.CONFIG_DATA.getIntValue(ConfigConstants.UI_FONT, currFont)];

    // 正文、输入框和菜单
    public static final int FONT_SIZE = ScaleUtil.scale(16);
    // 页面标题和歌曲标题
    public static final int TITLE_FONT_SIZE = ScaleUtil.scale(24);
    // 对话框标题和内容分组标题
    public static final int TITLE2_FONT_SIZE = ScaleUtil.scale(20);
    // 元数据、列表表头、工具提示和状态说明
    public static final int TINY_SIZE = ScaleUtil.scale(14);
    // 消息提示与加载状态
    public static final int MEDIUM_SIZE = ScaleUtil.scale(18);
    // 主歌词的普通行和高亮行
    public static final int SUPER_SIZE = ScaleUtil.scale(25);
    public static final int BIG_SIZE = ScaleUtil.scale(34);
    // 桌面歌词字号以逻辑尺寸持久化，绘制时进行 DPI 缩放
    public static final int DEFAULT_DESKTOP_LYRIC_SIZE = 54;
    public static final int HUGE_SIZE = ScaleUtil.scale(DEFAULT_DESKTOP_LYRIC_SIZE);

    // 各字号共用已注册的界面字体，加载失败时使用系统字体
    private static final Font BUNDLED_FONT = LMFontManager.getFont(NORMAL_NAME, FONT_SIZE);
    public static final Font NORMAL = BUNDLED_FONT != null ? BUNDLED_FONT : new Font(Font.DIALOG, Font.PLAIN, FONT_SIZE);
    public static final Font NORMAL_TINY = NORMAL.deriveFont((float) TINY_SIZE);
    public static final Font NAVIGATION = NORMAL.deriveFont((float) ScaleUtil.scale(15));
    public static final Font NORMAL_TITLE = NORMAL.deriveFont((float) TITLE_FONT_SIZE);
    public static final Font NORMAL_TITLE2 = NORMAL.deriveFont((float) TITLE2_FONT_SIZE);
    public static final Font NORMAL_MEDIUM = NORMAL.deriveFont((float) MEDIUM_SIZE);
    public static final Font SUB_LYRIC = NORMAL.deriveFont((float) ScaleUtil.scale(19));
    public static final Font NORMAL_SUPER = NORMAL.deriveFont((float) SUPER_SIZE);
    public static final Font NORMAL_BIG = NORMAL.deriveFont((float) BIG_SIZE);
    public static final Font NORMAL_HUGE = NORMAL.deriveFont((float) HUGE_SIZE);

    // emoji
    public static final Font EMOJI = new Font("Segoe UI Emoji", Font.BOLD, FONT_SIZE);
    public static final Font EMOJI_BIG = new Font("Segoe UI Emoji", Font.BOLD, BIG_SIZE);
    public static final Font EMOJI_HUGE = new Font("Segoe UI Emoji", Font.BOLD, HUGE_SIZE);

    public static final List<Font> TYPES = new ArrayList<>();
    public static final List<Font> TYPES_BIG = new ArrayList<>();
    public static final List<Font> TYPES_HUGE = new ArrayList<>();

    // 使用本次启动生效的界面字体，与 Swing 的 NORMAL 字体保持一致
    public static byte[] getNormalFontBytes() {
        return BUNDLED_FONT == null ? new byte[0] : LMFontManager.getFontBytes(NORMAL_NAME);
    }

    static {
        TYPES.add(NORMAL);
        TYPES_BIG.add(NORMAL_BIG);
        TYPES_HUGE.add(NORMAL_HUGE);
        TYPES.add(EMOJI);
        TYPES_BIG.add(EMOJI_BIG);
        TYPES_HUGE.add(EMOJI_HUGE);
        // 加载所有安装的字体
        String[] names = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String name : names) {
            TYPES.add(new Font(name, Font.BOLD, FONT_SIZE));
            TYPES_BIG.add(new Font(name, Font.BOLD, BIG_SIZE));
            TYPES_HUGE.add(new Font(name, Font.BOLD, HUGE_SIZE));
        }
    }
}
