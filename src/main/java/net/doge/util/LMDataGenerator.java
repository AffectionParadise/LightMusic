package net.doge.util;

import com.alibaba.fastjson2.JSONObject;
import net.doge.constant.core.data.LMDataConstants;
import net.doge.util.core.crypto.CryptoUtil;
import net.doge.util.core.io.FileUtil;
import net.doge.util.lmdata.LMDataUtil;

import java.io.File;

/**
 * 生成 icon 数据文件
 */
public class LMDataGenerator {
    private static final String OUTPUT_PATH = FileUtil.resolvePath("src/main/resources", LMDataConstants.RESOURCE_DIRECTORY);
    private static JSONObject data;
    private static String prefix;

    public static void main(String[] args) {
        icon();
//        style();
//        font();
    }

    static void icon() {
        data = new JSONObject();
        File iconDir = new File("icon");
        walk(iconDir, false, true);
        LMDataUtil.toFile(data, FileUtil.resolvePath(OUTPUT_PATH, LMDataConstants.ICON_DATA_FILE_NAME));
    }

    static void style() {
        data = new JSONObject();
        File dir = new File("style");
        walk(dir, false, false);
        LMDataUtil.toFile(data, FileUtil.resolvePath(OUTPUT_PATH, LMDataConstants.STYLE_DATA_FILE_NAME));
    }

    static void font() {
        data = new JSONObject();
        File dir = new File("font");
        walk(dir, false, false);
        LMDataUtil.toFile(data, FileUtil.resolvePath(OUTPUT_PATH, LMDataConstants.FONT_DATA_FILE_NAME));
    }

    private static void walk(File dir, boolean inner, boolean deeper) {
        prefix = inner ? dir.getName() + "." : "";
        File[] files = dir.listFiles();
        for (File f : files) {
            if (f.isDirectory()) {
                if (deeper) walk(f, true, true);
            } else {
                try {
                    data.put(prefix + FileUtil.getPrefix(f), CryptoUtil.base64Encode(FileUtil.readBytes(f)));
                } catch (Exception e) {

                }
            }
        }
        prefix = "";
    }
}
