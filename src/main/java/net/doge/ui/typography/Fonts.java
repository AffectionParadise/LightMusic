package net.doge.ui.typography;

import net.doge.config.keys.AppearanceKeys;
import net.doge.config.ConfigStore;
import net.doge.infra.resources.manager.LMFontManager;
import net.doge.infra.image.ScaleUtil;

import javax.swing.text.StyleContext;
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
    public static volatile int currFont = -1;
    public static final String[] NAMES = {"鸿蒙", "小米", "苹方", "像素"};
    private static final String[] FONT_NAMES = {"HarmonyOS_Sans_SC_Medium", "MiSans-Demibold", "PingFang_SC", "fusion-pixel-12px-monospaced-zh_hans"};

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

    // emoji
    public static final Font EMOJI = new Font("Segoe UI Emoji", Font.BOLD, FONT_SIZE);
    public static final Font EMOJI_BIG = new Font("Segoe UI Emoji", Font.BOLD, BIG_SIZE);
    public static final Font EMOJI_HUGE = new Font("Segoe UI Emoji", Font.BOLD, HUGE_SIZE);

    private static final Font[] BUNDLED = new Font[FONT_NAMES.length];
    private static byte[] currentFontBytes;
    public static volatile Font NORMAL;
    public static volatile Font NORMAL_TINY;
    public static volatile Font NAVIGATION;
    public static volatile Font NORMAL_TITLE;
    public static volatile Font NORMAL_TITLE2;
    public static volatile Font NORMAL_MEDIUM;
    public static volatile Font SUB_LYRIC;
    public static volatile Font NORMAL_SUPER;
    public static volatile Font NORMAL_BIG;
    public static volatile Font NORMAL_HUGE;

    public static volatile List<Font> TYPES, TYPES_BIG, TYPES_HUGE;

    static {
        setCurrentFont(ConfigStore.application().startupInt(AppearanceKeys.UI_FONT, 0));
    }

    // 复用已注册的字体，按新字族重新派生各字号，保留原有的回退顺序
    public static synchronized void setCurrentFont(int index) {
        if (index < 0 || index >= FONT_NAMES.length) index = 0;
        if (currFont == index) return;
        if (BUNDLED[index] == null) BUNDLED[index] = LMFontManager.getFont(FONT_NAMES[index], FONT_SIZE);
        NORMAL = withSystemFallback(BUNDLED[index]);
        // 字体可跨显示器复用，物理像素映射留给当前画笔，不在启动时按主屏 DPI 取整。
        NORMAL_TINY = NORMAL.deriveFont((float) TINY_SIZE);
        NAVIGATION = NORMAL.deriveFont((float) ScaleUtil.scale(15));
        NORMAL_TITLE = NORMAL.deriveFont((float) TITLE_FONT_SIZE);
        NORMAL_TITLE2 = NORMAL.deriveFont((float) TITLE2_FONT_SIZE);
        NORMAL_MEDIUM = NORMAL.deriveFont((float) MEDIUM_SIZE);
        SUB_LYRIC = NORMAL.deriveFont((float) ScaleUtil.scale(19));
        NORMAL_SUPER = NORMAL.deriveFont((float) SUPER_SIZE);
        NORMAL_BIG = NORMAL.deriveFont((float) BIG_SIZE);
        NORMAL_HUGE = NORMAL.deriveFont((float) HUGE_SIZE);
        String[] names = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        TYPES = fallbackFonts(NORMAL, EMOJI, names);
        TYPES_BIG = fallbackFonts(NORMAL_BIG, EMOJI_BIG, names);
        TYPES_HUGE = fallbackFonts(NORMAL_HUGE, EMOJI_HUGE, names);
        currentFontBytes = null;
        currFont = index;
    }

    // 通过 Swing 字体上下文为已注册的字体补齐系统字形，保留原字面及派生字号。
    private static Font withSystemFallback(Font primary) {
        if (primary == null) return new Font(Font.DIALOG, Font.PLAIN, FONT_SIZE);
        String face = primary.getFontName(Locale.ENGLISH);
        Font composite = new StyleContext().getFont(face, primary.getStyle(), primary.getSize());
        return face.equals(composite.getFontName(Locale.ENGLISH)) ? composite.deriveFont(primary.getSize2D()) : primary;
    }

    // 整体替换列表，后台正在排版的歌词仍可安全遍历原列表
    private static List<Font> fallbackFonts(Font primary, Font emoji, String[] names) {
        List<Font> fonts = new ArrayList<>(names.length + 2);
        fonts.add(primary);
        fonts.add(emoji);
        for (String name : names) fonts.add(new Font(name, Font.BOLD, primary.getSize()));
        return fonts;
    }

    // Folia 使用与 Swing 相同的界面字体
    public static synchronized byte[] getNormalFontBytes() {
        if (currentFontBytes == null)
            currentFontBytes = BUNDLED[currFont] == null ? new byte[0] : LMFontManager.getFontBytes(FONT_NAMES[currFont]);
        return currentFontBytes;
    }
}
