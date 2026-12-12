package net.doge.infra.resources.manager;

import com.alibaba.fastjson2.JSONObject;
import net.doge.infra.resources.LMDataConstants;
import net.doge.util.core.crypto.CryptoUtil;
import net.doge.infra.resources.LMDataUtil;
import net.doge.infra.resources.FontUtil;

import java.awt.*;

/**
 * @author Doge
 * @description 字体管理器
 * @date 2020/12/15
 */
public class LMFontManager {
    private static final JSONObject FONT_DATA = LMDataUtil.readResource(LMDataConstants.FONT_DATA_FILE_NAME);

    /**
     * 根据 key 获取 Font
     *
     * @param key
     * @return
     */
    public static Font getFont(String key, float fontSize) {
        return FontUtil.toFont(FONT_DATA.getString(key), fontSize);
    }

    // 读取字体原始数据，供浏览器等不能使用 Swing 注册字体的组件加载
    public static byte[] getFontBytes(String key) {
        String base64 = FONT_DATA.getString(key);
        return base64 == null ? new byte[0] : CryptoUtil.base64Decode(base64);
    }
}
