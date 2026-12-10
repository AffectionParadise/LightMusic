package net.doge.util.lmdata.manager;

import com.alibaba.fastjson2.JSONObject;
import net.doge.constant.core.data.LMDataConstants;
import net.doge.constant.core.ui.IconSizes;
import net.doge.util.core.img.ImageUtil;
import net.doge.util.core.log.LogUtil;
import net.doge.util.lmdata.LMDataUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.image.BufferedImage;

/**
 * @author Doge
 * @description 图标管理器
 * @date 2020/12/15
 */
public class LMIconManager {
    private static final JSONObject ICON_DATA = LMDataUtil.readResource(LMDataConstants.ICON_DATA_FILE_NAME);

    /**
     * 根据 key 获取 ImageIcon
     *
     * @param key
     * @return
     */
    public static ImageIcon getIcon(String key) {
        return getIcon(key, preferredSize(key));
    }

    // 按指定的逻辑尺寸缩放图标，并保持素材的长宽比
    public static ImageIcon getIcon(String key, int size) {
        try {
            if (size == 0) return new ImageIcon(getImage(key));
            BufferedImage image = ImageUtil.toImage(getBase64(key));
            int longestSide = Math.max(image.getWidth(), image.getHeight());
            int target = ScaleUtil.scale(size);
            return new ImageIcon(target == longestSide ? image : ImageUtil.scale(image, (double) target / longestSide));
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
    }

    // UI 控件按用途选择尺寸，封面、二维码和其他图片使用原有尺寸
    private static int preferredSize(String key) {
        switch (key) {
            case "title.closeWindow":
            case "title.maxWindow":
            case "title.minWindow":
            case "title.restoreWindow":
                return IconSizes.WINDOW;
            case "title.title":
            case "title.split":
            case "dialog.weixin":
            case "dialog.alipay":
            case "control.frame":
                return 0;
            case "control.play":
            case "control.pause":
                return IconSizes.PLAY_PAUSE;
            case "control.last":
            case "control.next":
            case "control.backw":
            case "control.forw":
                return IconSizes.TRACK_CONTROL;
            case "dialog.checked":
            case "dialog.unchecked":
                return IconSizes.CHECK_BOX;
            case "toolbar.arrow":
                return IconSizes.SECONDARY_NAVIGATION;
            case "toolbar.playAll":
                return IconSizes.PLAYER_CONTROL;
            case "collectItem":
            case "collectedItem":
                return IconSizes.COLLECTION;
            case "emptyHint":
            case "loading":
                return IconSizes.STATUS;
            case "clearHistorySearch":
                return IconSizes.TOOLBAR;
            default:
                if (key.startsWith("menu.")) return IconSizes.MENU;
                if (key.startsWith("toolbar.") || key.startsWith("title.") || key.startsWith("dialog."))
                    return IconSizes.TOOLBAR;
                if (key.startsWith("tab.")) return IconSizes.PRIMARY_NAVIGATION;
                if (key.startsWith("control.")) return IconSizes.PLAYER_CONTROL;
                return 0;
        }
    }

    /**
     * 根据 key 获取 BufferedImage
     *
     * @param key
     * @return
     */
    public static BufferedImage getImage(String key) {
        return ImageUtil.scale(ImageUtil.toImage(getBase64(key)), ScaleUtil.SCALE);
    }

    /**
     * 根据 key 获取图标的 Base64
     *
     * @param key
     * @return
     */
    public static String getBase64(String key) {
        return ICON_DATA.getString(key);
    }
}
