package net.doge.infra.io;

import info.monitorenter.cpdetector.io.*;
import net.doge.infra.log.LogUtil;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Locale;

/**
 * @author Doge
 * @description 文件工具类
 * @date 2020/12/21
 */
public class FileUtil {
    private static final String SIZE_UNITS = "BKMGTPE";
    /**
     * 获得不带后缀的文件路径
     */
    public static String getPathWithoutSuffix(File file) {
        String path = file.getPath();
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        return dot > 0 ? path.substring(0, path.length() - name.length() + dot) : path;
    }

    /**
     * 获得主文件名
     */
    public static String getPrefix(File file) {
        return cn.hutool.core.io.FileUtil.getPrefix(file);
    }

    /**
     * 获得文件后缀名，不带"."
     */
    public static String getSuffix(File file) {
        return cn.hutool.core.io.FileUtil.getSuffix(file);
    }

    /**
     * 解析文件路径字符串
     *
     * @param parent
     * @param child
     * @return
     */
    public static String resolvePath(String parent, String child) {
        return new File(parent, child).getPath();
    }

    /**
     * 解析文件绝对路径字符串
     *
     * @param parent
     * @param child
     * @return
     */
    public static String resolveAbsolutePath(String parent, String child) {
        return new File(parent, child).getAbsolutePath();
    }

    /**
     * 确保文件夹存在，若不存在则创建
     */
    public static void mkDir(String dirPath) {
        mkDir(new File(dirPath));
    }

    /**
     * 确保文件夹存在，若不存在则创建
     */
    public static void mkDir(File dir) {
        cn.hutool.core.io.FileUtil.mkdir(dir);
    }

    /**
     * 去掉文件名中的非法字符
     */
    public static String filterFileName(String fileName) {
        return cn.hutool.core.io.FileUtil.cleanInvalid(fileName);
    }

    /**
     * 替换文件扩展名
     */
    public static File replaceSuffix(File file, String suffix) {
        if (suffix == null) throw new IllegalArgumentException("Missing suffix");
        String extension = suffix.startsWith(".") ? suffix.substring(1) : suffix;
        if (extension.indexOf('/') >= 0 || extension.indexOf('\\') >= 0)
            throw new IllegalArgumentException("Expected a file extension");
        String base = getPathWithoutSuffix(file);
        return new File(extension.isEmpty() ? base : base + "." + extension);
    }

    /**
     * 删除文件
     *
     * @param path 文件路径
     */
    public static void delete(String path) {
        if (path != null) delete(new File(path));
    }

    /**
     * 删除文件
     *
     * @param f 文件
     */
    public static void delete(File f) {
        try {
            if (!canRemove(f)) return;
            cn.hutool.core.io.FileUtil.del(f);
        } catch (Exception e) {
            LogUtil.error(e);
        }
    }

    // 不接受空路径、文件系统根目录和包含当前工作目录的路径。
    private static boolean canRemove(File file) {
        if (file == null || file.getPath().trim().isEmpty()) return false;
        Path target = file.toPath().toAbsolutePath().normalize();
        return target.getParent() != null && !new File("").toPath().toAbsolutePath().normalize().startsWith(target);
    }

    // 将已写完并关闭的同目录临时文件替换到目标位置。
    public static void replaceFile(Path temporary, Path target) throws IOException {
        try {
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * 判断文件开头是不是 {
     *
     * @param file
     * @return
     */
    public static boolean startsWithLeftBrace(File file) {
        if (file == null || !file.isFile()) return false;
        try (BufferedReader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            int first = reader.read();
            if (first == '\uFEFF') first = reader.read();
            while (Character.isWhitespace(first)) first = reader.read();
            return first == '{';
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * 获得文件创建时间
     *
     * @param file
     * @return
     */
    public static long getCreationTime(File file) {
        try {
            Path path = file.toPath();
            BasicFileAttributes attr = Files.readAttributes(path, BasicFileAttributes.class);
            return attr.creationTime().toMillis();
        } catch (Exception e) {
            LogUtil.error(e);
            return 0;
        }
    }

    /**
     * 获得文件访问时间
     *
     * @param file
     * @return
     */
    public static long getAccessTime(File file) {
        try {
            Path path = file.toPath();
            BasicFileAttributes attr = Files.readAttributes(path, BasicFileAttributes.class);
            return attr.lastAccessTime().toMillis();
        } catch (Exception e) {
            LogUtil.error(e);
            return 0;
        }
    }

    /**
     * 获取文件/文件夹大小
     *
     * @param file
     */
    public static long size(File file) {
        return cn.hutool.core.io.FileUtil.size(file);
    }

    /**
     * 转换大小单位，返回字符串，例如 1 B，1 K，1 M，1 G，1 T，1 P，1 E
     *
     * @param size
     * @return
     */
    public static String getUnitString(long size) {
        if (size < 1024) return size + " B";
        int unit = 0;
        double value = size;
        do {
            value /= 1024;
            unit++;
        } while (value >= 1024 && unit < SIZE_UNITS.length() - 1);
        String amount = String.format(Locale.ROOT, "%.1f", value);
        if (amount.endsWith(".0")) amount = amount.substring(0, amount.length() - 2);
        return amount + " " + SIZE_UNITS.charAt(unit);
    }

    /**
     * 清空文件夹
     *
     * @param dirPath 文件夹路径
     */
    public static void clean(String dirPath) {
        if (dirPath == null) return;
        File directory = new File(dirPath);
        try {
            if (!canRemove(directory) || Files.isSymbolicLink(directory.toPath())) return;
            cn.hutool.core.io.FileUtil.clean(directory);
        } catch (Exception e) {
            LogUtil.error(e);
        }
    }

    /**
     * 复制文件
     *
     * @param src
     * @param dest
     */
    public static void copy(String src, String dest) {
        copy(new File(src), new File(dest));
    }

    /**
     * 复制文件
     *
     * @param src
     * @param dest
     */
    public static void copy(File src, File dest) {
        cn.hutool.core.io.FileUtil.copy(src, dest, true);
    }

    /**
     * 从文件读取字符串
     *
     * @param file
     * @return
     */
    public static String readStr(File file) {
        return cn.hutool.core.io.FileUtil.readUtf8String(file);
    }

    /**
     * 从文件读取字符串，指定编码
     *
     * @param file
     * @return
     */
    public static String readStr(File file, String charsetName) {
        return cn.hutool.core.io.FileUtil.readString(file, Charset.forName(charsetName));
    }

    /**
     * 将字符串写入到文件
     *
     * @param content
     * @param path
     */
    public static void writeStr(String content, String path) {
        writeStr(content, new File(path));
    }

    /**
     * 将字符串写入到文件
     *
     * @param content
     * @param file
     */
    public static void writeStr(String content, File file) {
        cn.hutool.core.io.FileUtil.writeUtf8String(content, file);
    }

    /**
     * 从文件读取 bytes
     *
     * @param file
     * @return
     */
    public static byte[] readBytes(File file) {
        return cn.hutool.core.io.FileUtil.readBytes(file);
    }

    /**
     * 将 bytes 写入到文件
     *
     * @param data
     * @param file
     */
    public static void writeBytes(byte[] data, File file) {
        cn.hutool.core.io.FileUtil.writeBytes(data, file);
    }

    /**
     * 获取文件编码字符串
     *
     * @param file
     * @return
     */
    public static String getCharsetName(File file) {
        if (file == null || !file.isFile()) return StandardCharsets.UTF_8.name();
        try {
            Charset charset = Detector.detect(file);
            if (charset != null && Charset.isSupported(charset.name())) return charset.name();
        } catch (Exception e) {
            LogUtil.error(e);
        }
        return StandardCharsets.UTF_8.name();
    }

    // 探测器共享内部状态，首次使用时注册一次，并串行检测不同的歌词文件。
    private static final class Detector {
        private static final CodepageDetectorProxy INSTANCE = CodepageDetectorProxy.getInstance();

        static {
            INSTANCE.add(new ParsingDetector(false));
            INSTANCE.add(JChardetFacade.getInstance());
            INSTANCE.add(ASCIIDetector.getInstance());
            INSTANCE.add(UnicodeDetector.getInstance());
        }

        private static synchronized Charset detect(File file) throws IOException {
            return INSTANCE.detectCodepage(file.toURI().toURL());
        }
    }
}
