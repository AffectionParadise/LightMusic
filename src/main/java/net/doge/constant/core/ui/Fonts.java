package net.doge.constant.core.ui;

import net.doge.constant.core.config.ConfigConstants;
import net.doge.util.lmdata.manager.LMFontManager;
import net.doge.util.ui.ScaleUtil;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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

    // 字体大小
    // 标准大小
    public static final int FONT_SIZE = ScaleUtil.scale(17);
    // 标题
    public static final int TITLE_FONT_SIZE = FONT_SIZE + ScaleUtil.scale(8);
    // 二级标题
    public static final int TITLE2_FONT_SIZE = FONT_SIZE + ScaleUtil.scale(4);
    // 小文字
    public static final int TINY_SIZE = FONT_SIZE - ScaleUtil.scale(2);
    // 对话框文字
    public static final int MEDIUM_SIZE = FONT_SIZE + ScaleUtil.scale(3);
    // 普通歌词文字
    public static final int SUPER_SIZE = FONT_SIZE + ScaleUtil.scale(8);
    // 歌词高亮文字
    public static final int BIG_SIZE = FONT_SIZE + ScaleUtil.scale(17);
    // 桌面歌词文字
    public static final int HUGE_SIZE = BIG_SIZE + ScaleUtil.scale(20);

    // 中英文
    public static final Font NORMAL_TINY = LMFontManager.getFont(NORMAL_NAME, TINY_SIZE);
    public static final Font NORMAL = LMFontManager.getFont(NORMAL_NAME, FONT_SIZE);
    public static final Font NORMAL_TITLE = LMFontManager.getFont(NORMAL_NAME, TITLE_FONT_SIZE);
    public static final Font NORMAL_TITLE2 = LMFontManager.getFont(NORMAL_NAME, TITLE2_FONT_SIZE);
    public static final Font NORMAL_MEDIUM = LMFontManager.getFont(NORMAL_NAME, MEDIUM_SIZE);
    public static final Font NORMAL_SUPER = LMFontManager.getFont(NORMAL_NAME, SUPER_SIZE);
    public static final Font NORMAL_BIG = LMFontManager.getFont(NORMAL_NAME, BIG_SIZE);
    public static final Font NORMAL_HUGE = LMFontManager.getFont(NORMAL_NAME, HUGE_SIZE);

    // emoji
    public static final Font EMOJI = new Font("Segoe UI Emoji", Font.BOLD, FONT_SIZE);
    public static final Font EMOJI_BIG = new Font("Segoe UI Emoji", Font.BOLD, BIG_SIZE);
    public static final Font EMOJI_HUGE = new Font("Segoe UI Emoji", Font.BOLD, HUGE_SIZE);

    public static final List<Font> TYPES = new ArrayList<>();
    public static final List<Font> TYPES_BIG = new ArrayList<>();
    public static final List<Font> TYPES_HUGE = new ArrayList<>();

    // 使用本次启动生效的界面字体，与 Swing 的 NORMAL 字体保持一致
    public static byte[] getNormalFontBytes() {
        return NORMAL == null ? new byte[0] : LMFontManager.getFontBytes(NORMAL_NAME);
    }

    static {
        TYPES.add(NORMAL);
        TYPES_BIG.add(NORMAL_BIG);
        TYPES_HUGE.add(NORMAL_HUGE);
        TYPES.add(EMOJI);
        TYPES_BIG.add(EMOJI_BIG);
        TYPES_HUGE.add(EMOJI_HUGE);
        // 加载所有安装的字体
        String[] names = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames(Locale.ENGLISH);
        for (String name : names) {
            TYPES.add(new Font(name, Font.BOLD, FONT_SIZE));
            TYPES_BIG.add(new Font(name, Font.BOLD, BIG_SIZE));
            TYPES_HUGE.add(new Font(name, Font.BOLD, HUGE_SIZE));
        }
    }
}
