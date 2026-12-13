package net.doge.infra.resources;

import net.doge.util.core.crypto.CryptoUtil;
import net.doge.infra.log.LogUtil;

import java.awt.*;
import java.io.ByteArrayInputStream;

/**
 * @author Doge
 * @description 字体工具类
 * @date 2020/12/15
 */
public class FontUtil {
    /**
     * base64 转为字体
     *
     * @param base64
     * @param fontSize
     * @return
     */
    public static Font toFont(String base64, float fontSize) {
        if (base64 == null || base64.isEmpty() || !Float.isFinite(fontSize) || fontSize <= 0) return null;
        try (ByteArrayInputStream in = new ByteArrayInputStream(CryptoUtil.base64Decode(base64))) {
            Font font = Font.createFont(Font.TRUETYPE_FONT, in).deriveFont(fontSize);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
            return font;
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
    }
}