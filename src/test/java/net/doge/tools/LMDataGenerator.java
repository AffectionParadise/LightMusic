package net.doge.tools;

import com.alibaba.fastjson2.JSONObject;
import net.doge.infra.resources.LMDataConstants;
import net.doge.util.core.crypto.CryptoUtil;
import net.doge.infra.io.FileUtil;
import net.doge.infra.resources.LMDataUtil;
import net.doge.infra.resources.SvgIcon;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Comparator;

/**
 * 从项目根目录生成内置资源包，默认只更新图标。
 */
public class LMDataGenerator {
    private static final String OUTPUT_PATH = FileUtil.resolvePath("src/main/resources", LMDataConstants.RESOURCE_DIRECTORY);

    public static void main(String[] args) throws IOException {
        if (args.length == 0 || args.length == 1 && "icon".equals(args[0])) icon();
        else if (args.length == 1 && "theme".equals(args[0])) theme();
        else if (args.length == 1 && "font".equals(args[0])) font();
        else if (args.length == 1 && "favicon".equals(args[0])) favicon();
        else throw new IllegalArgumentException("支持的资源类型为 icon、theme、font、favicon");
    }

    // 从同一份源目录生成主题清单和背景包，不依赖上一次打包的类路径资源。
    static void theme() {
        JSONObject config = com.alibaba.fastjson2.JSON.parseObject(FileUtil.readBytes(new File("theme/presets.json")));
        JSONObject images = new JSONObject();
        walk(new File("theme/images"), "", images, false);
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (Object item : config.getJSONArray("presets")) {
            JSONObject preset = (JSONObject) item;
            String id = preset.getString("id");
            if (id == null || id.trim().isEmpty() || id.startsWith("custom-") || !ids.add(id)
                    || !images.containsKey(preset.getString("image")))
                throw new IllegalArgumentException("无效预设 " + id);
        }
        if (ids.isEmpty() || !"default".equals(config.getJSONArray("presets").getJSONObject(0).getString("id")))
            throw new IllegalArgumentException("首个预设必须为默认主题");
        LMDataUtil.toFile(images, FileUtil.resolvePath(OUTPUT_PATH, LMDataConstants.THEME_IMAGES_FILE_NAME));
        LMDataUtil.toFile(config, FileUtil.resolvePath(OUTPUT_PATH, LMDataConstants.THEME_DATA_FILE_NAME));
    }

    // 将已有品牌矢量图按最终尺寸渲染为透明 PNG，写入单图标 ICO 容器。
    private static void favicon() throws IOException {
        File source = new File("icon/brand/mark.svg");
        BufferedImage image = new SvgIcon("brand.mark", FileUtil.readBytes(source)).render(32, 1f);
        if (image.getWidth() != 32 || image.getHeight() != 32) throw new IOException("品牌图标应为正方形");
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        try (MemoryCacheImageOutputStream output = new MemoryCacheImageOutputStream(png)) {
            if (!ImageIO.write(image, "png", output)) throw new IOException("无法编码 PNG");
        }
        int offset = 6 + 16;
        ByteBuffer ico = ByteBuffer.allocate(offset + png.size()).order(ByteOrder.LITTLE_ENDIAN);
        ico.putShort((short) 0).putShort((short) 1).putShort((short) 1);
        ico.put((byte) 32).put((byte) 32).putShort((short) 0);
        ico.putShort((short) 1).putShort((short) 32).putInt(png.size()).putInt(offset);
        ico.put(png.toByteArray());
        Files.write(Paths.get("favicon.ico"), ico.array());
    }

    static void icon() {
        generate("icon", LMDataConstants.ICON_DATA_FILE_NAME, true);
    }

    static void font() {
        generate("font", LMDataConstants.FONT_DATA_FILE_NAME, false);
    }

    // 在所有素材校验通过后再写入，避免用不完整的数据覆盖原包
    private static void generate(String directory, String fileName, boolean icons) {
        JSONObject data = new JSONObject();
        walk(new File(directory), "", data, icons);
        if (data.isEmpty()) throw new IllegalStateException("资源目录为空 " + directory);
        LMDataUtil.toFile(data, FileUtil.resolvePath(OUTPUT_PATH, fileName));
    }

    // 按稳定的文件名顺序遍历，嵌套目录对应点分隔的完整资源键
    private static void walk(File dir, String prefix, JSONObject data, boolean icons) {
        File[] files = dir.listFiles();
        if (files == null) throw new IllegalStateException("无法读取资源目录 " + dir);
        Arrays.sort(files, Comparator.comparing(File::getName));
        for (File file : files) {
            if (file.isDirectory()) {
                if (icons) walk(file, prefix + file.getName() + ".", data, true);
                continue;
            }
            String key = prefix + FileUtil.getPrefix(file);
            if (data.containsKey(key)) throw new IllegalArgumentException("重复资源键 " + key);
            byte[] bytes = FileUtil.readBytes(file);
            if (icons) checkIcon(file, prefix, bytes);
            data.put(key, CryptoUtil.base64Encode(bytes));
        }
    }

    // 源文件损坏或图形完全透明时，指出具体文件并终止打包
    private static void checkIcon(File file, String prefix, byte[] bytes) {
        // 收款码保留原始 PNG 字节，启动时由主程序校验
        if ("payment.".equals(prefix) && file.getName().endsWith(".png")) return;
        if (prefix.startsWith("payment.") || !file.getName().endsWith(".svg"))
            throw new IllegalArgumentException("图标格式或目录错误 " + file);
        BufferedImage image = new SvgIcon(file.getPath(), bytes).render(32, 1f);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) != 0) return;
            }
        }
        throw new IllegalArgumentException("图标没有可见内容 " + file);
    }
}
