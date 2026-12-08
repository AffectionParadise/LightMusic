package net.doge.util.lmdata;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import net.doge.constant.core.data.LMDataConstants;
import net.doge.util.core.crypto.CryptoUtil;
import net.doge.util.core.io.FileUtil;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.InflaterInputStream;

/**
 * @author Doge
 * @description LM 数据工具类
 * @date 2020/12/15
 */
public class LMDataUtil {
    /**
     * 直接从类路径加载并解压内置 LM 数据
     *
     * @param fileName
     * @return
     */
    public static JSONObject readResource(String fileName) {
        String path = LMDataConstants.RESOURCE_ROOT + fileName;
        try (InputStream input = LMDataUtil.class.getResourceAsStream(path)) {
            if (input == null) throw new FileNotFoundException(path);
            try (InputStream decoded = new InflaterInputStream(input)) {
                return JSON.parseObject(decoded, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("读取内置资源 " + path, e);
        }
    }

    /**
     * 从文件读取 LM 数据并转为 Json
     *
     * @param source
     * @return
     */
    public static JSONObject read(String source) {
        return read(new File(source));
    }

    /**
     * 从文件读取 LM 数据并转为 Json
     *
     * @param file
     * @return
     */
    public static JSONObject read(File file) {
        try {
            byte[] bytes = FileUtil.readBytes(file);
            byte[] decompressed = CryptoUtil.decompress(bytes);
            if (decompressed == null) return null;
            String jsonStr = new String(decompressed, StandardCharsets.UTF_8);
            return JSONObject.parseObject(jsonStr);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 从文件读取 LM 数据并转为 Json
     *
     * @param source
     * @return
     */
    public static JSONObject readOrCreate(String source) {
        return readOrCreate(new File(source));
    }

    /**
     * 从文件读取 LM 数据并转为 Json
     *
     * @param file
     * @return
     */
    public static JSONObject readOrCreate(File file) {
        JSONObject obj = read(file);
        return obj != null ? obj : new JSONObject();
    }

    /**
     * 将 Json 数据转为 LM 数据并存入文件
     *
     * @param obj
     * @param file
     */
    public static void toFile(JSONObject obj, File file) {
        byte[] compressed = CryptoUtil.compress(obj.toString().getBytes(StandardCharsets.UTF_8));
        FileUtil.writeBytes(compressed, file);
    }

    /**
     * 将 Json 数据转为 LM 数据并存入文件
     *
     * @param obj
     * @param dest
     */
    public static void toFile(JSONObject obj, String dest) {
        toFile(obj, new File(dest));
    }
}
